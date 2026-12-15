package com.eshklab.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.eshklab.player.MusicViewModel
import com.eshklab.player.model.Playlist
import com.eshklab.player.model.Song

private val DialogAccent = Color(0xFF7DF9FF)

@Composable
fun DialogPanel(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xF2171730))
            .border(1.dp, Color.White.copy(alpha = 0.25f), shape)
            .padding(20.dp),
        content = content,
    )
}

@Composable
fun DialogButton(label: String, primary: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (primary) DialogAccent.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.12f))
            .liquidClick(onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (primary) Color(0xFF071018) else Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun NameField(value: String, onChange: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        if (value.isEmpty()) {
            Text("Playlist name", color = Color.White.copy(alpha = 0.45f), fontSize = 15.sp)
        }
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
            cursorBrush = SolidColor(Color.White),
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
        )
    }
}

@Composable
fun NewPlaylistDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        DialogPanel {
            Text("New playlist", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            NameField(name) { name = it }
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                DialogButton("Cancel", false, onDismiss)
                Spacer(Modifier.width(10.dp))
                DialogButton("Create", true) {
                    if (name.isNotBlank()) onCreate(name.trim())
                }
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        DialogPanel {
            Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(message, color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp)
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                DialogButton("Cancel", false, onDismiss)
                Spacer(Modifier.width(10.dp))
                DialogButton(confirmLabel, true, onConfirm)
            }
        }
    }
}

@Composable
private fun ChoiceRow(title: String, subtitle: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .liquidClick(onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Text(
            title,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotEmpty()) {
            Text(subtitle, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        }
    }
}

/** Pick a playlist for a song, create a new one, or (inside a playlist) remove the song from it. */
@Composable
fun AddToPlaylistDialog(
    vm: MusicViewModel,
    song: Song,
    fromPlaylistId: Long?,
    onEdit: ((Song) -> Unit)?,
    onDismiss: () -> Unit,
) {
    var creating by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        DialogPanel {
            Text("Song options", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                song.title,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(14.dp))

            if (creating) {
                NameField(name) { name = it }
                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    DialogButton("Back", false) { creating = false }
                    Spacer(Modifier.width(10.dp))
                    DialogButton("Create and add", true) {
                        if (name.isNotBlank()) {
                            vm.createPlaylist(name.trim(), song.id)
                            onDismiss()
                        }
                    }
                }
            } else {
                if (vm.playlists.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(vm.playlists, key = { it.id }) { playlist: Playlist ->
                            val already = song.id in playlist.songIds
                            ChoiceRow(
                                title = playlist.name,
                                subtitle = if (already) "Already added" else "${playlist.songIds.size} songs",
                            ) {
                                vm.addToPlaylist(playlist.id, song.id)
                                onDismiss()
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                ChoiceRow("New playlist…", "") { creating = true }
                if (onEdit != null) {
                    Spacer(Modifier.height(8.dp))
                    ChoiceRow("Edit details and lyrics", "") {
                        onEdit(song)
                        onDismiss()
                    }
                }
                if (fromPlaylistId != null) {
                    Spacer(Modifier.height(8.dp))
                    ChoiceRow("Remove from this playlist", "") {
                        vm.removeFromPlaylist(fromPlaylistId, song.id)
                        onDismiss()
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    DialogButton("Close", false, onDismiss)
                }
            }
        }
    }
}
