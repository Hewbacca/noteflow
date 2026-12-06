package com.noteflow.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noteflow.app.engine.ClefType
import com.noteflow.app.engine.DifficultyLevel
import com.noteflow.app.engine.KeySignature
import com.noteflow.app.engine.TimeSignature
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ConfigScreen(
    viewModel: NoteFlowViewModel,
    onStartPractice: () -> Unit
) {
    val config by viewModel.config.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("NoteFlow") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Configure Sight-Reading Exercise",
                style = MaterialTheme.typography.titleMedium
            )

            // Difficulty Level
            SectionCard(title = "Difficulty (${config.level.description})") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DifficultyLevel.entries.forEach { level ->
                        FilterChip(
                            selected = config.level == level,
                            onClick = { viewModel.updateLevel(level) },
                            label = { Text(level.label) }
                        )
                    }
                }
            }

            // Clef
            SectionCard(title = "Clef") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClefType.entries.forEach { clef ->
                        FilterChip(
                            selected = config.clefType == clef,
                            onClick = { viewModel.updateClef(clef) },
                            label = { Text(clef.displayName) }
                        )
                    }
                }
            }

            // Key Signatures (multi-select)
            SectionCard(
                title = "Key Signatures (${config.selectedKeys.size} selected)",
                actionLabel = if (config.selectedKeys.size < KeySignature.entries.size) "Select All" else null,
                onActionClick = viewModel::selectAllKeys
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    KeySignature.entries.forEach { key ->
                        FilterChip(
                            selected = key in config.selectedKeys,
                            onClick = { viewModel.toggleKey(key) },
                            label = { Text(key.displayName) }
                        )
                    }
                }
            }

            // Time Signatures (multi-select) & Measures
            SectionCard(
                title = "Time Signatures (${config.selectedTimeSignatures.size} selected) & Length",
                actionLabel = if (config.selectedTimeSignatures.size < TimeSignature.entries.size) "Select All" else null,
                onActionClick = viewModel::selectAllTimeSignatures
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeSignature.entries.forEach { ts ->
                        FilterChip(
                            selected = ts in config.selectedTimeSignatures,
                            onClick = { viewModel.toggleTimeSignature(ts) },
                            label = { Text(ts.displayName) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4, 8, 12, 16).forEach { count ->
                        FilterChip(
                            selected = config.measureCount == count,
                            onClick = { viewModel.updateMeasureCount(count) },
                            label = { Text("$count bars") }
                        )
                    }
                }
            }

            // Tempo & Practice Options
            SectionCard(title = "Tempo & Practice Aids") {
                Text(
                    text = "Tempo: ${config.tempoBpm} BPM",
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = config.tempoBpm.toFloat(),
                    onValueChange = { viewModel.updateTempo(it.roundToInt()) },
                    valueRange = 40f..180f
                )
                OptionToggleRow(
                    label = "Disappearing Measures",
                    checked = config.disappearingMeasures,
                    onCheckedChange = viewModel::toggleDisappearingMeasures
                )
                OptionToggleRow(
                    label = "Metronome Click",
                    checked = config.metronomeEnabled,
                    onCheckedChange = viewModel::toggleMetronome
                )
                OptionToggleRow(
                    label = "Count-In Measure",
                    checked = config.countInEnabled,
                    onCheckedChange = viewModel::toggleCountIn
                )
            }

            Button(
                onClick = {
                    viewModel.generateNewExercise()
                    onStartPractice()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Default.MusicNote, contentDescription = null)
                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                Text("Generate & Practice")
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                if (actionLabel != null && onActionClick != null) {
                    TextButton(onClick = onActionClick) {
                        Text(actionLabel)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun OptionToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
