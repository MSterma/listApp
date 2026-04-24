package com.example.myapplication

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun StopwatchComponent(
    seconds: Int,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onSave: () -> Unit
) {
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60
    val timeFormatted = String.format("%02d:%02d", minutes, remainingSeconds)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "Czas przygotowania", style = MaterialTheme.typography.labelLarge)
            Text(
                text = timeFormatted,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                FilledIconButton(onClick = onStart) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Start")
                }
                FilledTonalIconButton(onClick = onPause) {
                    Icon(Icons.Filled.Pause, contentDescription = "Stop")
                }
                OutlinedIconButton(onClick = onReset) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Przerwij i wyzeruj")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onSave,
                enabled = seconds > 0
            ) {
                Icon(Icons.Filled.Save, contentDescription = "Zapisz", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Zapisz czas")
            }
        }
    }
}