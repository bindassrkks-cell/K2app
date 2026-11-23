package com.deniscerri.ytdl.ui.smartfolders

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.LayoutRes
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.deniscerri.ytdl.R
import com.deniscerri.ytdl.database.models.SmartFolder
import com.squareup.picasso.Picasso

class SmartFolderAdapter(
    @LayoutRes private val itemLayout: Int,
    private val onClick: (SmartFolder) -> Unit
) : ListAdapter<SmartFolder, SmartFolderAdapter.FolderViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FolderViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(itemLayout, parent, false)
        return FolderViewHolder(view, onClick)
    }

    override fun onBindViewHolder(holder: FolderViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class FolderViewHolder(
        itemView: View,
        private val onClick: (SmartFolder) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {
        private val thumbnail = itemView.findViewById<ImageView>(R.id.folder_thumbnail)
        private val title = itemView.findViewById<TextView>(R.id.folder_title)
        private val count = itemView.findViewById<TextView>(R.id.folder_video_count)
        private val source = itemView.findViewById<TextView>(R.id.folder_source)

        fun bind(folder: SmartFolder) {
            title.text = folder.title
            count.text = itemView.context.getString(R.string.folder_video_count, folder.videoCount)
            source.text = folder.website.ifBlank { folder.sourceUrl }
            if (folder.thumbnailUrl.isBlank()) {
                thumbnail.setImageResource(R.drawable.ic_play)
            } else {
                Picasso.get()
                    .load(folder.thumbnailUrl)
                    .placeholder(R.drawable.ic_play)
                    .error(R.drawable.ic_play)
                    .fit()
                    .centerCrop()
                    .into(thumbnail)
            }
            itemView.setOnClickListener { onClick(folder) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<SmartFolder>() {
            override fun areItemsTheSame(oldItem: SmartFolder, newItem: SmartFolder): Boolean = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: SmartFolder, newItem: SmartFolder): Boolean = oldItem == newItem
        }
    }
}
