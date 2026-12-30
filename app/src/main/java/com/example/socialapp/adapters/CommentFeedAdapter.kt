package com.example.socialapp.adapters

import android.R.id.bold
import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.ColorUtils
import androidx.core.text.bold
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePaddingRelative
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.socialapp.R
import com.example.socialapp.databinding.CommentItemFeedBinding
import com.example.socialapp.databinding.CommentRepliesToggleBinding
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentModel
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.presentation.CommentListItem
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.presentation.RepliesToggleMode
import com.google.android.material.color.MaterialColors

//The type argument provided to the List include the item type(CommentModel) and the viewHolder type()
// so it an know what type of item it is comparing and what type of viewHolder it is working with

class CommentFeedAdapter(
    private val onProfileClick: (userId: String) -> Unit,
    private val onLikeClick: (CommentModel) -> Unit,
    private val onMoreClick: (CommentModel, View) -> Unit,
    private val onReplyClick: (CommentModel) -> Unit,
    private val onToggleClick: (CommentListItem.RepliesToggle) -> Unit
) : ListAdapter<CommentListItem, RecyclerView.ViewHolder>(diffUtil) {

    // Comment to flash once. The sheet sets it and the row clears it after the animation starts.
    var highlightedCommentId: String? = null

    // ═════════ Three kinds of row ═════════

    override fun getItemViewType(position: Int): Int = when (val item = getItem(position)) {
        // A reply is a comment that has a parent
        is CommentListItem.Comment -> if (item.comment.parentId != null) TYPE_REPLY else TYPE_COMMENT
        is CommentListItem.RepliesToggle -> TYPE_TOGGLE
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_TOGGLE) {
            ToggleViewHolder(CommentRepliesToggleBinding.inflate(inflater, parent, false))
        } else {
            CommentViewHolder(
                CommentItemFeedBinding.inflate(inflater, parent, false),
                isReply = viewType == TYPE_REPLY
            )
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is CommentListItem.Comment -> (holder as CommentViewHolder).bind(item.comment)
            is CommentListItem.RepliesToggle -> (holder as ToggleViewHolder).bind(item)
        }
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        super.onViewRecycled(holder)
        (holder as? CommentViewHolder)?.onRecycled()   // a recycled row must not keep a half-finished highlight
    }

    // ═════════ A comment or a reply ═════════

    inner class CommentViewHolder(
        val binding: CommentItemFeedBinding,
        private val isReply: Boolean
    ) : RecyclerView.ViewHolder(binding.root) {

        private var boundCommentId: String? = null            // which comment this row is showing
        private var highlightAnimator: ValueAnimator? = null  // the running fade (null when idle)

        init {
            // A reply is the same row, pushed to the right with a smaller photo.
            // Done once here, which is safe because replies and comments never share a row object.
            if (isReply) {
                val res = binding.root.resources
                binding.root.updatePaddingRelative(
                    start = binding.root.paddingStart + res.getDimensionPixelSize(R.dimen.reply_indent)
                )
                val avatar = res.getDimensionPixelSize(R.dimen.reply_avatar_size)
                binding.ivProfileImage.updateLayoutParams<ViewGroup.LayoutParams> {
                    width = avatar
                    height = avatar
                }
            }
        }

        fun bind(item: CommentModel) {
            // A row reused for a DIFFERENT comment must drop the old highlight.
            // A re-bind of the SAME comment (a like arrived) leaves a running highlight alone.
            if (boundCommentId != item.commentId) {
                stopHighlight()
                boundCommentId = item.commentId
            }


            binding.tvUsername.text = item.name
            binding.tvUserTitle.text = item.jobDescription
            binding.tvUserTitle.text = item.jobDescription
            binding.tvUserTitle.isVisible = !item.jobDescription.isNullOrBlank()   // no empty gap in the bubble
            val time = formatTimestamp(item.timestamp?.toDate()?.time)
            binding.tvTimestamp.text =
                if (item.editedAt != null) "$time · ${binding.root.context.getString(R.string.comment_edited)}" else time
            Glide.with(binding.root).load(item.imageProfilePic).into(binding.ivProfileImage)

            // Restore everything bindDeleted() may have changed on a recycled row
            binding.tvComment.text = commentText(item)
            binding.tvComment.setTypeface(null, Typeface.NORMAL)
            binding.tvComment.alpha = 1f
            binding.layoutReply.visibility = View.VISIBLE
            binding.layoutLike.visibility = View.VISIBLE

            binding.tvLikeCount.text = item.likeCount.toString()
            bindLike(item)

            // The photo and the name both open the author's profile
            val userId = item.userId
            val openProfile = View.OnClickListener { if (userId != null) onProfileClick(userId) }
            binding.ivProfileImage.setOnClickListener(openProfile)
            binding.tvUsername.setOnClickListener(openProfile)

            // Reply, like, and "⋮" now work on comments and replies alike
            binding.layoutReply.setOnClickListener { onReplyClick(item) }
            binding.layoutLike.setOnClickListener { onLikeClick(item) }
            // The "⋮" button is for my own comments only. Invisible, so the timestamp keeps its place.
            binding.btnMore.visibility = if (item.ownedByMe) View.VISIBLE else View.INVISIBLE
            binding.btnMore.setOnClickListener { onMoreClick(item, binding.btnMore) }

            startHighlightIfPending(item)
        }



        // The text of a reply to another REPLY starts with a bold, coloured "@name"
        private fun commentText(item: CommentModel): CharSequence {
            val text = item.commentText.orEmpty()
            val mention = item.replyToName
            if (mention.isNullOrBlank()) return text

            val accent = MaterialColors.getColor(binding.root, com.google.android.material.R.attr.colorPrimary)
            return buildSpannedString {
                color(accent) { bold { append("@$mention") } }
                append(" ")
                append(text)
            }
        }

        // The heart is filled and red when I liked it, an outline otherwise
        private fun bindLike(item: CommentModel) {
            binding.ivLike.setImageResource(
                if (item.isLiked) R.drawable.ic_thumb_up_filledblue else R.drawable.like_button
            )
            val attr = if (item.isLiked) com.google.android.material.R.attr.colorError
            else com.google.android.material.R.attr.colorOnSurface
            ImageViewCompat.setImageTintList(
                binding.ivLike, ColorStateList.valueOf(MaterialColors.getColor(binding.root, attr))
            )
        }

        fun stopHighlight() {
            highlightAnimator?.cancel()
            highlightAnimator = null
            binding.root.background = null
        }

        fun onRecycled() {
            stopHighlight()
            boundCommentId = null
        }

        // Tints the row, then fades it to transparent. Plays only for the pending comment.
        private fun startHighlightIfPending(item: CommentModel) {
            if (item.commentId == null || item.commentId != highlightedCommentId) return
            highlightedCommentId = null   // play once, even if the row is rebound later

            val base = MaterialColors.getColor(binding.root, com.google.android.material.R.attr.colorPrimary)
            val tint = ColorUtils.setAlphaComponent(base, 70)

            binding.root.setBackgroundColor(tint)
            highlightAnimator = ValueAnimator.ofObject(ArgbEvaluator(), tint, Color.TRANSPARENT).apply {
                startDelay = 800
                duration = 1500
                addUpdateListener { binding.root.setBackgroundColor(it.animatedValue as Int) }
                start()
            }
        }

        // "now", 30s, 5m, 2hr, 3d. A comment still being saved has no time yet: that counts as "now".
        private fun formatTimestamp(timestamp: Long?): String {
            val context = binding.root.context
            if (timestamp == null) return context.getString(R.string.comment_now)

            // coerceAtLeast: a phone clock slightly behind the server must not show a negative time
            val seconds = ((System.currentTimeMillis() - timestamp) / 1000).coerceAtLeast(0)
            val minutes = seconds / 60
            val hours = minutes / 60
            val days = hours / 24
            return when {
                seconds < 10 -> context.getString(R.string.comment_now)
                seconds < 60 -> "${seconds}s"
                minutes < 60 -> "${minutes}m"
                hours < 24 -> "${hours}hr"
                else -> "${days}d"
            }
        }
    }

    // ═════════ "View 3 replies" / "View more replies" / "Hide replies" ═════════

    inner class ToggleViewHolder(
        private val binding: CommentRepliesToggleBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        init {
            // Lines up with the replies above it: the same margin as a comment, plus the indent
            val res = binding.root.resources
            binding.tvToggleReplies.updatePaddingRelative(
                start = res.getDimensionPixelSize(R.dimen.space_m) + res.getDimensionPixelSize(R.dimen.reply_indent)
            )
        }

        fun bind(item: CommentListItem.RepliesToggle) {
            val res = binding.root.resources
            binding.tvToggleReplies.text = when (item.mode) {
                RepliesToggleMode.ShowReplies ->
                    res.getQuantityString(R.plurals.comment_view_replies, item.replyCount, item.replyCount)
                RepliesToggleMode.ShowMore -> res.getString(R.string.comment_view_more_replies)
                RepliesToggleMode.HideReplies -> res.getString(R.string.comment_hide_replies)
            }
            binding.tvToggleReplies.setOnClickListener { onToggleClick(item) }
        }
    }

    companion object {
        private const val TYPE_COMMENT = 0
        private const val TYPE_REPLY = 1
        private const val TYPE_TOGGLE = 2

        val diffUtil = object : DiffUtil.ItemCallback<CommentListItem>() {
            // The key stays the same when a row's numbers change, so DiffUtil updates the row in place
            override fun areItemsTheSame(old: CommentListItem, new: CommentListItem) = old.key == new.key
            override fun areContentsTheSame(old: CommentListItem, new: CommentListItem) = old == new
        }
    }
}