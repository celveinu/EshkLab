package com.eshklab.player.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class DemoSong(val title: String, val artist: String)

private val demoSongs = listOf(
    DemoSong("Midnight Drift", "EshkLab Demo"),
    DemoSong("Liquid Sky", "EshkLab Demo"),
    DemoSong("Glass Waves", "EshkLab Demo"),
    DemoSong("Neon Tide", "EshkLab Demo"),
    DemoSong("Afterglow", "EshkLab Demo"),
)

/** Phase 1 demo: shows the liquid design system with placeholder songs (no real audio yet). */
@Composable
fun HomeScreen() {
    var current by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }

    LiquidBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.size(16.dp))
            Text("EshkLab", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Text("Your music, liquified", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
            Spacer(Modifier.size(20.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(demoSongs) { index, song ->
                    GlassPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                current = index
                                playing = true
                            },
                        cornerRadius = 22.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ArtPlaceholder(size = 48)
                            Spacer(Modifier.size(12.dp))
                            Column {
                                Text(song.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text(song.artist, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.size(12.dp))
            GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 32.dp) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ArtPlaceholder(size = 56)
                    Spacer(Modifier.size(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(demoSongs[current].title, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(demoSongs[current].artist, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                    }
                    ControlButton(Icons.Filled.SkipPrevious) {
                        current = (current - 1 + demoSongs.size) % demoSongs.size
                    }
                    ControlButton(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow) {
                        playing = !playing
                    }
                    ControlButton(Icons.Filled.SkipNext) {
                        current = (current + 1) % demoSongs.size
                    }
                }
            }
            Spacer(Modifier.size(24.dp))
        }
    }
}

@Composable
private fun ArtPlaceholder(size: Int) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White)
    }
}

@Composable
private fun ControlButton(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
    }
}
