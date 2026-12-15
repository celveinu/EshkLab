package com.eshklab.player.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.eshklab.player.MusicViewModel
import com.eshklab.player.data.LyricsParser
import com.eshklab.player.model.Song
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

private val Accent = Color(0xFF7DF9FF)

const val EDITOR_DETAILS = 0
const val EDITOR_LYRICS = 1

fun formatTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}

@Composable
fun NowPlayingScreen(
    vm: MusicViewModel,
    onClose: () -> Unit,
    onEditSong: (Song, Int) -> Unit,
) {
    val song = vm.current
    var section by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99070712))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTap(Icons.Filled.KeyboardArrowDown, onClick = onClose, iconSize = 32.dp)
            Spacer(Modifier.weight(1f))
            SectionChip("Player", section == 0) { section = 0 }
            Spacer(Modifier.size(8.dp))
            SectionChip("Lyrics", section == 1) { section = 1 }
            Spacer(Modifier.size(8.dp))
            SectionChip("Details", section == 2) { section = 2 }
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.size(44.dp))
        }

        if (song == null) {
            Box(modifier = Modifier.weight(1f))
        } else {
            when (section) {
                0 -> PlayerSection(vm, song, Modifier.weight(1f))

                1 -> {
                    LyricsSection(
                        vm = vm,
                        song = song,
                        onEdit = { onEditSong(song, EDITOR_LYRICS) },
                        modifier = Modifier.weight(1f),
                    )
                    CompactControls(vm)
                }

                else -> {
                    DetailsSection(
                        vm = vm,
                        song = song,
                        onEdit = { onEditSong(song, EDITOR_DETAILS) },
                        modifier = Modifier.weight(1f),
                    )
                    CompactControls(vm)
                }
            }
        }
    }
}

@Composable
private fun SectionChip(label: String, selected: Boolean, onClick: () -> Unit) {
    GlassPanel(
        modifier = Modifier.liquidClick(onClick),
        cornerRadius = 18.dp,
        highlight = selected,
    ) {
        Text(
            label,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.7f),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

// ---------- Seek bar and transport buttons (shared) ----------

@Composable
private fun SeekBar(vm: MusicViewModel) {
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val fraction =
        if (vm.durationMs > 0) (vm.positionMs.toFloat() / vm.durationMs).coerceIn(0f, 1f) else 0f

    Slider(
        value = if (dragging) dragFraction else fraction,
        onValueChange = {
            dragging = true
            dragFraction = it
        },
        onValueChangeFinished = {
            vm.seekTo((dragFraction * vm.durationMs).toLong())
            dragging = false
        },
        colors = SliderDefaults.colors(
            thumbColor = Color.White,
            activeTrackColor = Color.White,
            inactiveTrackColor = Color.White.copy(alpha = 0.25f),
        ),
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        val shown = if (dragging) (dragFraction * vm.durationMs).toLong() else vm.positionMs
        Text(formatTime(shown), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
        Text(formatTime(vm.durationMs), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
    }
}

@Composable
private fun CompactControls(vm: MusicViewModel) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp)) {
        SeekBar(vm)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTap(Icons.Filled.SkipPrevious, onClick = { vm.previous() }, boxSize = 52.dp, iconSize = 34.dp)
            Spacer(Modifier.size(12.dp))
            GlassPanel(
                modifier = Modifier.size(60.dp).liquidClick { vm.togglePlay() },
                cornerRadius = 30.dp,
                highlight = true,
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        if (vm.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
            Spacer(Modifier.size(12.dp))
            IconTap(Icons.Filled.SkipNext, onClick = { vm.next() }, boxSize = 52.dp, iconSize = 34.dp)
        }
    }
}

// ---------- Player section ----------

@Composable
private fun PlayerSection(vm: MusicViewModel, song: Song, modifier: Modifier) {
    var showAddDialog by remember { mutableStateOf(false) }
    if (showAddDialog) {
        AddToPlaylistDialog(vm, song, fromPlaylistId = null, onEdit = null) { showAddDialog = false }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(0.6f))

        GlassPanel(
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            cornerRadius = 40.dp,
            highlight = true,
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                AlbumArt(
                    song,
                    Modifier.fillMaxSize(),
                    sizePx = 800,
                    shape = RoundedCornerShape(30.dp),
                )
            }
        }

        Spacer(Modifier.weight(0.5f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    song.title,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    song.artist,
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val isFavorite = song.id in vm.favorites
            IconTap(
                if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                onClick = { vm.toggleFavorite(song.id) },
                tint = if (isFavorite) Color(0xFFFF4081) else Color.White.copy(alpha = 0.8f),
            )
            IconTap(
                Icons.Filled.PlaylistAdd,
                onClick = { showAddDialog = true },
                tint = Color.White.copy(alpha = 0.8f),
            )
        }

        Spacer(Modifier.height(12.dp))
        SeekBar(vm)
        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTap(
                Icons.Filled.Shuffle,
                onClick = { vm.toggleShuffle() },
                tint = if (vm.shuffle) Accent else Color.White.copy(alpha = 0.7f),
            )
            IconTap(Icons.Filled.SkipPrevious, onClick = { vm.previous() }, boxSize = 56.dp, iconSize = 38.dp)
            GlassPanel(
                modifier = Modifier.size(84.dp).liquidClick { vm.togglePlay() },
                cornerRadius = 42.dp,
                highlight = true,
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        if (vm.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(44.dp),
                    )
                }
            }
            IconTap(Icons.Filled.SkipNext, onClick = { vm.next() }, boxSize = 56.dp, iconSize = 38.dp)
            IconTap(
                if (vm.repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                onClick = { vm.cycleRepeat() },
                tint = if (vm.repeatMode == Player.REPEAT_MODE_OFF) Color.White.copy(alpha = 0.7f) else Accent,
            )
        }

        Spacer(Modifier.weight(0.5f))
    }
}

// ---------- Lyrics section ----------

@Composable
private fun LyricsSection(
    vm: MusicViewModel,
    song: Song,
    onEdit: () -> Unit,
    modifier: Modifier,
) {
    val raw = remember(song.id, vm.lyricsVersion) { vm.lyricsOf(song.id) }
    val parsed = remember(raw) { LyricsParser.parse(raw) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    song.title,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    song.artist,
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            SectionChip(if (raw.isBlank()) "Add lyrics" else "Edit", true, onEdit)
        }

        if (raw.isBlank()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                InfoCard(
                    "No lyrics yet",
                    "Tap \"Add lyrics\" to type, paste or import them. Timed (.lrc) lyrics will " +
                        "follow the song line by line.",
                )
            }
        } else {
            val listState = rememberLazyListState()
            val activeIndex = if (parsed.synced) {
                parsed.lines.indexOfLast { (it.timeMs ?: Long.MAX_VALUE) <= vm.positionMs }
            } else {
                -1
            }

            LaunchedEffect(activeIndex, parsed) {
                if (parsed.synced && activeIndex >= 0) {
                    listState.animateScrollToItem(max(0, activeIndex - 2))
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp),
            ) {
                itemsIndexed(parsed.lines) { index, line ->
                    LyricRow(
                        text = line.text,
                        synced = parsed.synced,
                        active = index == activeIndex,
                        onClick = if (parsed.synced && line.timeMs != null) {
                            { vm.seekTo(line.timeMs) }
                        } else {
                            null
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LyricRow(text: String, synced: Boolean, active: Boolean, onClick: (() -> Unit)?) {
    val color by animateColorAsState(
        targetValue = when {
            !synced -> Color.White.copy(alpha = 0.92f)
            active -> Color.White
            else -> Color.White.copy(alpha = 0.4f)
        },
        label = "lyricColor",
    )
    val shown = if (text.isBlank() && synced) "♪" else text
    Text(
        shown,
        color = color,
        fontSize = if (synced) 22.sp else 18.sp,
        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
        lineHeight = if (synced) 30.sp else 26.sp,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    )
}

// ---------- Details section ----------

@Composable
private fun DetailsSection(
    vm: MusicViewModel,
    song: Song,
    onEdit: () -> Unit,
    modifier: Modifier,
) {
    val details = vm.detailsOf(song.id)

    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Song details",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            SectionChip("Edit", true, onEdit)
        }

        DetailCard("About the song") {
            DetailRow("Title", song.title)
            DetailRow("Artist", song.artist)
            DetailRow("Album", song.album)
            DetailRow("Genre", song.genre)
            DetailRow("Year", if (song.year > 0) song.year.toString() else "")
            DetailRow("Track number", if (song.track > 0) song.track.toString() else "")
            DetailRow("Composer", song.composer)
            DetailRow("Lyricist", details.lyricist)
            DetailRow("Language", details.language)
        }

        Spacer(Modifier.height(12.dp))

        DetailCard("File") {
            DetailRow("Length", formatTime(song.durationMs))
            DetailRow("Format", formatName(song.mimeType, song.fileName))
            DetailRow("Quality", if (song.bitrateKbps > 0) "${song.bitrateKbps} kbps" else "")
            DetailRow(
                "Size",
                if (song.sizeBytes > 0) String.format(Locale.US, "%.1f MB", song.sizeBytes / 1_048_576.0) else "",
            )
            DetailRow("File name", song.fileName)
            DetailRow("Folder", song.folder)
            DetailRow(
                "Added",
                if (song.dateAddedSec > 0) {
                    DateFormat.getDateInstance().format(Date(song.dateAddedSec * 1000))
                } else {
                    ""
                },
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

private fun formatName(mime: String, fileName: String): String {
    val byMime = when (mime.lowercase()) {
        "audio/mpeg", "audio/mp3" -> "MP3"
        "audio/mp4", "audio/aac", "audio/x-m4a", "audio/m4a" -> "AAC / M4A"
        "audio/flac", "audio/x-flac" -> "FLAC"
        "audio/ogg", "application/ogg" -> "OGG"
        "audio/wav", "audio/x-wav" -> "WAV"
        "audio/opus" -> "OPUS"
        "" -> ""
        else -> mime.substringAfter('/').uppercase()
    }
    if (byMime.isNotEmpty()) return byMime
    return fileName.substringAfterLast('.', "").uppercase()
}

@Composable
private fun DetailCard(title: String, content: @Composable () -> Unit) {
    GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                title,
                color = Accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            label,
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 13.sp,
            modifier = Modifier.weight(0.38f),
        )
        Text(
            if (value.isBlank()) "—" else value,
            color = if (value.isBlank()) Color.White.copy(alpha = 0.35f) else Color.White,
            fontSize = 14.sp,
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(0.62f),
        )
    }
}
