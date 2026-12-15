package com.eshklab.player.data

import android.content.Context
import com.eshklab.player.model.SongDetails
import org.json.JSONObject

/** Saves the details and lyrics the user typed for each song, on the phone. */
class DetailsStore(context: Context) {

    private val detailsPrefs = context.getSharedPreferences("eshklab_details", Context.MODE_PRIVATE)
    private val lyricsPrefs = context.getSharedPreferences("eshklab_lyrics", Context.MODE_PRIVATE)

    fun loadAllDetails(): Map<Long, SongDetails> {
        val result = HashMap<Long, SongDetails>()
        for ((key, value) in detailsPrefs.all) {
            val id = key.toLongOrNull() ?: continue
            val json = value as? String ?: continue
            try {
                val o = JSONObject(json)
                result[id] = SongDetails(
                    title = o.optString("title"),
                    artist = o.optString("artist"),
                    album = o.optString("album"),
                    genre = o.optString("genre"),
                    year = o.optString("year"),
                    composer = o.optString("composer"),
                    lyricist = o.optString("lyricist"),
                    language = o.optString("language"),
                )
            } catch (e: Exception) {
                // Skip a damaged entry.
            }
        }
        return result
    }

    fun saveDetails(id: Long, d: SongDetails) {
        if (d.isEmpty()) {
            detailsPrefs.edit().remove(id.toString()).apply()
            return
        }
        val o = JSONObject()
            .put("title", d.title)
            .put("artist", d.artist)
            .put("album", d.album)
            .put("genre", d.genre)
            .put("year", d.year)
            .put("composer", d.composer)
            .put("lyricist", d.lyricist)
            .put("language", d.language)
        detailsPrefs.edit().putString(id.toString(), o.toString()).apply()
    }

    fun loadLyrics(id: Long): String = lyricsPrefs.getString(id.toString(), "").orEmpty()

    fun saveLyrics(id: Long, text: String) {
        if (text.isBlank()) {
            lyricsPrefs.edit().remove(id.toString()).apply()
        } else {
            lyricsPrefs.edit().putString(id.toString(), text).apply()
        }
    }
}
