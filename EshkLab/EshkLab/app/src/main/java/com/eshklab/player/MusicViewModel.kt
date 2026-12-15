package com.eshklab.player

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.eshklab.player.data.DetailsStore
import com.eshklab.player.data.LibraryStore
import com.eshklab.player.data.SongRepository
import com.eshklab.player.model.Album
import com.eshklab.player.model.Playlist
import com.eshklab.player.model.Song
import com.eshklab.player.model.SongDetails
import com.eshklab.player.playback.PlaybackService
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MusicViewModel(app: Application) : AndroidViewModel(app) {

    var songs by mutableStateOf<List<Song>>(emptyList())
        private set
    var albums by mutableStateOf<List<Album>>(emptyList())
        private set
    var hasPermission by mutableStateOf(false)
        private set
    var current by mutableStateOf<Song?>(null)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set
    var shuffle by mutableStateOf(false)
        private set
    var repeatMode by mutableIntStateOf(Player.REPEAT_MODE_OFF)
        private set

    var favorites by mutableStateOf<Set<Long>>(emptySet())
        private set
    var playlists by mutableStateOf<List<Playlist>>(emptyList())
        private set
    var pillPromptDismissed by mutableStateOf(false)
        private set

    private val store = LibraryStore(app)
    private val prefs = app.getSharedPreferences("eshklab_prefs", Context.MODE_PRIVATE)

    var details by mutableStateOf<Map<Long, SongDetails>>(emptyMap())
        private set
    var lyricsVersion by mutableIntStateOf(0)
        private set

    private val detailsStore = DetailsStore(app)
    private var rawSongs: List<Song> = emptyList()
    private var rawById: Map<Long, Song> = emptyMap()
    private var songById: Map<Long, Song> = emptyMap()
    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var refreshJob: Job? = null

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromPlayer()
        }
    }

    private val mediaObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            refresh(delayMs = 1500)
        }
    }

    init {
        details = detailsStore.loadAllDetails()
        favorites = store.loadFavorites()
        playlists = store.loadPlaylists()
        pillPromptDismissed = prefs.getBoolean("pill_prompt_dismissed", false)

        val context = getApplication<Application>()
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                val c = future.get()
                controller = c
                c.addListener(playerListener)
                syncFromPlayer()
            } catch (e: Exception) {
                // Playback service unavailable; the library still works.
            }
        }, ContextCompat.getMainExecutor(context))

        context.contentResolver.registerContentObserver(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            true,
            mediaObserver,
        )
    }

    // ---- Library ----

    fun setPermission(granted: Boolean) {
        hasPermission = granted
        if (granted) refresh()
    }

    fun refresh(delayMs: Long = 0L) {
        if (!hasPermission) return
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            if (delayMs > 0) delay(delayMs)
            val list = withContext(Dispatchers.IO) { SongRepository.load(getApplication()) }
            rawSongs = list
            rawById = list.associateBy { it.id }
            rebuildSongs()
        }
    }

    /** Applies the user's own details on top of what the files say, then rebuilds the lists. */
    private fun rebuildSongs() {
        val list = rawSongs
            .map { applyDetails(it) }
            .sortedBy { it.title.lowercase() }
        songs = list
        albums = SongRepository.groupAlbums(list)
        songById = list.associateBy { it.id }
        syncFromPlayer()
    }

    private fun applyDetails(song: Song): Song {
        val d = details[song.id] ?: return song
        return song.copy(
            title = d.title.ifBlank { song.title },
            artist = d.artist.ifBlank { song.artist },
            album = d.album.ifBlank { song.album },
            genre = d.genre.ifBlank { song.genre },
            composer = d.composer.ifBlank { song.composer },
            year = d.year.toIntOrNull() ?: song.year,
        )
    }

    // ---- Song details and lyrics ----

    fun detailsOf(songId: Long): SongDetails = details[songId] ?: SongDetails()

    /** The song as the file describes it, before any of the user's edits. */
    fun fileSong(songId: Long): Song? = rawById[songId]

    fun lyricsOf(songId: Long): String = detailsStore.loadLyrics(songId)

    fun saveSongInfo(songId: Long, edited: SongDetails, lyrics: String) {
        val raw = rawById[songId]
        // Only keep what differs from the file, so later changes to the file still show through.
        val cleaned = SongDetails(
            title = if (raw != null && edited.title == raw.title) "" else edited.title,
            artist = if (raw != null && edited.artist == raw.artist) "" else edited.artist,
            album = if (raw != null && edited.album == raw.album) "" else edited.album,
            genre = if (raw != null && edited.genre == raw.genre) "" else edited.genre,
            year = if (raw != null && edited.year == (if (raw.year > 0) raw.year.toString() else "")) "" else edited.year,
            composer = if (raw != null && edited.composer == raw.composer) "" else edited.composer,
            lyricist = edited.lyricist,
            language = edited.language,
        )
        details = if (cleaned.isEmpty()) details - songId else details + (songId to cleaned)
        detailsStore.saveDetails(songId, cleaned)
        detailsStore.saveLyrics(songId, lyrics)
        lyricsVersion++
        rebuildSongs()
    }

    // ---- Favorites and playlists ----

    fun toggleFavorite(songId: Long) {
        favorites = if (songId in favorites) favorites - songId else favorites + songId
        store.saveFavorites(favorites)
    }

    fun createPlaylist(name: String, firstSongId: Long? = null) {
        val songIds = if (firstSongId != null) listOf(firstSongId) else emptyList()
        playlists = playlists + Playlist(System.currentTimeMillis(), name, songIds)
        store.savePlaylists(playlists)
    }

    fun deletePlaylist(id: Long) {
        playlists = playlists.filterNot { it.id == id }
        store.savePlaylists(playlists)
    }

    fun addToPlaylist(playlistId: Long, songId: Long) {
        playlists = playlists.map { p ->
            if (p.id == playlistId && songId !in p.songIds) p.copy(songIds = p.songIds + songId) else p
        }
        store.savePlaylists(playlists)
    }

    fun removeFromPlaylist(playlistId: Long, songId: Long) {
        playlists = playlists.map { p ->
            if (p.id == playlistId) p.copy(songIds = p.songIds - songId) else p
        }
        store.savePlaylists(playlists)
    }

    /** Songs of a playlist that still exist on the phone, in playlist order. */
    fun songsOf(playlist: Playlist): List<Song> = playlist.songIds.mapNotNull { songById[it] }

    fun dismissPillPrompt() {
        pillPromptDismissed = true
        prefs.edit().putBoolean("pill_prompt_dismissed", true).apply()
    }

    // ---- Playback controls ----

    fun playSongs(list: List<Song>, index: Int) {
        val c = controller ?: return
        c.setMediaItems(list.map { it.toMediaItem() }, index, 0L)
        c.prepare()
        c.play()
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.playWhenReady && c.playbackState != Player.STATE_ENDED) c.pause() else c.play()
    }

    fun next() {
        controller?.seekToNext()
    }

    fun previous() {
        controller?.seekToPrevious()
    }

    fun seekTo(ms: Long) {
        controller?.seekTo(ms)
        positionMs = ms
    }

    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
    }

    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun refreshPosition() {
        val c = controller ?: return
        positionMs = c.currentPosition.coerceAtLeast(0L)
    }

    private fun syncFromPlayer() {
        val c = controller ?: return
        isPlaying = c.playWhenReady &&
            (c.playbackState == Player.STATE_READY || c.playbackState == Player.STATE_BUFFERING)
        val id = c.currentMediaItem?.mediaId?.toLongOrNull()
        val song = id?.let { songById[it] }
        current = song
        val d = c.duration
        durationMs = if (d != C.TIME_UNSET && d > 0) d else song?.durationMs ?: 0L
        positionMs = c.currentPosition.coerceAtLeast(0L)
        shuffle = c.shuffleModeEnabled
        repeatMode = c.repeatMode
    }

    private fun Song.toMediaItem(): MediaItem =
        MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .setArtworkUri(uri)
                    .build()
            )
            .build()

    override fun onCleared() {
        getApplication<Application>().contentResolver.unregisterContentObserver(mediaObserver)
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onCleared()
    }
}
