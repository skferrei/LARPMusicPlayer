package com.example.larpmusicplayer.model

import java.text.Normalizer

enum class SearchTab(val title: String) { ALL("All"), SONGS("Songs"), ARTISTS("Artists"), ALBUMS("Albums") }

private val accents = Regex("[\\u0300-\\u036F]+")

// Ignores case, accents and outer spaces
fun String.searchNormalized(): String =
    Normalizer.normalize(trim(), Normalizer.Form.NFD).replace(accents, "").lowercase()

// A song with its texts normalized once
class SearchEntry(val song: Song) {
    val title = song.title.searchNormalized()
    val artist = song.artist.searchNormalized()
    val album = song.album.searchNormalized()
}

// Pieces of the query, longest first, down to half its length (rounded up), at least 2
private class Matcher(private val query: String) {
    private val parts = (query.length - 1 downTo maxOf(2, (query.length + 1) / 2)).map { length ->
        query.windowed(length).filter { it.isNotBlank() }.distinct()
    }

    // Lower is better, null if there is no match
    fun tier(value: String): Int? {
        if (value.startsWith(query)) return 0
        if (query in value) return 1
        val index = parts.indexOfFirst { pieces -> pieces.any { it in value } }
        return if (index < 0) null else index + 2
    }

    // The part of the value that made it match: the whole query, else the longest piece
    fun matched(value: String): String? =
        if (query in value) query
        else parts.firstNotNullOfOrNull { pieces -> pieces.firstOrNull { it in value } }
}

// Finds what to highlight in an original (not normalized) text
class Highlighter(query: String) { // normalized and not empty
    private val matcher = Matcher(query)

    fun range(text: String): IntRange? {
        // Normalizes char by char, remembering where each result char comes from
        val normalized = StringBuilder()
        val origins = mutableListOf<Int>()
        text.forEachIndexed { index, char ->
            val part = Normalizer.normalize(char.toString(), Normalizer.Form.NFD)
                .replace(accents, "").lowercase()
            normalized.append(part)
            repeat(part.length) { origins.add(index) }
        }
        val value = normalized.toString()
        val piece = matcher.matched(value) ?: return null
        val start = value.indexOf(piece)
        var end = origins[start + piece.length - 1]
        // Keeps separate accent marks with their letter
        while (end + 1 < text.length && accents.matches(text[end + 1].toString())) end++
        return origins[start]..end
    }
}

// The query must be normalized and not empty.
// The sort is stable: equal ranks keep the order of the entries.
fun searchSongs(
    entries: List<SearchEntry>,
    query: String,
    tab: SearchTab,
    checkCancelled: () -> Unit
): List<Song> {
    val matcher = Matcher(query)
    return entries.mapNotNull { entry ->
        checkCancelled()
        val rank = when (tab) {
            // Match quality first, then title > artist > album
            SearchTab.ALL -> listOf(entry.title, entry.artist, entry.album)
                .mapIndexedNotNull { field, value -> matcher.tier(value)?.let { it * 3 + field } }
                .minOrNull()
            SearchTab.SONGS -> matcher.tier(entry.title)
            SearchTab.ARTISTS -> matcher.tier(entry.artist)
            SearchTab.ALBUMS -> matcher.tier(entry.album)
        }
        rank?.let { it to entry.song }
    }.sortedBy { it.first }.map { it.second }
}