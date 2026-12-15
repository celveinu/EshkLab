package com.eshklab.player.model

/**
 * Details the user filled in for a song. A blank field means "use what the file says".
 * The music files themselves are never modified.
 */
data class SongDetails(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val genre: String = "",
    val year: String = "",
    val composer: String = "",
    val lyricist: String = "",
    val language: String = "",
) {
    fun isEmpty(): Boolean =
        title.isBlank() && artist.isBlank() && album.isBlank() && genre.isBlank() &&
            year.isBlank() && composer.isBlank() && lyricist.isBlank() && language.isBlank()
}
