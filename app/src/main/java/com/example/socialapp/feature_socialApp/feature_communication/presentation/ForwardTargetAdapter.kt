package com.example.socialapp.feature_socialApp.feature_communication.presentation

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.socialapp.R
import com.example.socialapp.databinding.ItemForwardTargetBinding

// Keep your own `package ...` line at the top, plus the imports Alt+Enter offers.

class ForwardTargetAdapter(
    private val onTargetClicked: (userId: String) -> Unit
) : ListAdapter<ForwardTarget, ForwardTargetAdapter.TargetViewHolder>(DIFF_CALLBACK) {

    inner class TargetViewHolder(
        private val binding: ItemForwardTargetBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(target: ForwardTarget) {
            binding.targetName.text = target.name
            // The checkbox only DISPLAYS the state; the whole row handles the tap.
            binding.targetCheckBox.isChecked = target.isSelected

            Glide.with(binding.targetImage)
                .load(target.imageUrl)
                .placeholder(R.drawable.ic_placeholder)
                .error(R.drawable.ic_placeholder)
                .circleCrop()
                .into(binding.targetImage)

            binding.root.setOnClickListener { onTargetClicked(target.userId) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = TargetViewHolder(
        ItemForwardTargetBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: TargetViewHolder, position: Int) =
        holder.bind(getItem(position))

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<ForwardTarget>() {
            override fun areItemsTheSame(old: ForwardTarget, new: ForwardTarget) =
                old.userId == new.userId

            override fun areContentsTheSame(old: ForwardTarget, new: ForwardTarget) = old == new
        }
    }
}