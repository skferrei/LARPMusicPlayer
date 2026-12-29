package com.example.larpmusicplayer.model

import android.net.Uri

data class Song(
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val dateModified: Long, // seconds since 1970
    val durationMs: Long,
    val sizeBytes: Long,
    val albumArtist: String = "" // empty when the tag is missing
)