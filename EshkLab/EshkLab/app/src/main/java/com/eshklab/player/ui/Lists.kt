package com.eshklab.player.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eshklab.player.MusicViewModel
import com.eshklab.player.model.Album
import com.eshklab.player.model.Playlist
import com.eshklab.player.model.Song

private val ListAccent = Color(0xFF7DF9FF)
private val HeartColor = Color(0xFFFF4081)

@Composable
fun TabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    GlassPanel(
        modifier = Modifier.liquidClick(onClick),
        cornerRadius = 20.dp,
        highlight = selected,
    ) {
        Text(
            label,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.7f),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
        )
    }
}

@Composable
fun InfoCard(title: String, message: String) {
    GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 28.dp) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(message, color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp)
        }
    }
}

/** A list of songs. Tapping plays the list from that song; heart and menu act on one song. */
@Composable
fun SongList(
    songs: List<Song>,
    vm: MusicViewModel,
    playlistId: Long? = null,
    onEditSong: (Song) -> Unit = {},
) {
    var menuSong by remember { mutableStateOf<Song?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 4.dp),
    ) {
        itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
            SongRow(
                song = song,
                isCurrent = vm.current?.id == song.id,
                isFavorite = song.id in vm.favorites,
                onClick = { vm.playSongs(songs, index) },
                onHeart = { vm.toggleFavorite(song.id) },
                onMore = { menuSong = song },
            )
        }
    }

    menuSong?.let { song ->
        AddToPlaylistDialog(vm, song, playlistId, onEdit = onEditSong) { menuSong = null }
    }
}

@Composable
private fun SongRow(
    song: Song,
    isCurrent: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onHeart: () -> Unit,
    onMore: () -> Unit,
) {
    GlassPanel(
        modifier = Modifier.fillMaxWidth().liquidClick(onClick),
        cornerRadius = 22.dp,
        highlight = isCurrent,
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AlbumArt(song, Modifier.size(52.dp), sizePx = 128, shape = RoundedCornerShape(14.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    song.title,
                    color = if (isCurrent) ListAccent else Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${song.artist} · ${formatTime(song.durationMs)}",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconTap(
                if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                onClick = onHeart,
                boxSize = 40.dp,
                iconSize = 22.dp,
                tint = if (isFavorite) HeartColor else Color.White.copy(alpha = 0.7f),
            )
            IconTap(
                Icons.Filled.MoreVert,
                onClick = onMore,
                boxSize = 40.dp,
                iconSize = 22.dp,
                tint = Color.White.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
fun AlbumGrid(albums: List<Album>, onOpen: (Album) -> Unit) {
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
fun PlaylistList(
    vm: MusicViewModel,
    onOpen: (Playlist) -> Unit,
    onNew: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 4.dp),
    ) {
        item {
            GlassPanel(
                modifier = Modifier.fillMaxWidth().liquidClick(onNew),
                cornerRadius = 22.dp,
                highlight = true,
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(12.dp))
                    Text("New playlist", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        items(vm.playlists, key = { it.id }) { playlist ->
            val first = vm.songsOf(playlist).firstOrNull()
            GlassPanel(
                modifier = Modifier.fillMaxWidth().liquidClick { onOpen(playlist) },
                cornerRadius = 22.dp,
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AlbumArt(first, Modifier.size(52.dp), sizePx = 128, shape = RoundedCornerShape(14.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            playlist.name,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${playlist.songIds.size} songs",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }
    }
}
