package com.eshklab.player.ui

import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eshklab.player.MusicViewModel
import com.eshklab.player.model.Song
import com.eshklab.player.model.SongDetails

/**
 * Full-screen editor where the user fills in the song's title and every other detail,
 * and types, pastes or imports the lyrics. The music file itself is never changed.
 */
@Composable
fun SongEditorScreen(
    vm: MusicViewModel,
    song: Song,
    initialTab: Int,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val existing = remember(song.id) { vm.detailsOf(song.id) }

    var title by remember(song.id) { mutableStateOf(song.title) }
    var artist by remember(song.id) { mutableStateOf(song.artist) }
    var album by remember(song.id) { mutableStateOf(song.album) }
    var genre by remember(song.id) { mutableStateOf(song.genre) }
    var year by remember(song.id) { mutableStateOf(if (song.year > 0) song.year.toString() else "") }
    var composer by remember(song.id) { mutableStateOf(song.composer) }
    var lyricist by remember(song.id) { mutableStateOf(existing.lyricist) }
    var language by remember(song.id) { mutableStateOf(existing.language) }
    var lyrics by remember(song.id) { mutableStateOf(vm.lyricsOf(song.id)) }
    var tab by remember { mutableIntStateOf(initialTab) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
            }.getOrNull()
            if (text != null) lyrics = text
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF2070712))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            EditorChip("Cancel", false, onClose)
            Text(
                "Edit song",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            EditorChip("Save", true) {
                vm.saveSongInfo(
                    song.id,
                    SongDetails(
                        title = title.trim(),
                        artist = artist.trim(),
                        album = album.trim(),
                        genre = genre.trim(),
                        year = year.trim(),
                        composer = composer.trim(),
                        lyricist = lyricist.trim(),
                        language = language.trim(),
                    ),
                    lyrics,
                )
                onClose()
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EditorChip("Details", tab == 0) { tab = 0 }
            EditorChip("Lyrics", tab == 1) { tab = 1 }
        }
        Spacer(Modifier.height(14.dp))

        if (tab == 0) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Field("Song title", title) { title = it }
                Field("Artist / singer", artist) { artist = it }
                Field("Album", album) { album = it }
                Field("Genre", genre) { genre = it }
                Field("Year", year, KeyboardType.Number) { year = it.filter { c -> c.isDigit() }.take(4) }
                Field("Composer / music by", composer) { composer = it }
                Field("Lyricist / lyrics by", lyricist) { lyricist = it }
                Field("Language", language) { language = it }
                EditorChip("Reset to what the file says", false) {
                    val file = vm.fileSong(song.id)
                    if (file != null) {
                        title = file.title
                        artist = file.artist
                        album = file.album
                        genre = file.genre
                        year = if (file.year > 0) file.year.toString() else ""
                        composer = file.composer
                    }
                    lyricist = ""
                    language = ""
                }
                Spacer(Modifier.height(16.dp))
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorChip("Import file", false) { importLauncher.launch(arrayOf("*/*")) }
                EditorChip("Clear", false) { lyrics = "" }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Type or paste the lyrics. For lyrics that follow the song line by line, use timed " +
                    "lines like [00:12.50] first line. You can also import a .lrc or .txt file.",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(10.dp))
            GlassPanel(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                cornerRadius = 22.dp,
            ) {
                Box(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    if (lyrics.isEmpty()) {
                        Text(
                            "Lyrics",
                            color = Color.White.copy(alpha = 0.4f),
                            fontSize = 16.sp,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                    BasicTextField(
                        value = lyrics,
                        onValueChange = { lyrics = it },
                        textStyle = TextStyle(color = Color.White, fontSize = 16.sp, lineHeight = 24.sp),
                        cursorBrush = SolidColor(Color.White),
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun EditorChip(label: String, selected: Boolean, onClick: () -> Unit) {
    GlassPanel(
        modifier = Modifier.liquidClick(onClick),
        cornerRadius = 20.dp,
        highlight = selected,
    ) {
        Text(
            label,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.75f),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            fontSize = 14.sp,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
        )
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    onChange: (String) -> Unit,
) {
    Column {
        Text(label, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
        Spacer(Modifier.height(4.dp))
        GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                cursorBrush = SolidColor(Color.White),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            )
        }
    }
}
