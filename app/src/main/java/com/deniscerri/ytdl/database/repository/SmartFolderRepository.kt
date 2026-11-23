package com.deniscerri.ytdl.database.repository

import com.deniscerri.ytdl.database.dao.SmartFolderDao
import com.deniscerri.ytdl.database.models.ResultItem
import com.deniscerri.ytdl.database.models.SmartFolder
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import java.net.URI

class SmartFolderRepository(private val dao: SmartFolderDao) {
    val folders: Flow<List<SmartFolder>> = dao.getAll()
    private val gson = Gson()
    private val resultItemsType = object : TypeToken<List<ResultItem>>() {}.type

    suspend fun replaceForSource(sourceUrl: String, items: List<ResultItem>) {
        val sourceKey = normalizeSourceKey(sourceUrl)
        if (items.isEmpty()) {
            dao.replaceForSource(sourceKey, emptyList())
            return
        }
        val chunks = items.chunked(10)
        val explicitTitle = items.firstOrNull {
            it.playlistTitle.isNotBlank() && it.playlistTitle != KUPIDO2_SEARCH
        }?.playlistTitle?.trim()
        val fallbackTitle = sourceTitle(sourceUrl)
        val baseTitle = explicitTitle?.takeIf { it.isNotBlank() } ?: fallbackTitle
        val createdAt = System.currentTimeMillis()
        val folders = chunks.mapIndexed { index, chunk ->
            val title = if (chunks.size > 1) "$baseTitle ${index + 1}" else baseTitle
            SmartFolder(
                sourceKey = sourceKey,
                sourceUrl = sourceUrl,
                title = title,
                website = chunk.firstOrNull { it.website.isNotBlank() }?.website.orEmpty(),
                thumbnailUrl = chunk.firstOrNull { it.thumb.isNotBlank() }?.thumb.orEmpty(),
                videoCount = chunk.size,
                itemsJson = gson.toJson(chunk, resultItemsType),
                createdAt = createdAt
            )
        }
        dao.replaceForSource(sourceKey, folders)
    }

    suspend fun getFolder(id: Long): SmartFolder? = dao.getById(id)

    fun decodeItems(folder: SmartFolder): List<ResultItem> =
        gson.fromJson<List<ResultItem>>(folder.itemsJson, resultItemsType) ?: emptyList()

    suspend fun deleteAll() = dao.deleteAll()

    private fun normalizeSourceKey(sourceUrl: String): String {
        val value = sourceUrl.trim()
        return try {
            val uri = URI(value).normalize()
            val scheme = uri.scheme?.lowercase()
            val host = uri.host?.lowercase()?.removePrefix("www.")
            if (host == null) value.trimEnd('/').substringBefore('#')
            else URI(scheme, uri.userInfo, host, uri.port, uri.path?.trimEnd('/').orEmpty(), uri.query, null).toString()
        } catch (_: Exception) {
            value.trimEnd('/').substringBefore('#')
        }
    }

    private fun sourceTitle(sourceUrl: String): String {
        return try {
            val uri = URI(sourceUrl.trim())
            val host = uri.host?.removePrefix("www.")?.takeIf { it.isNotBlank() }
            host ?: uri.rawQuery?.substringAfter('=')?.replace('+', ' ')?.takeIf { it.isNotBlank() }
                ?: sourceUrl.trim().ifBlank { "Smart Folder" }
        } catch (_: Exception) {
            sourceUrl.substringAfter("://", sourceUrl).substringBefore('/').removePrefix("www.")
                .ifBlank { sourceUrl.trim().ifBlank { "Smart Folder" } }
        }
    }

    companion object {
        private const val KUPIDO2_SEARCH = "KUPIDO2_SEARCH"
    }
}
