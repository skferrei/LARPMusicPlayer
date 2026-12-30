package com.example.larpmusicplayer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import java.text.Normalizer

private const val MIN_ITEMS = 100
private const val SHOW_AFTER_MS = 1000L
private const val SCROLL_GAP_MS = 500L // a shorter pause between two swipes is still scrolling
private const val HIDE_AFTER_MS = 2000L
private const val PREVIEW_MS = 1000L

// Letters without an accent decomposition
private val specialLetters = mapOf('Ø' to 'O', 'Æ' to 'A', 'Œ' to 'O', 'Ł' to 'L', 'Đ' to 'D')

private fun letterOf(name: String): Char {
    val first = name.trim().firstOrNull()?.uppercaseChar() ?: return '#'
    val base = specialLetters[first]
        ?: Normalizer.normalize(first.toString(), Normalizer.Form.NFD).first()
    return if (base in 'A'..'Z') base else '#'
}

// The existing letters, in display order, each with the index it jumps to
private fun buildIndex(names: List<String?>, reversed: Boolean): List<Pair<Char, Int>> {
    val letters = names.map { name -> name?.let(::letterOf) } // null: not indexed
    val targets = mutableMapOf<Char, Int>()
    letters.forEachIndexed { index, letter ->
        if (letter != null) targets.putIfAbsent(letter, index)
    }
    // Z to A: "#" is at the bottom, so it goes to the items that follow the letters
    if (reversed) {
        val lastLetter = letters.indexOfLast { it != null && it != '#' }
        val after = (lastLetter + 1 until letters.size).firstOrNull { letters[it] == '#' }
        if (after != null) targets['#'] = after
    }
    val order = compareBy<Pair<Char, Int>> { it.first } // "#" comes before "A"
    val sorted = targets.toList().sortedWith(order)
    return if (reversed) sorted.asReversed() else sorted
}

// Floating letters for fast scrolling in a list sorted by name
@Composable
fun BoxScope.AlphabetIndex(
    names: List<String?>, // one per list item, in list order
    reversed: Boolean,
    listState: LazyListState,
    endPadding: Dp // keeps the buttons at the end of the rows free
) {
    if (names.size < MIN_ITEMS) return
    val entries = remember(names, reversed) { buildIndex(names, reversed) }

    var visible by remember { mutableStateOf(false) }
    var touching by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Char?>(null) }
    val scrolling = listState.isScrollInProgress

    // The big letter stays one second after the finger is lifted
    LaunchedEffect(selected, touching) {
        if (selected != null && !touching) {
            delay(PREVIEW_MS)
            selected = null
        }
    }

    // Appears after one second of scrolling
    LaunchedEffect(listState) {
        var start = 0L
        var stop = 0L
        var wasScrolling = false
        snapshotFlow { listState.isScrollInProgress }.collectLatest { isScrolling ->
            val now = System.nanoTime() / 1_000_000
            if (isScrolling) {
                if (now - stop > SCROLL_GAP_MS) start = now
                wasScrolling = true
                delay(SHOW_AFTER_MS - (now - start))
                visible = true
            } else if (wasScrolling) {
                stop = now
            }
        }
    }

    // Disappears after two seconds without scrolling or touching
    LaunchedEffect(visible, scrolling, touching) {
        if (visible && !scrolling && !touching) {
            delay(HIDE_AFTER_MS)
            visible = false
        }
    }

    if (!visible) return

    // Only the letters themselves react to touches
    BoxWithConstraints(
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .fillMaxHeight()
            .padding(top = 8.dp, end = endPadding, bottom = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        // Smaller letters if the screen is too short
        val cell = minOf(20.dp, maxHeight / entries.size.coerceAtLeast(1))
        val fontSize = with(LocalDensity.current) { (cell * 0.65f).toSp() }

        Row(verticalAlignment = Alignment.CenterVertically) {
            // The selected letter, shown big on the left of the bar
            selected?.let { letter ->
                Box(
                    modifier = Modifier
                        .padding(end = 16.dp)
                        .size(64.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = letter.toString(),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Column(
                modifier = Modifier
                    .width(28.dp)
                    .background(
                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f),
                        RoundedCornerShape(14.dp)
                    )
                    // Tap a letter, or slide from letter to letter
                    .pointerInput(entries) {
                        awaitEachGesture {
                            var last = -1
                            fun jump(y: Float) {
                                val i = (y / size.height * entries.size).toInt()
                                    .coerceIn(0, entries.lastIndex)
                                if (i != last) {
                                    last = i
                                    selected = entries[i].first
                                    listState.requestScrollToItem(entries[i].second)
                                }
                            }

                            val down = awaitFirstDown()
                            down.consume()
                            touching = true
                            try {
                                jump(down.position.y)
                                do {
                                    val change = awaitPointerEvent().changes
                                        .firstOrNull { it.id == down.id } ?: break
                                    if (change.pressed) jump(change.position.y)
                                    change.consume()
                                } while (change.pressed)
                            } finally {
                                touching = false
                            }
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                entries.forEach { (letter, _) ->
                    Box(Modifier.height(cell), contentAlignment = Alignment.Center) {
                        Text(letter.toString(), fontSize = fontSize, lineHeight = fontSize)
                    }
                }
            }
        }
    }
}