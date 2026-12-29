package com.example.larpmusicplayer.model

enum class SortOrder(val label: String) {
    NAME("Name"),
    ARTIST("Artist"),
    ALBUM("Album"),
    NEWEST("Date (newest first)"),
    OLDEST("Date (oldest first)"),
    PLAYS("Most played")
}

val DEFAULT_SORT = SortOrder.NEWEST