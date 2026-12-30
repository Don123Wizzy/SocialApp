package com.example.socialapp.feature_socialApp.feature_homeFragment.presentation

import android.content.Context
import android.util.AttributeSet
import android.util.Log
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.core.view.isVisible
import androidx.viewpager2.widget.ViewPager2
import com.example.socialapp.data.PostImage
import com.example.socialapp.databinding.ItemPostImageCarouselBinding
import com.google.android.material.tabs.TabLayoutMediator


//My custom viewGroup class for Home Feed Image
class PostImageCarousel @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private var aspectRatio = 1f                              // height ÷ width
    private var currentImages: List<PostImage> = emptyList()

    private val binding: ItemPostImageCarouselBinding = ItemPostImageCarouselBinding.inflate(
        LayoutInflater.from(context), this, true
    )
    private val postImageAdapter = PostImageAdapter()

    init {
        binding.viewPager.adapter = postImageAdapter

        // Keeps one dot per image and highlights the current one
        TabLayoutMediator(binding.tabDots, binding.viewPager) { _, _ -> }.attach()

        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) = showCounter(position)
        })
    }

    fun setImages(images: List<PostImage>) {
        // Same post being re-bound (a like, a follow): stay on the image the user is viewing
        if (images == currentImages) return
        currentImages = images

        // Always set the ratio, so a recycled row never keeps the previous post's shape
        val first = images.firstOrNull()
        aspectRatio = if (first != null && first.width > 0 && first.height > 0) {
            (first.height.toFloat() / first.width.toFloat()).coerceIn(MIN_RATIO, MAX_RATIO)
        } else {
            1f
        }

        // The counter and dots only make sense with more than one image
        binding.tvImageCounter.isVisible = images.size > 1
        binding.tabDots.isVisible = images.size > 1

        postImageAdapter.submitList(images) {
            binding.viewPager.setCurrentItem(0, false)        // a different post starts at image 1
            showCounter(0)
        }
        requestLayout()
    }

    private fun showCounter(position: Int) {
        binding.tvImageCounter.text = "${position + 1}/${currentImages.size}"
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val height = (MeasureSpec.getSize(widthMeasureSpec) * aspectRatio).toInt()
        super.onMeasure(
            widthMeasureSpec,
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY)
        )
    }

    private companion object {
        const val MIN_RATIO = 0.5f    // very wide photos
        const val MAX_RATIO = 1.25f   // tall photos stop at 4:5
    }
}