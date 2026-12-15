package com.eshklab.player.data

import android.content.Context
import android.database.Cursor
import android.os.Build
import android.provider.MediaStore
import com.eshklab.player.model.Album
import com.eshklab.player.model.Song

object SongRepository {

    /** Reads every music file the system has indexed (including new downloads). */
    fun load(context: Context): List<Song> {
        val result = ArrayList<Song>()
        val projection = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.RELATIVE_PATH,
            MediaStore.Audio.Media.COMPOSER,
        )
        if (Build.VERSION.SDK_INT >= 30) {
            projection.add(MediaStore.Audio.Media.GENRE)
            projection.add(MediaStore.Audio.Media.BITRATE)
        }
        val selection =
            "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 30000"

        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection.toTypedArray(),
            selection,
            null,
            null,
        )?.use { c ->
            while (c.moveToNext()) {
                val artist = c.text(MediaStore.Audio.Media.ARTIST)
                result.add(
                    Song(
                        id = c.number(MediaStore.Audio.Media._ID),
                        title = c.text(MediaStore.Audio.Media.TITLE).ifBlank { "Unknown title" },
                        artist = if (artist.isBlank() || artist == "<unknown>") "Unknown artist" else artist,
                        album = c.text(MediaStore.Audio.Media.ALBUM).ifBlank { "Unknown album" },
                        albumId = c.number(MediaStore.Audio.Media.ALBUM_ID),
                        durationMs = c.number(MediaStore.Audio.Media.DURATION),
                        year = c.number(MediaStore.Audio.Media.YEAR).toInt(),
                        track = (c.number(MediaStore.Audio.Media.TRACK) % 1000).toInt(),
                        genre = if (Build.VERSION.SDK_INT >= 30) c.text(MediaStore.Audio.Media.GENRE) else "",
                        composer = c.text(MediaStore.Audio.Media.COMPOSER),
                        mimeType = c.text(MediaStore.Audio.Media.MIME_TYPE),
                        sizeBytes = c.number(MediaStore.Audio.Media.SIZE),
                        bitrateKbps = if (Build.VERSION.SDK_INT >= 30) {
                            (c.number(MediaStore.Audio.Media.BITRATE) / 1000).toInt()
                        } else {
                            0
                        },
                        fileName = c.text(MediaStore.Audio.Media.DISPLAY_NAME),
                        folder = c.text(MediaStore.Audio.Media.RELATIVE_PATH),
                        dateAddedSec = c.number(MediaStore.Audio.Media.DATE_ADDED),
                    )
                )
            }
        }
        return result
    }

    private fun Cursor.text(column: String): String {
        val i = getColumnIndex(column)
        return if (i < 0) "" else getString(i).orEmpty()
    }

    private fun Cursor.number(column: String): Long {
        val i = getColumnIndex(column)
        return if (i < 0 || isNull(i)) 0L else getLong(i)
    }

    fun groupAlbums(songs: List<Song>): List<Album> =
        songs.groupBy { "${it.albumId}|${it.album}" }
            .map { (key, list) ->
                val first = list.first()
                val artists = list.map { it.artist }.distinct()
                Album(
                    id = key.hashCode().toLong(),
                    name = first.album,
                    artist = if (artists.size == 1) artists[0] else "Various artists",
                    songs = list,
                )
            }
            .sortedBy { it.name.lowercase() }
}
