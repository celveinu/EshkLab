package com.eshklab.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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

private val Accent = Color(0xFF7DF9FF)

fun formatTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}

@Composable
fun NowPlayingScreen(vm: MusicViewModel, onClose: () -> Unit) {
    val song = vm.current
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var showAddDialog by remember { mutableStateOf(false) }

    if (showAddDialog && song != null) {
        AddToPlaylistDialog(vm, song, fromPlaylistId = null) { showAddDialog = false }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99070712))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTap(Icons.Filled.KeyboardArrowDown, onClick = onClose, iconSize = 32.dp)
            Text(
                "Now playing",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 14.sp,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.size(44.dp))
        }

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
                    song?.title ?: "Nothing playing",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    song?.artist.orEmpty(),
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (song != null) {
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
        }

        Spacer(Modifier.height(12.dp))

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
