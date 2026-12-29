package com.example.larpmusicplayer.model

interface SortOption {
    val label: String
}

enum class SortOrder(override val label: String) : SortOption {
    NAME("Name (A to Z)"),
    NAME_DESC("Name (Z to A)"),
    ARTIST("Artist"),
    ALBUM("Album"),
    NEWEST("Date (newest first)"),
    OLDEST("Date (oldest first)"),
    PLAYS("Most played")
}
val DEFAULT_SORT = SortOrder.NEWEST