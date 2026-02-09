package com.example.gal

import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore

data class MediaItem(val id: Long, val uri: Uri, val isVideo: Boolean, val path: String = "", val dateAdded: Long = 0)
data class MediaFolder(val name: String, val items: List<MediaItem>, val cover: Uri?)

enum class MediaType {
    IMAGE, VIDEO, GIF, RAW, SVG, OTHER
}

fun getMediaType(path: String): MediaType = when {
    path.endsWith(".gif", ignoreCase = true) -> MediaType.GIF
    path.endsWith(".raw", ignoreCase = true) || 
    path.endsWith(".dng", ignoreCase = true) || 
    path.endsWith(".nef", ignoreCase = true) -> MediaType.RAW
    path.endsWith(".svg", ignoreCase = true) -> MediaType.SVG
    path.endsWith(".mp4", ignoreCase = true) || 
    path.endsWith(".mkv", ignoreCase = true) || 
    path.endsWith(".webm", ignoreCase = true) || 
    path.endsWith(".mov", ignoreCase = true) || 
    path.endsWith(".avi", ignoreCase = true) || 
    path.endsWith(".3gp", ignoreCase = true) -> MediaType.VIDEO
    path.endsWith(".jpg", ignoreCase = true) || 
    path.endsWith(".jpeg", ignoreCase = true) || 
    path.endsWith(".png", ignoreCase = true) || 
    path.endsWith(".webp", ignoreCase = true) || 
    path.endsWith(".bmp", ignoreCase = true) -> MediaType.IMAGE
    else -> MediaType.OTHER
}

object MediaStoreRepository {
    // Load media grouped by folder (bucket_display_name) with filtering/sorting
    suspend fun loadMediaFolders(
        sortOption: String = "date",
        sortAscending: Boolean = false,
        filterTypes: Set<MediaType> = setOf(MediaType.IMAGE, MediaType.VIDEO, MediaType.GIF, MediaType.RAW, MediaType.SVG),
        hiddenFolders: Set<String> = emptySet()
    ): List<MediaFolder> {
        val ctx = AppContextHolder.appContext ?: return emptyList()
        val map = linkedMapOf<String, MutableList<MediaItem>>()

        // Images
        val imgProj = arrayOf(
            MediaStore.Images.Media._ID, 
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media.DATA,
            MediaStore.Images.Media.DATE_ADDED
        )
        val imgCur = ctx.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            imgProj,
            null,
            null,
            "date_added DESC"
        )
        imgCur?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val bucketCol = c.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            val pathCol = c.getColumnIndex(MediaStore.Images.Media.DATA)
            val dateCol = c.getColumnIndex(MediaStore.Images.Media.DATE_ADDED)
            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val bucket = if (bucketCol >= 0) c.getString(bucketCol) ?: "Unknown" else "Unknown"
                val path = if (pathCol >= 0) c.getString(pathCol) ?: "" else ""
                val dateAdded = if (dateCol >= 0) c.getLong(dateCol) else 0L
                val mediaType = getMediaType(path)
                
                // Filter by type
                if (mediaType !in filterTypes) continue
                
                val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                val list = map.getOrPut(bucket) { mutableListOf() }
                list.add(MediaItem(id, uri, false, path, dateAdded))
            }
        }

        // Videos
        val vidProj = arrayOf(
            MediaStore.Video.Media._ID, 
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.DATE_ADDED
        )
        val vidCur = ctx.contentResolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            vidProj,
            null,
            null,
            "date_added DESC"
        )
        vidCur?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val bucketCol = c.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            val pathCol = c.getColumnIndex(MediaStore.Video.Media.DATA)
            val dateCol = c.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val bucket = if (bucketCol >= 0) c.getString(bucketCol) ?: "Unknown" else "Unknown"
                val path = if (pathCol >= 0) c.getString(pathCol) ?: "" else ""
                val dateAdded = if (dateCol >= 0) c.getLong(dateCol) else 0L
                val mediaType = getMediaType(path)
                
                // Filter by type
                if (mediaType !in filterTypes) continue
                
                val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                val list = map.getOrPut(bucket) { mutableListOf() }
                list.add(MediaItem(id, uri, true, path, dateAdded))
            }
        }

        // Build folders list, filter hidden ones, apply sorting
        val folders = mutableListOf<MediaFolder>()
        for ((name, items) in map) {
            if (name in hiddenFolders) continue
            
            val sortedItems = when (sortOption) {
                "name" -> items.sortedBy { it.uri.lastPathSegment }
                "size" -> items.sortedBy { it.uri.toString().length }
                else -> items.sortedBy { it.dateAdded } // date
            }
            val finalItems = if (sortAscending) sortedItems else sortedItems.reversed()
            
            val cover = finalItems.firstOrNull()?.uri
            folders.add(MediaFolder(name, finalItems, cover))
        }
        return folders
    }
}
