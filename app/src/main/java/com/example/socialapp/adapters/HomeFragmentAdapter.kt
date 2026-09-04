package com.example.socialapp.adapters


import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.socialapp.R
import com.example.socialapp.data.Post
import com.example.socialapp.databinding.HomeFragmentFeedBinding
import com.example.socialapp.feature_socialApp.feature_homeFragment.presentation.FollowButtonState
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

    private val onFollowClick: (Post) -> Unit
) :
    ListAdapter<Post, HomeFragmentAdapter.ReferenceToViewHolderViews>(diffCallback) {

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

    // The inner holds reference to the viewHolder
    //You will later using in onBindViewHolder function to access view in the viewHolder layout
    inner class ReferenceToViewHolderViews(val binding: HomeFragmentFeedBinding) :
        RecyclerView.ViewHolder(binding.root) {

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

            binding.tvContentContent.text = post.content

            binding.tvReadMore.text = if (post.isExpanded) "read less" else "read more"
            binding.tvReadMore.setOnClickListener {
                onReadMoreClick(post)
            }


            if (!post.imagePostList.isNullOrEmpty()) {
                post.imagePostList?.firstOrNull()?.let { image ->
                    Glide.with(binding.root).load(image).into(binding.ImContentDisplay)
                }
                binding.ImContentDisplay.visibility = View.VISIBLE
            } else {
                binding.ImContentDisplay.visibility = View.INVISIBLE
            }

            val formatter = SimpleDateFormat(
                "dd MM yyyy, h: mm a",
                Locale.getDefault()
            ) // This gives output has this 18 Jul 2026, 9:45 AM
            binding.tvTimeStamp.text = formatter.format(Date(post.timestamp))


            binding.ibLikeButton.setOnClickListener {
                onLikeClick(post)
            }
            if (post.liked) binding.ibLikeButton.setImageResource(R.drawable.ic_thumb_up_filledblue) else binding.ibLikeButton.setImageResource(
                R.drawable.like_button
            )
            binding.tvLikeCount.text = post.likeCount.toString()

            binding.ibCommentButton.setOnClickListener {
                onCommentClick(post)
            }

            binding.tvNoOfComment.text =
                "${post.commentCount} ${if (post.commentCount == 1) "Comment" else "Comments"}"


            binding.ibShareButton.setOnClickListener {
                onShareClick(post)
            }

            binding.ibThreeVerticalButton.setOnClickListener {
                onMoreClick(post, binding.ibThreeVerticalButton)
            }



            binding.btnFollow.setOnClickListener {
                onFollowClick(post)
            }


            // This state is exposed by the viewModel and given to the homeFragment Screen
            // It is passed on to the adapter class

            when (val state = followButtonState) {

                is FollowButtonState.IsLoading -> {
                    if (state.targetUserId == post.userId) {
                        binding.btnFollow.isEnabled = false
                    } else {
                        binding.btnFollow.isEnabled = true
                    }
                }

                is FollowButtonState.Following -> {
                    if (state.targetUserId == post.userId) {
                        binding.btnFollow.isEnabled = true
                    } else {
                        binding.btnFollow.isEnabled = true
                    }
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
        return ReferenceToViewHolderViews(view)  // constructor call (ReferenceToViewHolderViews(view)) instantiate the inner class
    }

    override fun onBindViewHolder(
        holder: ReferenceToViewHolderViews,
        position: Int
    ) {

        val post =
            getItem(position) // Give me the Post stored at this position in the ListAdapter's current list
        holder.bind(post) // The content are then binded to the viewHolder view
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

            // for this if two lists have the same no of ids, then it compares all the
            // fields of the ids and efficiently updates changes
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


    // This function is used to draw something the space obtained between the item viewHolder
    override fun onDraw(
        c: Canvas,
        parent: RecyclerView,
        state: RecyclerView.State
    ) {
        super.onDraw(c, parent, state)

        // This code line below is to like get the left
        val left = parent.paddingLeft
        val right = parent.width - parent.paddingRight
        val childCount =
            parent.childCount // get the no of item(inflated viewHolder) that is presently showing
        for (williams in 0 until childCount - 1) {
            val child = parent.getChildAt(williams)
            val params = child.layoutParams as RecyclerView.LayoutParams
            val topOfDivider = child.bottom + params.bottomMargin
            val dividerAppearance = topOfDivider + space


            //
            c.drawRect(
                left.toFloat(),
                topOfDivider.toFloat(),
                right.toFloat(),
                dividerAppearance.toFloat(),
                paint
            )
        }

    }

    // This function is used to get space between item viewHolders
    override fun getItemOffsets(
        outRect: Rect,
        view: View,
        parent: RecyclerView,
        state: RecyclerView.State
    ) {
        val position =
            parent.getChildAdapterPosition(view)  // get the viewHolder position on the list
        val itemCount = state.itemCount // get the number of viewHolder in the list

        if (position < itemCount - 1) {
            outRect.bottom = space
        }

    }

}