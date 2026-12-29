package com.example.ssphmusicplayer.model

enum class SortOrder(val label: String) {
    NAME("Name"),
    ARTIST("Artist"),
    ALBUM("Album"),
    NEWEST("Date (newest first)"),
    OLDEST("Date (oldest first)"),
    PLAYS("Most played")
}