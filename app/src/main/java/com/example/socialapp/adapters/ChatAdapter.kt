package com.example.socialapp.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.socialapp.data.Chat
import com.example.socialapp.databinding.ChatItemBinding

class  ChatAdapter(val contactItems : MutableList<Chat>) : RecyclerView.Adapter<ChatAdapter.ContactViewHolder>() {

    inner class ContactViewHolder(val binding: ChatItemBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ContactViewHolder {

        val binding = ChatItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ContactViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: ContactViewHolder,
        position: Int
    ) {
        val contact = contactItems[position]
        holder.binding.apply {
            this.tvTextUser.text = contact.userName
            this.tvLastMessage.text = contact.lastMessage
            this.tvTextTime.text = contact.textTime.toString()


            if (contact.unReadMessagesCount > 0){
                this.tvUnreadMessagesCount.text = contact.unReadMessagesCount.toString()
                this.tvUnreadMessagesCount.visibility = View.VISIBLE
            }else{
                this.tvUnreadMessagesCount.visibility = View.GONE
            }
        }
    }

    override fun getItemCount(): Int {
        return contactItems.size
    }

}