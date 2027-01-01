package com.example.socialapp.adapters


import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isInvisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.socialapp.R
import com.example.socialapp.data.Post
import com.example.socialapp.databinding.HomeFragmentFeedBinding
import com.example.socialapp.feature_socialApp.feature_homeFragment.presentation.state.FollowButtonState
import com.example.socialapp.feature_socialApp.feature_homeFragment.presentation.state.LikeButtonState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Things to come to mind when creating a Recycler view
//1) we need an adapter class -> The class(in this case HomeFragmentAdapter) must inherit from the adapter class that is nested in the public Recycler view class
// still on 1, to extend the adapter class, the adapter class requires a parameter of the viewHolder class to tell the recycler view what type of viewHolder it(adapter class) will use


class HomeFragmentAdapter(
    //Any class or fragment implementing this adapter, would receive the callbacks that are based on user actions
    // a callback is a piece of code that you give to another objet, when the objet detect something it alls the callback
    // now the homeFragmentScreen gives the callbacks to HomeFragment
    // detect user action all on the specific user action callback
    private val onLikeClick: (Post) -> Unit,

    private val onCommentClick: (Post) -> Unit,

    private val onShareClick: (Post) -> Unit,

    private val onProfileClick: (Post) -> Unit,

    private val onMoreClick: (Post, View) -> Unit,

    private val onReadMoreClick: (Post) -> Unit,

    private val onFollowClick: (Post) -> Unit,

    // false on someone's profile: you are already looking at them
    private val showFollowButton: Boolean = true
) :
    ListAdapter<Post, HomeFragmentAdapter.ReferenceToViewHolderViews>(diffCallback) {


    //"The adapter previously used userA(oldTargetUserId) to determine the appearance of a row,
    // so that row may need to be rebound because the state object no longer refers to A."
    //The reason for the oldTargetUserId
    var followButtonState: FollowButtonState = FollowButtonState.Initial
        set(value) {

            val oldTargetUserId = when (val oldState = field) {
                is FollowButtonState.IsLoading -> oldState.targetUserId
                is FollowButtonState.Following -> oldState.targetUserId
                is FollowButtonState.Error -> oldState.targetUserId
                FollowButtonState.Initial -> null
            }

            val newTargetUserId = when (value) {
                is FollowButtonState.IsLoading -> value.targetUserId
                is FollowButtonState.Following -> value.targetUserId
                is FollowButtonState.Error -> value.targetUserId
                FollowButtonState.Initial -> null
            }


            field = value

            currentList.forEachIndexed { index, post ->
                if (
                    post.userId == oldTargetUserId ||
                    post.userId == newTargetUserId
                ) {
                    notifyItemChanged(index)
                }
            }
        }

    var likeButtonState: LikeButtonState = LikeButtonState.Idle
        set(value) {

            val oldTargetPostDocumentId = when (val oldState = field) {
                is LikeButtonState.IsLoading -> oldState.postDocumentId
                LikeButtonState.Idle -> null
            }
            val newTargetPostDocumentId = when (value) {
                is LikeButtonState.IsLoading -> value.postDocumentId
                LikeButtonState.Idle -> null
            }

            field = value

            currentList.forEachIndexed { index, post ->
                if (post.documentId == oldTargetPostDocumentId || post.documentId == newTargetPostDocumentId) {
                    notifyItemChanged(index)
                }
            }


        }


    // Who is looking at the feed. Only the author gets the "⋮" menu on a post.
    var currentUserId: String? = null
        set(value) {
            if (field == value) return
            field = value
            notifyItemRangeChanged(0, itemCount)
        }

    // The inner holds reference to the viewHolder
    //You will later using in onBindViewHolder function to access view in the viewHolder layout
    inner class ReferenceToViewHolderViews(val binding: HomeFragmentFeedBinding) :
        RecyclerView.ViewHolder(binding.root) {


        // Moved out of bind() since it doesn't depend on `post` and shouldn't be
        // recreated on every bind call.
        private val formatter = SimpleDateFormat(
            "dd MM yyyy, h:mm a",
            Locale.getDefault()
        ) // e.g. 18 Jul 2026, 9:45 AM


        fun bind(post: Post) {

            binding.tvContentProfileName.text = post.name

            Glide
                .with(binding.root)
                .load(post.profileImagePic)
                .placeholder(R.drawable.ic_placeholder)
                .into(binding.imContentProfilePic)

            binding.imContentProfilePic.setOnClickListener {
                onProfileClick(post)
            }

            binding.tvContentProfileName.setOnClickListener {
                onProfileClick(post)
            }

            binding.tvContentContent.text = post.content

            binding.tvReadMore.text = if (post.isExpanded) "read less" else "read more"
            binding.tvReadMore.setOnClickListener {
                onReadMoreClick(post)
            }

            //passing the postImages to the PostImageCarousel class
            if (post.imagePostList.isNotEmpty()) {
                binding.postImageCarousel.visibility = View.VISIBLE
                binding.postImageCarousel.setImages(post.imagePostList)
            } else {
                binding.postImageCarousel.visibility = View.GONE
            }

            val posted = formatter.format(Date(post.timestamp))
            binding.tvTimeStamp.text =
                if (post.editedAt != null) "$posted · ${binding.root.context.getString(R.string.post_edited)}" else posted

            binding.ibLikeButton.setOnClickListener {
                onLikeClick(post)
            }

            if (post.liked) {
                binding.ibLikeButton.setImageResource(R.drawable.ic_thumb_up_filledblue)
            } else {
                binding.ibLikeButton.setImageResource(R.drawable.like_button)
            }

            when (val state = likeButtonState) {
                LikeButtonState.Idle -> {
                    binding.ibLikeButton.isEnabled = true
                }

                is LikeButtonState.IsLoading -> {
                    binding.ibLikeButton.isEnabled =
                        state.postDocumentId != post.documentId // (This is always false)
                }
            }

            binding.tvLikeCount.text = post.likeCount.toString()

            binding.ibCommentButton.setOnClickListener {
                onCommentClick(post)
            }

            // 0 and 1 → "Comment", 2 or more → "Comments"
            binding.tvNoOfComment.text =
                "${post.commentCount} ${if (post.commentCount <= 1) "Comment" else "Comments"}"

            binding.ibShareButton.setOnClickListener {
                onShareClick(post)
            }

            binding.ibThreeVerticalButton.setOnClickListener {
                onMoreClick(post, binding.ibThreeVerticalButton)
            }

            // Edit and Delete are for the author only. Invisible (not gone), so the layout keeps its shape.
            val isMine = post.userId != null && post.userId == currentUserId
            // My own post: Edit and Delete. Someone else's: Report and Block.
            // On a profile page (no Follow pill), my own posts have no menu.
            binding.ibThreeVerticalButton.isInvisible = isMine && !showFollowButton
            // You can't follow yourself
            binding.btnFollow.isInvisible = isMine || !showFollowButton

            binding.btnFollow.setOnClickListener {
                onFollowClick(post)
            }

            // This state is exposed by the viewModel and given to the homeFragment Screen
            // It is passed on to the adapter class
            when (val state = followButtonState) {

                is FollowButtonState.IsLoading -> {
                    binding.btnFollow.isEnabled = state.targetUserId != post.userId
                }

                is FollowButtonState.Following -> {
                    binding.btnFollow.isEnabled = true
                }

                FollowButtonState.Initial -> {
                    binding.btnFollow.isEnabled = true
                }

                is FollowButtonState.Error -> {
                    binding.btnFollow.isEnabled = true
                }
            }

            binding.btnFollow.text = if (post.isFollowing) "Following" else "Follow"
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ReferenceToViewHolderViews {

        val view =
            HomeFragmentFeedBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ReferenceToViewHolderViews(view) // instantiate the inner class
    }

    override fun onBindViewHolder(
        holder: ReferenceToViewHolderViews,
        position: Int
    ) {

        val post =
            getItem(position) // Get the Post stored at this position in the ListAdapter's current list
        holder.bind(post) // The content is then bound to the viewHolder view
    }

    companion object {
        //Old list: [Post(id=A), Post(id=B), Post(id=C)]
        //New list: [Post(id=A), Post(id=B), Post(id=C), Post(id=D)] ← new post added
        val diffCallback = object : DiffUtil.ItemCallback<Post>() {
            override fun areItemsTheSame(
                oldItem: Post,
                newItem: Post
            ): Boolean {
                return oldItem.documentId == newItem.documentId
            }

            // If two lists have the same number of ids, this compares all the
            // fields of matching ids and efficiently updates changes
            override fun areContentsTheSame(
                oldItem: Post,
                newItem: Post
            ): Boolean {
                return oldItem == newItem
            }
        }
    }
}

class ColouredSpace(private val space: Int) :
    RecyclerView.ItemDecoration() {

    private val paint = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    // Draws the divider space between item viewHolders
    override fun onDraw(
        c: Canvas,
        parent: RecyclerView,
        state: RecyclerView.State
    ) {
        super.onDraw(c, parent, state)

        val left = parent.paddingLeft
        val right = parent.width - parent.paddingRight
        val childCount =
            parent.childCount // number of item viewHolders currently showing

        for (i in 0 until childCount - 1) {
            val child = parent.getChildAt(i)
            val params = child.layoutParams as RecyclerView.LayoutParams
            val topOfDivider = child.bottom + params.bottomMargin
            val dividerAppearance = topOfDivider + space

            c.drawRect(
                left.toFloat(),
                topOfDivider.toFloat(),
                right.toFloat(),
                dividerAppearance.toFloat(),
                paint
            )
        }
    }

    // Reserves space between item viewHolders
    override fun getItemOffsets(
        outRect: Rect,
        view: View,
        parent: RecyclerView,
        state: RecyclerView.State
    ) {
        val position =
            parent.getChildAdapterPosition(view) // viewHolder position in the list
        val itemCount = state.itemCount // number of viewHolders in the list

        if (position < itemCount - 1) {
            outRect.bottom = space
        }
    }
}