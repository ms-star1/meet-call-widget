package com.msstar.meetcallwidget.ui

import android.graphics.Bitmap
import android.util.LruCache
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.msstar.meetcallwidget.data.ContactItem
import com.msstar.meetcallwidget.databinding.ItemContactBinding

class ContactAdapter(
    private val onContactClick: (ContactItem) -> Unit
) : ListAdapter<ContactItem, ContactAdapter.ViewHolder>(DIFF_CALLBACK) {

    private val avatarCache = LruCache<Long, Bitmap>(80)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemContactBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(
        private val binding: ItemContactBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ContactItem) {
            binding.tvName.text = item.displayName
            binding.tvPhone.text = if (item.phoneNumbers.size > 1) {
                "${item.primaryPhone} (+${item.phoneNumbers.size - 1})"
            } else {
                item.primaryPhone
            }
            binding.tvMeetBadge.visibility = if (item.hasMeetData) View.VISIBLE else View.GONE

            val cached = avatarCache.get(item.contactId)
            val bitmap = cached ?: AvatarRenderer.renderCircularAvatar(
                context = binding.root.context,
                displayName = item.displayName,
                photoUri = item.photoUri,
                sizePx = 120
            ).also { avatarCache.put(item.contactId, it) }

            binding.ivAvatar.setImageBitmap(bitmap)

            binding.root.setOnClickListener {
                onContactClick(item)
            }
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<ContactItem>() {
            override fun areItemsTheSame(oldItem: ContactItem, newItem: ContactItem): Boolean =
                oldItem.contactId == newItem.contactId

            override fun areContentsTheSame(oldItem: ContactItem, newItem: ContactItem): Boolean =
                oldItem == newItem
        }
    }
}
