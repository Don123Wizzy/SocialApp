package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.presentation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentException
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentFailure
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentModel
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case.AddCommentUseCase
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case.AddReplyUseCase
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case.CommentCountUseCase
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case.DeleteCommentUseCase
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case.EditCommentUseCase
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case.GetCommentUseCase
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case.GetCommentUserIdUseCase
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case.ObserveLikedCommentsUseCase
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case.ObserveRepliesUseCase
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case.ToggleCommentLikeUseCase
import com.example.socialapp.feature_socialApp.feature_block.domain.use_case.BlockUserUseCase
import com.example.socialapp.feature_socialApp.feature_block.domain.use_case.ObserveBlockedUserIdsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.internal.ChannelFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okio.Buffer
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

// CommentBottomSheetViewModel.kt (replace the whole class)
// CommentBottomSheetViewModel.kt (replace the whole class)
@HiltViewModel
class CommentBottomSheetViewModel @Inject constructor(
    private val addCommentUseCase: AddCommentUseCase,
    private val addReplyUseCase: AddReplyUseCase,
    private val getCommentUseCase: GetCommentUseCase,
    private val observeRepliesUseCase: ObserveRepliesUseCase,
    private val observeLikedCommentsUseCase: ObserveLikedCommentsUseCase,
    private val toggleCommentLikeUseCase: ToggleCommentLikeUseCase,
    private val editCommentUseCase: EditCommentUseCase,
    private val deleteCommentUseCase: DeleteCommentUseCase,
    private val getCommentUserIdUseCase: GetCommentUserIdUseCase,
    private val observeBlockedUserIdsUseCase: ObserveBlockedUserIdsUseCase,
    private val blockUserUseCase: BlockUserUseCase
) : ViewModel() {

    private val _oneTimeEvents = Channel<CommentBottomSheetEvents>(Channel.BUFFERED)
    val oneTimeEvents = _oneTimeEvents.receiveAsFlow()

    private val _uiState = MutableStateFlow(CommentBottomSheetState())
    val uiState = _uiState.asStateFlow()

    private var postId: String? = null                       // the post whose comments are showing
    private var loadJob: Job? = null
    private val likeInProgress = mutableSetOf<String>()      // comments whose like is running
    private val busyComments = mutableSetOf<String>()        // comments with an edit or delete running

    // Which comments have their replies open, and how many replies each one shows: parentId -> limit
    private val expandedReplies = MutableStateFlow<Map<String, Int>>(emptyMap())

    private fun sendOneTimeEvents(events: CommentBottomSheetEvents) {
        viewModelScope.launch { _oneTimeEvents.send(events) }
    }

    fun onEvent(event: CommentBottomSheetEvents) {
        when (event) {
            is CommentBottomSheetEvents.SendComment -> sendComment(event.documentId)
            is CommentBottomSheetEvents.MakeComment -> _uiState.update { it.copy(commentText = event.comment) }
            is CommentBottomSheetEvents.LoadComment -> loadComments(event.documentId)
            is CommentBottomSheetEvents.LikeClicked -> likeComment(event.commentId, event.parentId)
            is CommentBottomSheetEvents.ProfileClicked -> openProfile(event.userId)
            is CommentBottomSheetEvents.EditComment -> runCommentAction(event.commentId) { post ->
                editCommentUseCase(post, event.commentId, event.newText, event.parentId)
            }
            is CommentBottomSheetEvents.DeleteComment -> runCommentAction(event.commentId) { post ->
                deleteCommentUseCase(post, event.commentId, event.parentId)
            }
            is CommentBottomSheetEvents.ReplyClicked -> startReply(event.commentId)
            CommentBottomSheetEvents.CancelReply -> _uiState.update { it.copy(replyTarget = null) }
            is CommentBottomSheetEvents.ToggleReplies -> toggleReplies(event.parentId)
            is CommentBottomSheetEvents.MoreReplies -> expandedReplies.update { current ->
                current + (event.parentId to ((current[event.parentId] ?: 0) + REPLY_PAGE))
            }
            is CommentBottomSheetEvents.BlockUser -> viewModelScope.launch {
                // On success their comments disappear by themselves
                blockUserUseCase(event.userId).onFailure { reportFailure(it) }
            }
            else -> Unit
        }
    }

    // ═════════ Sending a comment, or a reply ═════════

    private fun sendComment(documentId: String) {
        val text = _uiState.value.commentText
        val target = _uiState.value.replyTarget

        // Open the replies now, so the user's own reply appears under the comment they answered
        if (target != null) openReplies(target.parentId)

        viewModelScope.launch {
            try {
                if (target == null) {
                    addCommentUseCase(documentId, text)
                } else {
                    addReplyUseCase(
                        documentId, target.parentId, text,
                        // The "@name" is only for answering a REPLY; answering the comment itself needs none
                        replyToName = if (target.isReplyToReply) target.replyToName else null,
                        replyToUserId = if (target.isReplyToReply) target.replyToUserId else null,
                        answeredUserId = target.replyToUserId
                    ).getOrThrow()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("CommentSheet", "Comment not sent", e)
                // Give the user their text back (unless they already started something new)
                _uiState.update {
                    it.copy(
                        commentText = if (it.commentText.isEmpty()) text else it.commentText,
                        replyTarget = it.replyTarget ?: target
                    )
                }
                // Only a few failures have their own wording. The rest say "couldn't post".
                val failure = (e as? CommentException)?.failure?.takeIf {
                    it == CommentFailure.CommentUnavailable || it == CommentFailure.NetworkIssue ||
                            it == CommentFailure.EmptyText || it == CommentFailure.TooLong
                } ?: CommentFailure.SendFailed
                sendOneTimeEvents(CommentBottomSheetEvents.OneTimeEvents.ShowMessage(failure))
            }
        }
        _uiState.update { it.copy(commentText = "", replyTarget = null) }
    }

    // ═════════ Choosing who to answer ═════════

    private fun startReply(commentId: String) {
        // The row may be a top-level comment or a reply: look it up in what is on screen
        val comment = _uiState.value.items
            .filterIsInstance<CommentListItem.Comment>()
            .map { it.comment }
            .firstOrNull { it.commentId == commentId } ?: return

        _uiState.update {
            it.copy(
                replyTarget = ReplyTarget(
                    // answering a reply puts the new one under the SAME top-level comment
                    parentId = comment.parentId ?: commentId,
                    replyToName = comment.name.orEmpty(),
                    replyToUserId = comment.userId,
                    isReplyToReply = comment.parentId != null
                )
            )
        }
    }

    // ═════════ Opening and closing replies ═════════

    private fun openReplies(parentId: String) {
        expandedReplies.update { if (parentId in it) it else it + (parentId to REPLY_PAGE) }
    }

    private fun toggleReplies(parentId: String) {
        expandedReplies.update { current ->
            if (parentId in current) current - parentId else current + (parentId to REPLY_PAGE)
        }
    }

    // ═════════ The list ═════════

    // Streams become one list: the comments, which of them I liked, the replies of the open ones,
// and who I blocked
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun loadComments(documentId: String) {
        // The sheet is rebuilt on rotation and asks again: the streams are already running
        if (postId == documentId && loadJob?.isActive == true) return
        postId = documentId
        val me = getCommentUserIdUseCase()

        // The replies of every OPEN comment, as one map. Opening or closing a comment restarts it.
        val repliesByParent: Flow<Map<String, List<CommentModel>>> =
            expandedReplies.flatMapLatest { expanded ->
                if (expanded.isEmpty()) {
                    flowOf(emptyMap())
                } else {
                    combine(expanded.map { (parentId, limit) ->
                        observeRepliesUseCase(documentId, parentId, limit)
                            // One failing reply stream (say, a rules problem) must not freeze the whole list
                            .catch { error ->
                                Log.w("CommentSheet", "Replies stream stopped for $parentId", error)
                                emit(emptyList())
                            }
                            .map { replies -> parentId to replies }
                    }) { pairs -> pairs.toMap() }
                }
            }

        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            combine(
                getCommentUseCase(documentId),
                observeLikedCommentsUseCase(documentId),
                repliesByParent,
                expandedReplies,
                observeBlockedUserIdsUseCase()
            ) { comments, likedIds, replies, limits, blockedIds ->
                // The two screen-only fields: did I like it, and is it mine
                fun CommentModel.forScreen() = copy(
                    isLiked = commentId?.let { it in likedIds } == true,
                    ownedByMe = me != null && userId == me
                )
                buildItems(
                    comments.map { it.forScreen() },
                    replies.mapValues { (_, list) -> list.map { it.forScreen() } },
                    limits,
                    blockedIds
                )
            }
                .catch { error -> Log.w("CommentSheet", "Comments stream stopped", error) }
                .collect { items -> _uiState.update { it.copy(items = items) } }
        }
    }
    // Lays out the rows: each comment, then (if it has replies) its replies and one toggle row
    private fun buildItems(
        comments: List<CommentModel>,
        repliesByParent: Map<String, List<CommentModel>>,
        limits: Map<String, Int>,
        blockedIds: Set<String>
    ): List<CommentListItem> = buildList {
        for (comment in comments) {
            val id = comment.commentId ?: continue

            // Old test data from the placeholder version: not shown at all
            if (comment.deletedAt != null) continue

            // Comments by people I blocked, and the replies under them, are hidden
            if (comment.userId in blockedIds) continue

            add(CommentListItem.Comment(comment))

            // No replies, no replies row. A count of 0 (or a missing or negative one) shows nothing.
            val replyCount = comment.replyCount
            if (replyCount < 1) continue

            val loaded = repliesByParent[id]
            if (loaded == null) {
                // Closed (or still loading): offer to open them. "View 1 reply" / "View 2 replies"
                add(CommentListItem.RepliesToggle(id, replyCount, RepliesToggleMode.ShowReplies))
            } else {
                loaded.filterNot { it.userId in blockedIds }
                    .forEach { add(CommentListItem.Comment(it)) }
                // A full page that doesn't cover every reply means there are more to fetch
                val hasMore = loaded.size >= (limits[id] ?: 0) && replyCount > loaded.size
                add(
                    CommentListItem.RepliesToggle(
                        id, replyCount,
                        if (hasMore) RepliesToggleMode.ShowMore else RepliesToggleMode.HideReplies
                    )
                )
            }
        }
    }

    // ═════════ Liking, editing, deleting, profiles (unchanged from 3b) ═════════

    private fun likeComment(commentId: String, parentId: String?) {
        val post = postId ?: return
        if (!likeInProgress.add(commentId)) return
        viewModelScope.launch {
            try {
                toggleCommentLikeUseCase(post, commentId, parentId).onFailure { reportFailure(it) }
            } finally {
                likeInProgress.remove(commentId)
            }
        }
    }

    private fun runCommentAction(commentId: String, action: suspend (postId: String) -> Result<Unit>) {
        val post = postId ?: return
        if (!busyComments.add(commentId)) return

        viewModelScope.launch {
            try {
                action(post).onFailure { reportFailure(it) }
            } finally {
                busyComments.remove(commentId)
            }
        }
    }

    private fun reportFailure(error: Throwable) {
        val failure = (error as? CommentException)?.failure ?: CommentFailure.Unknown
        sendOneTimeEvents(CommentBottomSheetEvents.OneTimeEvents.ShowMessage(failure))
    }

    private fun openProfile(userId: String) {
        sendOneTimeEvents(
            CommentBottomSheetEvents.OneTimeEvents.OpenProfile(
                userId = userId,
                isOwnProfile = userId == getCommentUserIdUseCase()
            )
        )
    }

    private companion object {
        const val REPLY_PAGE = 10    // replies shown at a time
    }
}