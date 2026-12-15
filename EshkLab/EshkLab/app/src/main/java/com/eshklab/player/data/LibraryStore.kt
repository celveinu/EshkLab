package com.eshklab.player.data

import android.content.Context
import com.eshklab.player.model.Playlist
import org.json.JSONArray
import org.json.JSONObject

/** Saves favorites and playlists on the phone (as song ids), so they survive app restarts. */
class LibraryStore(context: Context) {

    private val prefs = context.getSharedPreferences("eshklab_library", Context.MODE_PRIVATE)

    fun loadFavorites(): Set<Long> {
        val result = LinkedHashSet<Long>()
        try {
            val arr = JSONArray(prefs.getString("favorites", "[]"))
            for (i in 0 until arr.length()) result.add(arr.getLong(i))
        } catch (e: Exception) {
            // Corrupt data: start empty.
        }
        return result
    }

    fun saveFavorites(favorites: Set<Long>) {
        val arr = JSONArray()
        favorites.forEach { arr.put(it) }
        prefs.edit().putString("favorites", arr.toString()).apply()
    }

    fun loadPlaylists(): List<Playlist> {
        val result = ArrayList<Playlist>()
        try {
            val arr = JSONArray(prefs.getString("playlists", "[]"))
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val ids = obj.getJSONArray("songs")
                val songIds = ArrayList<Long>()
                for (j in 0 until ids.length()) songIds.add(ids.getLong(j))
                result.add(Playlist(obj.getLong("id"), obj.getString("name"), songIds))
            }
        } catch (e: Exception) {
            // Corrupt data: start empty.
        }
        return result
    }

    fun savePlaylists(playlists: List<Playlist>) {
        val arr = JSONArray()
        playlists.forEach { p ->
            val ids = JSONArray()
            p.songIds.forEach { ids.put(it) }
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("songs", ids)
            )
        }
        prefs.edit().putString("playlists", arr.toString()).apply()
    }
}
