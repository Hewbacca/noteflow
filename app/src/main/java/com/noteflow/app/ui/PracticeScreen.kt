package com.noteflow.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noteflow.app.ui.components.SheetMusicWebView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeScreen(
    viewModel: NoteFlowViewModel,
    onNavigateBack: () -> Unit
) {
    val config by viewModel.config.collectAsStateWithLifecycle()
    val score by viewModel.currentScore.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        onDispose { viewModel.stopPlayback() }
    }

    val activeConfig = score?.config ?: config

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "${activeConfig.level.label} · ${activeConfig.keySignature.displayName} · ${activeConfig.timeSignature.displayName}"
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.stopPlayback()
                        onNavigateBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Status strip
            Surface(
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val statusText = when {
                        playback.countInRemaining > 0 -> "Count-in: ${playback.countInRemaining}"
                        playback.isPlaying -> "Bar ${playback.currentMeasureIndex + 1} / ${config.measureCount} · Beat ${playback.currentBeatInMeasure + 1}"
                        playback.isFinished -> "Complete!"
                        else -> "Ready · ${config.tempoBpm} BPM"
                    }
                    Text(text = statusText, style = MaterialTheme.typography.titleSmall)

                    FilterChip(
                        selected = config.disappearingMeasures,
                        onClick = { viewModel.toggleDisappearingMeasures(!config.disappearingMeasures) },
                        leadingIcon = {
                            Icon(Icons.Default.VisibilityOff, contentDescription = null)
                        },
                        label = { Text("Disappear") }
                    )
                }
            }

            // Sheet music renderer
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val xml = score?.musicXml.orEmpty()
                SheetMusicWebView(
                    musicXml = xml,
                    currentStepIndex = playback.currentStepIndex,
                    currentMeasureIndex = playback.currentMeasureIndex,
                    disappearingMeasures = config.disappearingMeasures,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Transport controls
            Surface(
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { viewModel.togglePlayStop() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (playback.isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = null
                        )
                        Text(
                            text = if (playback.isPlaying) " Stop" else " Play",
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = { viewModel.generateNewExercise() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Text(
                            text = " Next",
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
