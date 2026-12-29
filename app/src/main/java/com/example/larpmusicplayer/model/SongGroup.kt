package com.example.larpmusicplayer.model

import android.net.Uri

// An artist or an album
data class SongGroup(
    val key: String, // identifies the group, ignoring case and outer spaces
    val name: String,
    val songs: List<Song>, // visible songs only
    val coverUri: Uri // song whose cover represents the group
)

private fun String.normalized() = trim().lowercase()

val Song.artistKey: String get() = artist.normalized()

// Same album name and same album artist (name alone if that tag is missing)
val Song.albumKey: String
    get() {
        val name = album.normalized()
        // All songs without an album stay in a single group
        val owner = if (name == "unknown album") "" else albumArtist.normalized()
        return "$name\n$owner"
    }

fun List<Song>.toGroups(keyOf: (Song) -> String, nameOf: (Song) -> String): List<SongGroup> =
    groupBy(keyOf).map { (key, songs) ->
        val newest = songs.maxBy { it.dateModified }
        SongGroup(key, nameOf(newest).trim(), songs, newest.uri)
    }