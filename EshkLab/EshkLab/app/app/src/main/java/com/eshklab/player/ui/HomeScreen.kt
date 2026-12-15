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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.eshklab.player.MusicViewModel
import com.eshklab.player.data.ArtLoader
import com.eshklab.player.model.Album
import com.eshklab.player.model.Song
import kotlinx.coroutines.delay

private val Accent = Color(0xFF7DF9FF)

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

    LaunchedEffect(Unit) {
        vm.setPermission(isGranted(context, audioPermission()))
        requestPermissions()
    }

    // Keeps the progress bars moving while music plays.
    LaunchedEffect(vm.isPlaying) {
        while (vm.isPlaying) {
            vm.refreshPosition()
            delay(500)
        }
    }

    var showPlayer by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(0) }
    var openAlbumId by remember { mutableStateOf<Long?>(null) }
    var query by remember { mutableStateOf("") }

    val art = rememberArt(vm.current, 96)
    val blobs = remember(art) {
        art?.let { ArtLoader.palette(it) }?.takeIf { it.size == 4 } ?: LiquidDefaults.blobs
    }

    BackHandler(enabled = showPlayer || openAlbumId != null) {
        if (showPlayer) showPlayer = false else openAlbumId = null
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

            if (vm.hasPermission && vm.songs.isNotEmpty() && openAlbumId == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TabChip("Songs", tab == 0) { tab = 0 }
                    TabChip("Albums", tab == 1) { tab = 1 }
                }
                Spacer(Modifier.height(12.dp))
                if (tab == 0) {
                    SearchBar(query) { query = it }
                    Spacer(Modifier.height(12.dp))
                }
            }

            val album = vm.albums.firstOrNull { it.id == openAlbumId }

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
                        AlbumHeader(album) { openAlbumId = null }
                        Spacer(Modifier.height(12.dp))
                        SongList(album.songs, vm)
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
                        SongList(filtered, vm)
                    }

                    else -> AlbumGrid(vm.albums) { openAlbumId = it.id }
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
            NowPlayingScreen(vm = vm, onClose = { showPlayer = false })
        }
    }
}

@Composable
private fun TabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    GlassPanel(
        modifier = Modifier.liquidClick(onClick),
        cornerRadius = 20.dp,
        highlight = selected,
    ) {
        Text(
            label,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.7f),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp),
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
                    androidx.compose.foundation.layout.Box {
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
private fun SongList(songs: List<Song>, vm: MusicViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 4.dp),
    ) {
        itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
            SongRow(
                song = song,
                isCurrent = vm.current?.id == song.id,
                isPlaying = vm.isPlaying,
            ) { vm.playSongs(songs, index) }
        }
    }
}

@Composable
private fun SongRow(song: Song, isCurrent: Boolean, isPlaying: Boolean, onClick: () -> Unit) {
    GlassPanel(
        modifier = Modifier.fillMaxWidth().liquidClick(onClick),
        cornerRadius = 22.dp,
        highlight = isCurrent,
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AlbumArt(song, Modifier.size(52.dp), sizePx = 128, shape = RoundedCornerShape(14.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    song.title,
                    color = if (isCurrent) Accent else Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    song.artist,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                if (isCurrent && isPlaying) "Playing" else formatTime(song.durationMs),
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 12.sp,
            )
            Spacer(Modifier.width(4.dp))
        }
    }
}

@Composable
private fun AlbumGrid(albums: List<Album>, onOpen: (Album) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 4.dp),
    ) {
        items(albums, key = { it.id }) { album ->
            GlassPanel(
                modifier = Modifier.fillMaxWidth().liquidClick { onOpen(album) },
                cornerRadius = 24.dp,
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    AlbumArt(
                        album.songs.first(),
                        Modifier.fillMaxWidth().aspectRatio(1f),
                        sizePx = 384,
                        shape = RoundedCornerShape(16.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        album.name,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${album.artist} · ${album.songs.size} songs",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumHeader(album: Album, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconTap(Icons.Filled.ArrowBack, onClick = onBack)
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                album.name,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(album.artist, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
        }
    }
}

@Composable
private fun InfoCard(title: String, message: String) {
    GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 28.dp) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(message, color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp)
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
