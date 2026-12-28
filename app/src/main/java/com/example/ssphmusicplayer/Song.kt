package com.example.ssphmusicplayer

import android.net.Uri

data class Song(
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val dateModified: Long // seconds since 1970
)