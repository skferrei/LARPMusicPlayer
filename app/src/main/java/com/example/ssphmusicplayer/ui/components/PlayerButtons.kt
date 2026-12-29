package com.example.ssphmusicplayer.ui.components

import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.Player
import com.example.ssphmusicplayer.playback.PlayerState

// Buttons shared by the queue and Now Playing pages
@Composable
fun ShuffleButton(player: PlayerState) {
    val context = LocalContext.current
    IconToggleButton(
        checked = player.isShuffled,
        onCheckedChange = { activate ->
            if (player.queue.isNotEmpty()) {
                player.toggleShuffle()
                if (activate) {
                    Toast.makeText(context, "Shuffle done!", Toast.LENGTH_SHORT).show()
                }
            }
        },
        // Inverted colors when shuffle is on
        colors = IconButtonDefaults.iconToggleButtonColors(
            checkedContainerColor = MaterialTheme.colorScheme.primary,
            checkedContentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        Icon(Icons.Default.Shuffle, contentDescription = "Shuffle")
    }
}

@Composable
fun LoopButton(player: PlayerState) {
    IconButton(onClick = player::cycleRepeatMode) {
        val one = player.repeatMode == Player.REPEAT_MODE_ONE
        Icon(
            if (one) Icons.Default.RepeatOne else Icons.Default.Repeat,
            contentDescription = "Loop mode",
            tint = if (player.repeatMode == Player.REPEAT_MODE_OFF) {
                MaterialTheme.colorScheme.outline
            } else {
                MaterialTheme.colorScheme.primary
            }
        )
    }
}