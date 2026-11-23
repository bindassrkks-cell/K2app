package com.deniscerri.ytdl.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.deniscerri.ytdl.database.models.SmartFolder
import kotlinx.coroutines.flow.Flow

@Dao
interface SmartFolderDao {
    @Query("SELECT * FROM smart_folders ORDER BY createdAt DESC, id DESC")
    fun getAll(): Flow<List<SmartFolder>>

    @Query("SELECT * FROM smart_folders WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SmartFolder?

    @Query("DELETE FROM smart_folders WHERE sourceKey = :sourceKey")
    suspend fun deleteBySourceKey(sourceKey: String)

    @Query("DELETE FROM smart_folders")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(folder: SmartFolder): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(folders: List<SmartFolder>): List<Long>

    @Transaction
    suspend fun replaceForSource(sourceKey: String, folders: List<SmartFolder>) {
        deleteBySourceKey(sourceKey)
        insertAll(folders)
    }
}
