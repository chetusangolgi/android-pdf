package com.rickperuse.reader.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rickperuse.reader.data.model.ReaderTheme
import com.rickperuse.reader.viewmodel.TtsState

@Composable
fun TtsControls(
    ttsState: TtsState,
    theme: ReaderTheme,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(16.dp)) {
        Text(
            "Text-to-Speech",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = theme.text
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Play controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onStop, enabled = ttsState.isPlaying || ttsState.isPaused) {
                Icon(Icons.Default.Stop, "Stop", tint = theme.text)
            }

            Spacer(modifier = Modifier.width(16.dp))

            FilledIconButton(
                onClick = {
                    when {
                        ttsState.isPlaying -> onPause()
                        ttsState.isPaused -> onResume()
                        else -> onPlay()
                    }
                },
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    if (ttsState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (ttsState.isPlaying) "Pause" else "Play",
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Speed slider
        Text("Speed: ${"%.1f".format(ttsState.speed)}x", fontSize = 13.sp, color = theme.text.copy(alpha = 0.7f))
        Slider(
            value = ttsState.speed,
            onValueChange = onSpeedChange,
            valueRange = 0.5f..3f,
            steps = 9
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Pitch slider
        Text("Pitch: ${"%.1f".format(ttsState.pitch)}x", fontSize = 13.sp, color = theme.text.copy(alpha = 0.7f))
        Slider(
            value = ttsState.pitch,
            onValueChange = onPitchChange,
            valueRange = 0.5f..2f,
            steps = 5
        )
    }
}
