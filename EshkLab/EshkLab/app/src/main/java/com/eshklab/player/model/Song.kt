package com.eshklab.player.model

import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val year: Int = 0,
    val track: Int = 0,
    val genre: String = "",
    val composer: String = "",
    val mimeType: String = "",
    val sizeBytes: Long = 0L,
    val bitrateKbps: Int = 0,
    val fileName: String = "",
    val folder: String = "",
    val dateAddedSec: Long = 0L,
) {
    val uri: Uri
        get() = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
}

data class Album(
    val id: Long,
    val name: String,
    val artist: String,
    val songs: List<Song>,
)
