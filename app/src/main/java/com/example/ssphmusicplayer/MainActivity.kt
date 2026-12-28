package com.example.ssphmusicplayer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ssphmusicplayer.ui.main.MainScreen
import com.example.ssphmusicplayer.ui.theme.SSPHMusicPlayerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SSPHMusicPlayerTheme {
                MainScreen()
            }
        }
    }
}