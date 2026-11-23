package com.deniscerri.ytdl.database.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.deniscerri.ytdl.database.DBManager
import com.deniscerri.ytdl.database.models.ResultItem
import com.deniscerri.ytdl.database.models.SmartFolder
import com.deniscerri.ytdl.database.repository.SmartFolderRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext

class SmartFolderViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SmartFolderRepository(DBManager.getInstance(application).smartFolderDao)

    val folders: StateFlow<List<SmartFolder>> = repository.folders.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    suspend fun replaceForSource(sourceUrl: String, items: List<ResultItem>) =
        withContext(Dispatchers.IO) { repository.replaceForSource(sourceUrl, items) }

    suspend fun getFolder(id: Long): SmartFolder? = withContext(Dispatchers.IO) {
        repository.getFolder(id)
    }

    fun decodeItems(folder: SmartFolder): List<ResultItem> = repository.decodeItems(folder)

    suspend fun deleteAll() = withContext(Dispatchers.IO) { repository.deleteAll() }
}
