package com.example.larpmusicplayer.model

import android.net.Uri

data class Artist(
    val key: String, // identifies the artist, ignoring case and outer spaces
    val name: String,
    val songs: List<Song>, // visible songs only
    val coverUri: Uri // song whose cover represents the artist
)

val Song.artistKey: String get() = artist.trim().lowercase()