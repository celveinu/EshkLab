package com.eshklab.player.data

import android.content.Context
import android.provider.MediaStore
import com.eshklab.player.model.Album
import com.eshklab.player.model.Song

object SongRepository {

    /** Reads every music file the system has indexed (including new downloads). */
    fun load(context: Context): List<Song> {
        val result = ArrayList<Song>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
        )
        val selection =
            "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 30000"

        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            null,
        )?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            while (c.moveToNext()) {
                val artist = c.getString(artistCol).orEmpty()
                result.add(
                    Song(
                        id = c.getLong(idCol),
                        title = c.getString(titleCol).orEmpty().ifBlank { "Unknown title" },
                        artist = if (artist.isBlank() || artist == "<unknown>") "Unknown artist" else artist,
                        album = c.getString(albumCol).orEmpty().ifBlank { "Unknown album" },
                        albumId = c.getLong(albumIdCol),
                        durationMs = c.getLong(durCol),
                    )
                )
            }
        }
        result.sortBy { it.title.lowercase() }
        return result
    }

    fun groupAlbums(songs: List<Song>): List<Album> =
        songs.groupBy { it.albumId }
            .map { (id, list) ->
                val first = list.first()
                val artists = list.map { it.artist }.distinct()
                Album(
                    id = id,
                    name = first.album,
                    artist = if (artists.size == 1) artists[0] else "Various artists",
                    songs = list,
                )
            }
            .sortedBy { it.name.lowercase() }
}
