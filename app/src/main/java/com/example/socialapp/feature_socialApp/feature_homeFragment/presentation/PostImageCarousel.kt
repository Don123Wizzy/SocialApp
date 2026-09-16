package com.example.socialapp.feature_socialApp.feature_homeFragment.presentation

import android.content.Context
import android.util.AttributeSet
import android.util.Log
import android.view.LayoutInflater
import android.widget.FrameLayout
import com.example.socialapp.data.PostImage
import com.example.socialapp.databinding.ItemPostImageCarouselBinding


//My custom viewGroup class for Home Feed Image
class PostImageCarousel @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr : Int = 0
) : FrameLayout(context, attrs, defStyleAttr){

    private var aspectRatio = 0f

    private val binding: ItemPostImageCarouselBinding = ItemPostImageCarouselBinding.inflate(
        LayoutInflater.from(context),
        this,
        true
    )
    private val postImageAdapter = PostImageAdapter()

    init {
        binding.viewPager.adapter = postImageAdapter
    }

    fun setImages(images: List<PostImage>) {
        postImageAdapter.submitList(images)
        if (images.isNotEmpty()) {
            val firstImage = images.first()

            if (firstImage.width > 0 && firstImage.height > 0) {
                aspectRatio =
                    firstImage.height.toFloat() / firstImage.width.toFloat()

                requestLayout()
            }
        }
    }


    override fun onMeasure(
        widthMeasureSpec: Int,
        heightMeasureSpec: Int
    ) {
        val width = MeasureSpec.getSize(widthMeasureSpec)


        if (aspectRatio > 0f && width > 0) {

            val height = (width * aspectRatio).toInt()

            setMeasuredDimension(width, height)
            //This method must be called by onMeasure(int, int) to store the measured width and measured height.
            // Failing to do so will trigger an exception at measurement time.

            val childWidthSpec =
                MeasureSpec.makeMeasureSpec(
                    width,
                    MeasureSpec.EXACTLY
                )

            val childHeightSpec =
                MeasureSpec.makeMeasureSpec(
                    height,
                    MeasureSpec.EXACTLY
                )

            binding.root.measure(
                childWidthSpec,
                childHeightSpec
            )

        } else {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        }
    }


}