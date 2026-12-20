package com.example.ui.screens

import android.content.DialogInterface
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FileRepository
import com.example.data.NexFileItem
import com.example.data.formatFileSize
import com.example.ui.components.FileThumbnailBox
import com.example.ui.components.GlassEmptyState
import com.example.ui.components.PinLockPad
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyberEmerald

@Composable
fun SafeFolderScreen(
    items: List<NexFileItem>,
    repository: FileRepository,
    onBack: () -> Unit,
    onOpenItem: (NexFileItem) -> Unit,
    onRestoreItem: (NexFileItem) -> Unit,
    onDeleteItem: (NexFileItem) -> Unit,
    onShareItem: (NexFileItem) -> Unit,
    onRefresh: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var isUnlocked by remember { mutableStateOf(false) }
    var isSettingUpPin by remember { mutableStateOf(!repository.hasPin()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isUnlocked) {
        if (isUnlocked) onRefresh()
    }

    fun launchBiometricPrompt() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val prompt = BiometricPrompt.Builder(context)
                    .setTitle("Safe Folder Lock")
                    .setSubtitle("Verify fingerprint to unlock your private vault")
                    .setNegativeButton("Use PIN", context.mainExecutor, DialogInterface.OnClickListener { _, _ -> })
                    .build()
                prompt.authenticate(
                    CancellationSignal(),
                    context.mainExecutor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            isUnlocked = true
                            errorMessage = null
                        }

                        override fun onAuthenticationFailed() {
                            errorMessage = "Biometric not recognized. Try again or enter PIN."
                        }
                    }
                )
            } catch (_: Exception) {
                errorMessage = "Biometric unavailable on this device. Use PIN."
            }
        }
    }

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
            IconButton(onClick = onBack, modifier = Modifier.testTag("safe_folder_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Safe Folder", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = if (isUnlocked) "${items.size} secured items in private vault" else "Protected vault",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isUnlocked) CyberEmerald else MaterialTheme.colorScheme.primary
                )
            }
            if (isUnlocked) {
                IconButton(onClick = { isUnlocked = false }) {
                    Icon(Icons.Outlined.LockOpen, contentDescription = "Lock Safe Folder", tint = CyberEmerald)
                }
            }
        }

        if (!isUnlocked) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                PinLockPad(
                    title = if (isSettingUpPin) "Create Vault PIN" else "Unlock Safe Folder",
                    subtitle = if (isSettingUpPin) {
                        "Set a 4-digit PIN (stored as SHA-256 hash) to protect private files."
                    } else {
                        "Enter your 4-digit PIN or use fingerprint authentication."
                    },
                    errorMessage = errorMessage,
                    onBiometricClick = if (!isSettingUpPin && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        { launchBiometricPrompt() }
                    } else null,
                    onPinComplete = { pin ->
                        if (isSettingUpPin) {
                            repository.setPin(pin)
                            isSettingUpPin = false
                            isUnlocked = true
                            errorMessage = null
                        } else if (repository.verifyPin(pin)) {
                            isUnlocked = true
                            errorMessage = null
                        } else {
                            errorMessage = "Incorrect PIN. Try again."
                        }
                    }
                )
            }
        } else if (items.isEmpty()) {
            GlassEmptyState(
                icon = Icons.Outlined.Security,
                title = "Your Safe Folder Is Empty",
                subtitle = "Move private videos, photos, audio, or documents here from any folder or player."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(items, key = { it.id }) { item ->
                    Surface(
                        onClick = { onOpenItem(item) },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FileThumbnailBox(item = item, repository = repository, size = 48.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${item.category.label} • ${formatFileSize(item.sizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onRestoreItem(item) }) {
                                Icon(Icons.Outlined.Restore, contentDescription = "Restore out of Safe Folder", tint = CyberEmerald)
                            }
                            IconButton(onClick = { onShareItem(item) }) {
                                Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.cd_share), tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { onDeleteItem(item) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.cd_delete), tint = CoralAlert)
                            }
                        }
                    }
                }
            }
        }
    }
}
