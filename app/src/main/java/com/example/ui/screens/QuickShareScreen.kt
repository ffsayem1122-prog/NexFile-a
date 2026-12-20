package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.NexFileItem
import com.example.data.QuickShareEngine
import com.example.data.formatFileSize
import com.example.ui.components.NetworkStatusPill
import com.example.ui.components.RadarScanCanvas
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.NeonCyan
import kotlinx.coroutines.launch

@Composable
fun QuickShareScreen(
    engine: QuickShareEngine,
    availableFiles: List<NexFileItem>,
    onBack: () -> Unit,
    onPickFilesToImportAndSend: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf("RECEIVE") } // SEND or RECEIVE
    val peers by engine.peers.collectAsState()
    val transfers by engine.transfers.collectAsState()
    val status by engine.statusMessage.collectAsState()
    val isListening by engine.isListening.collectAsState()
    var selectedToSend by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(mode) {
        engine.stopAll()
        if (mode == "RECEIVE") {
            engine.startReceiver()
        } else {
            engine.startSenderDiscovery()
        }
    }

    DisposableEffect(Unit) {
        onDispose { engine.stopAll() }
    }

    val isWifi = remember(mode) { engine.isWifiConnected() }
    val isMobile = remember(mode) { engine.isMobileDataConnected() }
    val localIp = remember(mode) { engine.getLocalIpAddress() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("quick_share_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Quick Share", style = MaterialTheme.typography.titleLarge)
                Text(
                    "LAN P2P • SHA-256 verified • $localIp",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            NetworkStatusPill(isWifi = isWifi, isMobile = isMobile)
            IconButton(onClick = {
                try {
                    context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (_: Exception) {
                }
            }) {
                Icon(Icons.Outlined.Settings, contentDescription = "Wi-Fi settings")
            }
        }

        // Send / Receive segmented chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilterChip(
                selected = mode == "RECEIVE",
                onClick = { mode = "RECEIVE" },
                label = { Text("Receive") },
                leadingIcon = { Icon(Icons.Outlined.Download, null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = mode == "SEND",
                onClick = { mode = "SEND" },
                label = { Text("Send") },
                leadingIcon = { Icon(Icons.Outlined.Upload, null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.weight(1f)
            )
        }

        // Animated Radar Hero Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                RadarScanCanvas(
                    active = isListening,
                    modifier = Modifier.size(156.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text(status, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    if (mode == "RECEIVE") "Keep sender on same Wi-Fi or hotspot. Incoming files save to Downloads / Received."
                    else "Select files below, then tap a nearby NexFileO device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (mode == "SEND") {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Nearby Devices (${peers.size})", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(onClick = onPickFilesToImportAndSend) {
                            Text("Import File")
                        }
                    }
                }
                if (peers.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Waiting for another device running NexFileO Receive mode on the same Wi-Fi or Hotspot…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(peers, key = { it.host }) { peer ->
                        val chosenFiles = availableFiles.filter { selectedToSend.contains(it.path) }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, CyberEmerald.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Devices, null, tint = CyberEmerald, modifier = Modifier.size(30.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(peer.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${peer.host}:${peer.port}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Button(
                                    onClick = {
                                        scope.launch {
                                            engine.sendFiles(peer.host, peer.port, chosenFiles)
                                        }
                                    },
                                    enabled = chosenFiles.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberEmerald, contentColor = MaterialTheme.colorScheme.onSecondary)
                                ) {
                                    Text("Send (${chosenFiles.size})")
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        "Pick Workspace Files (${selectedToSend.size} selected)",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(availableFiles.filter { !it.isDirectory && !it.isSaf }.take(25), key = { it.id }) { file ->
                    val selected = selectedToSend.contains(file.path)
                    Surface(
                        onClick = {
                            selectedToSend = if (selected) selectedToSend - file.path else selectedToSend + file.path
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, if (selected) NeonCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(file.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(formatFileSize(file.sizeBytes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (transfers.isNotEmpty()) {
                item {
                    Text("Transfers", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
                }
                items(transfers, key = { it.id }) { tx ->
                    val frac = if (tx.totalBytes > 0L) (tx.transferredBytes.toFloat() / tx.totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(tx.fileName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (tx.isComplete) Icon(Icons.Rounded.CheckCircle, null, tint = CyberEmerald, modifier = Modifier.size(18.dp))
                                if (tx.isFailed) Icon(Icons.Rounded.ErrorOutline, null, tint = CoralAlert, modifier = Modifier.size(18.dp))
                            }
                            LinearProgressIndicator(
                                progress = { frac },
                                color = if (tx.isFailed) CoralAlert else CyberEmerald,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                "${tx.statusText} • ${formatFileSize(tx.transferredBytes)} / ${formatFileSize(tx.totalBytes)}" +
                                    if (tx.sha256.isNotBlank()) " • SHA:${tx.sha256}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
