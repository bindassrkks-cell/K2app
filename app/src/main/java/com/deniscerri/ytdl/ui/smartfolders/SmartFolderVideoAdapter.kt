package com.deniscerri.ytdl.ui.smartfolders

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.deniscerri.ytdl.R
import com.deniscerri.ytdl.database.models.ResultItem
import com.squareup.picasso.Picasso

class SmartFolderVideoAdapter(
    private val onClick: (ResultItem) -> Unit
) : ListAdapter<ResultItem, SmartFolderVideoAdapter.VideoViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VideoViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_smart_folder_video, parent, false)
        return VideoViewHolder(view, onClick)
    }

    override fun onBindViewHolder(holder: VideoViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class VideoViewHolder(
        itemView: View,
        private val onClick: (ResultItem) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {
        private val thumbnail = itemView.findViewById<ImageView>(R.id.video_thumbnail)
        private val title = itemView.findViewById<TextView>(R.id.video_title)
        private val author = itemView.findViewById<TextView>(R.id.video_author)
        private val duration = itemView.findViewById<TextView>(R.id.video_duration)

        fun bind(item: ResultItem) {
            title.text = item.title
            author.text = item.author.ifBlank { item.website }
            duration.text = item.duration.takeIf { it.isNotBlank() && it != "0" }.orEmpty()
            if (item.thumb.isBlank()) {
                thumbnail.setImageResource(R.drawable.ic_play)
            } else {
                Picasso.get()
                    .load(item.thumb)
                    .placeholder(R.drawable.ic_play)
                    .error(R.drawable.ic_play)
                    .fit()
                    .centerCrop()
                    .into(thumbnail)
            }
            itemView.setOnClickListener { onClick(item) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<ResultItem>() {
            override fun areItemsTheSame(oldItem: ResultItem, newItem: ResultItem): Boolean =
                oldItem.url == newItem.url && oldItem.playlistIndex == newItem.playlistIndex

            override fun areContentsTheSame(oldItem: ResultItem, newItem: ResultItem): Boolean = oldItem == newItem
        }
    }
}
