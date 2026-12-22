package com.example.soundlevel.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.soundlevel.R
import com.example.soundlevel.ui.components.DbGauge
import com.example.soundlevel.ui.components.HistoryChart

@Composable
fun SoundLevelScreen(viewModel: SoundLevelViewModel = viewModel()) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(hasMicPermission(context)) }
    var askedOnce by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
    }

    // Re-check on every start, e.g. after returning from the system settings screen.
    LifecycleStartEffect(Unit) {
        granted = hasMicPermission(context)
        onStopOrDispose { }
    }

    // Measure only while the screen is visible, so the mic is never used in the background.
    LifecycleStartEffect(granted) {
        if (granted) viewModel.start()
        onStopOrDispose { viewModel.stop() }
    }

    LaunchedEffect(Unit) {
        if (!granted && !askedOnce) {
            askedOnce = true
            launcher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (granted) {
            val state by viewModel.state.collectAsStateWithLifecycle()
            KeepScreenOn(state.isRunning)
            MeterContent(
                state = state,
                onTogglePause = viewModel::togglePause,
                onReset = viewModel::reset,
            )
        } else {
            PermissionContent(
                onGrant = { launcher.launch(Manifest.permission.RECORD_AUDIO) },
                onOpenSettings = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        ),
                    )
                },
            )
        }
    }
}

@Composable
private fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    LaunchedEffect(enabled) { view.keepScreenOn = enabled }
}

@Composable
private fun MeterContent(state: UiState, onTogglePause: () -> Unit, onReset: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)

        DbGauge(
            db = state.current,
            statusText = when {
                state.error != null -> state.error
                state.userPaused -> stringResource(R.string.paused)
                else -> null
            },
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .widthIn(max = 360.dp),
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(stringResource(R.string.stat_min), state.min, Modifier.weight(1f))
            StatCard(stringResource(R.string.stat_avg), state.avg, Modifier.weight(1f))
            StatCard(stringResource(R.string.stat_max), state.max, Modifier.weight(1f))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onTogglePause) {
                Text(stringResource(if (state.userPaused) R.string.resume else R.string.pause))
            }
            OutlinedButton(onClick = onReset) {
                Text(stringResource(R.string.reset))
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text(stringResource(R.string.history_title), style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                HistoryChart(
                    history = state.history,
                    capacity = SoundLevelViewModel.HISTORY_SIZE,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                )
            }
        }

        Text(
            stringResource(R.string.disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun StatCard(label: String, value: Float?, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(
                text = value?.let { "%.0f".format(it) } ?: "--",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = value?.let { levelColor(it) } ?: MaterialTheme.colorScheme.onSurface,
            )
            Text("dB", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun PermissionContent(onGrant: () -> Unit, onOpenSettings: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Card {
            Column(
                Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.permission_title), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.permission_body), style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = onGrant) { Text(stringResource(R.string.permission_grant)) }
                    OutlinedButton(onClick = onOpenSettings) { Text(stringResource(R.string.permission_settings)) }
                }
            }
        }
    }
}
