package com.eshklab.player.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.eshklab.player.MusicViewModel
import com.eshklab.player.data.ArtLoader
import com.eshklab.player.model.Album
import com.eshklab.player.model.Playlist
import com.eshklab.player.model.Song
import kotlinx.coroutines.delay

private fun audioPermission(): String =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE

private fun isGranted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

private fun missingPermissions(context: Context): Array<String> {
    val list = mutableListOf<String>()
    if (!isGranted(context, audioPermission())) list.add(audioPermission())
    if (Build.VERSION.SDK_INT >= 33 && !isGranted(context, Manifest.permission.POST_NOTIFICATIONS)) {
        list.add(Manifest.permission.POST_NOTIFICATIONS)
    }
    return list.toTypedArray()
}

private fun openAppSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}

private fun overlaySettingsIntent(context: Context): Intent =
    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))

@Composable
fun HomeScreen(vm: MusicViewModel = viewModel()) {
    val context = LocalContext.current

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        vm.setPermission(isGranted(context, audioPermission()))
    }
    val requestPermissions: () -> Unit = {
        val missing = missingPermissions(context)
        if (missing.isNotEmpty()) launcher.launch(missing)
    }

    var overlayGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    val overlayLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        overlayGranted = Settings.canDrawOverlays(context)
    }

    LaunchedEffect(Unit) {
        vm.setPermission(isGranted(context, audioPermission()))
        requestPermissions()
    }

    // Keeps the progress bars moving while music plays.
    LaunchedEffect(vm.isPlaying) {
        while (vm.isPlaying) {
            vm.refreshPosition()
            delay(300)
        }
    }

    var showPlayer by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(0) }
    var openAlbumId by remember { mutableStateOf<Long?>(null) }
    var openPlaylistId by remember { mutableStateOf<Long?>(null) }
    var query by remember { mutableStateOf("") }
    var showNewPlaylist by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf<Playlist?>(null) }
    var editor by remember { mutableStateOf<Pair<Song, Int>?>(null) }

    val art = rememberArt(vm.current, 96)
    val blobs = remember(art) {
        art?.let { ArtLoader.palette(it) }?.takeIf { it.size == 4 } ?: LiquidDefaults.blobs
    }

    val detailOpen = openAlbumId != null || openPlaylistId != null

    BackHandler(enabled = editor != null || showPlayer || detailOpen) {
        when {
            editor != null -> editor = null
            showPlayer -> showPlayer = false
            else -> {
                openAlbumId = null
                openPlaylistId = null
            }
        }
    }

    LiquidBackground(blobColors = blobs) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(16.dp))
            Text("EshkLab", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Text(
                if (vm.hasPermission) "${vm.songs.size} songs" else "Your music, liquified",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp,
            )
            Spacer(Modifier.height(14.dp))

            if (!overlayGranted && !vm.pillPromptDismissed && !detailOpen) {
                PillPromptCard(
                    onEnable = { overlayLauncher.launch(overlaySettingsIntent(context)) },
                    onLater = { vm.dismissPillPrompt() },
                )
                Spacer(Modifier.height(12.dp))
            }

            if (vm.hasPermission && vm.songs.isNotEmpty() && !detailOpen) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TabChip("Songs", tab == 0) { tab = 0 }
                    TabChip("Albums", tab == 1) { tab = 1 }
                    TabChip("Favorites", tab == 2) { tab = 2 }
                    TabChip("Playlists", tab == 3) { tab = 3 }
                }
                Spacer(Modifier.height(12.dp))
                if (tab == 0) {
                    SearchBar(query) { query = it }
                    Spacer(Modifier.height(12.dp))
                }
            }

            val album = vm.albums.firstOrNull { it.id == openAlbumId }
            val playlist = vm.playlists.firstOrNull { it.id == openPlaylistId }

            Column(modifier = Modifier.weight(1f)) {
                when {
                    !vm.hasPermission -> PermissionCard(
                        onAllow = requestPermissions,
                        onSettings = { openAppSettings(context) },
                    )

                    vm.songs.isEmpty() -> InfoCard(
                        "No music found yet",
                        "Download or copy songs to your phone and they will appear here automatically.",
                    )

                    album != null -> {
                        DetailHeader(
                            title = album.name,
                            subtitle = album.artist,
                            onBack = { openAlbumId = null },
                        )
                        Spacer(Modifier.height(12.dp))
                        SongList(album.songs, vm, onEditSong = { editor = it to EDITOR_DETAILS })
                    }

                    playlist != null -> {
                        val songs = remember(playlist, vm.songs) { vm.songsOf(playlist) }
                        DetailHeader(
                            title = playlist.name,
                            subtitle = "${songs.size} songs",
                            onBack = { openPlaylistId = null },
                        ) {
                            if (songs.isNotEmpty()) {
                                IconTap(Icons.Filled.PlayArrow, onClick = { vm.playSongs(songs, 0) })
                            }
                            IconTap(Icons.Filled.Delete, onClick = { confirmDelete = playlist })
                        }
                        Spacer(Modifier.height(12.dp))
                        if (songs.isEmpty()) {
                            InfoCard(
                                "This playlist is empty",
                                "Open the ⋮ menu on any song and choose this playlist to add it.",
                            )
                        } else {
                            SongList(
                                songs,
                                vm,
                                playlistId = playlist.id,
                                onEditSong = { editor = it to EDITOR_DETAILS },
                            )
                        }
                    }

                    tab == 0 -> {
                        val filtered = remember(vm.songs, query) {
                            if (query.isBlank()) vm.songs
                            else vm.songs.filter {
                                it.title.contains(query, true) ||
                                    it.artist.contains(query, true) ||
                                    it.album.contains(query, true)
                            }
                        }
                        SongList(filtered, vm, onEditSong = { editor = it to EDITOR_DETAILS })
                    }

                    tab == 1 -> AlbumGrid(vm.albums) { openAlbumId = it.id }

                    tab == 2 -> {
                        val favs = remember(vm.songs, vm.favorites) {
                            vm.songs.filter { it.id in vm.favorites }
                        }
                        if (favs.isEmpty()) {
                            InfoCard(
                                "No favorites yet",
                                "Tap the heart on any song and it will show up here.",
                            )
                        } else {
                            SongList(favs, vm, onEditSong = { editor = it to EDITOR_DETAILS })
                        }
                    }

                    else -> PlaylistList(
                        vm = vm,
                        onOpen = { openPlaylistId = it.id },
                        onNew = { showNewPlaylist = true },
                    )
                }
            }

            val current = vm.current
            if (current != null) {
                Spacer(Modifier.height(10.dp))
                MiniPlayer(current, vm, onOpen = { showPlayer = true })
            }
            Spacer(Modifier.height(12.dp))
        }

        AnimatedVisibility(
            visible = showPlayer && vm.current != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            NowPlayingScreen(
                vm = vm,
                onClose = { showPlayer = false },
                onEditSong = { song, tabIndex -> editor = song to tabIndex },
            )
        }

        editor?.let { (song, tabIndex) ->
            SongEditorScreen(
                vm = vm,
                song = song,
                initialTab = tabIndex,
                onClose = { editor = null },
            )
        }
    }

    if (showNewPlaylist) {
        NewPlaylistDialog(
            onDismiss = { showNewPlaylist = false },
            onCreate = {
                vm.createPlaylist(it)
                showNewPlaylist = false
            },
        )
    }

    confirmDelete?.let { target ->
        ConfirmDialog(
            title = "Delete playlist?",
            message = "\"${target.name}\" will be removed. Your songs stay on the phone.",
            confirmLabel = "Delete",
            onDismiss = { confirmDelete = null },
            onConfirm = {
                vm.deletePlaylist(target.id)
                confirmDelete = null
                openPlaylistId = null
            },
        )
    }
}

@Composable
private fun SearchBar(query: String, onChange: (String) -> Unit) {
    GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
        BasicTextField(
            value = query,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
            cursorBrush = SolidColor(Color.White),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            decorationBox = { inner ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Search,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Box {
                        if (query.isEmpty()) {
                            Text("Search songs", color = Color.White.copy(alpha = 0.5f), fontSize = 15.sp)
                        }
                        inner()
                    }
                }
            },
        )
    }
}

@Composable
private fun DetailHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit = {},
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconTap(Icons.Filled.ArrowBack, onClick = onBack)
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(subtitle, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
        }
        actions()
    }
}

@Composable
private fun PillPromptCard(onEnable: () -> Unit, onLater: () -> Unit) {
    GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp, highlight = true) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Floating player",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Show a liquid pill with your song and controls at the top of the screen when you " +
                    "leave the app. Needs the \"Display over other apps\" permission.",
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TabChip("Enable", true, onEnable)
                TabChip("Not now", false, onLater)
            }
        }
    }
}

@Composable
private fun PermissionCard(onAllow: () -> Unit, onSettings: () -> Unit) {
    GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 28.dp, highlight = true) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                "Let EshkLab find your music",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Allow access to audio files so your downloaded songs show up here. " +
                    "Allow notifications so the player controls stay visible when you leave the app.",
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 14.sp,
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TabChip("Allow access", true, onAllow)
                TabChip("Open settings", false, onSettings)
            }
        }
    }
}
