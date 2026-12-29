package com.example.ssphmusicplayer

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ssphmusicplayer.ui.main.MainScreen
import com.example.ssphmusicplayer.ui.theme.SSPHMusicPlayerTheme

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_NOW_PLAYING = "open_now_playing"
    }

    // True when the notification asked for the Now Playing page
    private var openNowPlaying by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Ignored after a rotation or when reopened from the recent apps
        val fromRecents = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !fromRecents) readIntent(intent)
        setContent {
            SSPHMusicPlayerTheme {
                MainScreen(
                    openNowPlaying = openNowPlaying,
                    onNowPlayingOpened = { openNowPlaying = false }
                )
            }
        }
    }

    // Called when the app is already open
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readIntent(intent)
    }

    private fun readIntent(intent: Intent) {
        if (intent.getBooleanExtra(EXTRA_NOW_PLAYING, false)) openNowPlaying = true
    }
}