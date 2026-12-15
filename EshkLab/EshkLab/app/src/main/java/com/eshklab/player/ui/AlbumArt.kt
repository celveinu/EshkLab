package com.eshklab.player.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.eshklab.player.data.ArtLoader
import com.eshklab.player.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun rememberArt(song: Song?, sizePx: Int): Bitmap? {
    val context = LocalContext.current.applicationContext
    val state = produceState<Bitmap?>(
        initialValue = song?.let { ArtLoader.cached(it.uri, sizePx) },
        song?.id,
        sizePx,
    ) {
        value = if (song == null) {
            null
        } else {
            withContext(Dispatchers.IO) { ArtLoader.load(context, song.uri, sizePx) }
        }
    }
    return state.value
}

@Composable
fun AlbumArt(
    song: Song?,
    modifier: Modifier = Modifier,
    sizePx: Int = 256,
    shape: Shape = RoundedCornerShape(16.dp),
) {
    val bitmap = rememberArt(song, sizePx)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(listOf(Color(0x44FFFFFF), Color(0x11FFFFFF)))
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White.copy(alpha = 0.8f))
        }
    }
}
