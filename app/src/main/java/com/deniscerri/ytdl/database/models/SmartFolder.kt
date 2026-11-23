package com.deniscerri.ytdl.database.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "smart_folders")
data class SmartFolder(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sourceKey: String,
    val sourceUrl: String,
    val title: String,
    val website: String,
    val thumbnailUrl: String,
    val videoCount: Int,
    val itemsJson: String,
    val createdAt: Long
)
