package com.example.larpmusicplayer.model

// Labels of the two directions, the default one first
enum class SortKind(val first: String, val second: String) {
    TEXT("A to Z", "Z to A"),
    DATE("Newest first", "Oldest first"),
    SONGS("Most songs first", "Fewest songs first"),
    PLAYS("Most played first", "Least played first")
}

interface SortField {
    val label: String
    val kind: SortKind
}

data class Sort<F : SortField>(val field: F, val reversed: Boolean = false) : java.io.Serializable

enum class SongField(override val label: String, override val kind: SortKind) : SortField {
    NAME("Song name", SortKind.TEXT),
    ARTIST("Artist name", SortKind.TEXT),
    ALBUM("Album name", SortKind.TEXT),
    DATE("Date", SortKind.DATE),
    PLAYS("Number of plays", SortKind.PLAYS)
}

// Artists and albums lists
enum class GroupField(override val label: String, override val kind: SortKind) : SortField {
    NAME("Name", SortKind.TEXT),
    SONGS("Number of songs", SortKind.SONGS)
}

enum class PlaylistField(
    override val label: String,
    override val kind: SortKind
) : SortField {
    NAME("Playlist name", SortKind.TEXT),
    SONGS("Number of songs", SortKind.SONGS),
    CREATED("Creation date", SortKind.DATE)
}

val DEFAULT_SORT = Sort(SongField.DATE) // newest first

fun <T> Comparator<T>.reversedIf(condition: Boolean): Comparator<T> =
    if (condition) reversed() else this