package com.example.ssphmusicplayer.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

// Number of plays per song (to be moved to Room later)
class PlayCountStore(context: Context) {
    private val prefs = context.getSharedPreferences("play_counts", Context.MODE_PRIVATE)

    fun increment(songId: String) {
        prefs.edit().putInt(songId, prefs.getInt(songId, 0) + 1).apply()
    }

    // Emits the counts now, then after every change
    val counts: Flow<Map<String, Int>> = callbackFlow {
        fun read() = prefs.all.mapValues { it.value as Int }
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> trySend(read()) }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(read())
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    fun reset() {
        prefs.edit().clear().apply()
    }
}