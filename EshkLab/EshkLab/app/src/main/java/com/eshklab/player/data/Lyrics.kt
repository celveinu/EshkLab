package com.eshklab.player.data

data class LyricLine(val timeMs: Long?, val text: String)

data class ParsedLyrics(val lines: List<LyricLine>, val synced: Boolean)

/**
 * Understands plain lyrics and timed (LRC) lyrics such as "[01:23.45] some line".
 * Timed lyrics let the screen follow the song line by line.
 */
object LyricsParser {

    private val timeTag = Regex("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\]")
    private val metaTag = Regex("^\\[[a-zA-Z]{2,}:.*\\]$")

    fun parse(raw: String): ParsedLyrics {
        val normalized = raw.replace("\r\n", "\n").replace('\r', '\n')
        val lines = ArrayList<LyricLine>()
        var timedCount = 0

        for (line in normalized.split('\n')) {
            val trimmed = line.trim()
            if (metaTag.matches(trimmed)) continue

            val tags = timeTag.findAll(trimmed).toList()
            if (tags.isEmpty()) {
                lines.add(LyricLine(null, trimmed))
                continue
            }
            val content = trimmed.replace(timeTag, "").trim()
            for (tag in tags) {
                val minutes = tag.groupValues[1].toLong()
                val seconds = tag.groupValues[2].toLong()
                val fraction = tag.groupValues[3]
                val millis = when (fraction.length) {
                    0 -> 0L
                    1 -> fraction.toLong() * 100
                    2 -> fraction.toLong() * 10
                    else -> fraction.take(3).toLong()
                }
                lines.add(LyricLine(minutes * 60_000 + seconds * 1_000 + millis, content))
                timedCount++
            }
        }

        return if (timedCount >= 2) {
            ParsedLyrics(lines.filter { it.timeMs != null }.sortedBy { it.timeMs }, true)
        } else {
            ParsedLyrics(lines, false)
        }
    }
}
