package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.VaultEntryEntity
import com.example.ui.components.BrainCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.copyToSystemClipboard
import com.example.ui.theme.BrainTheme
import com.example.ui.theme.MonoFontFamily

@Composable
fun VaultScreen(
    hasPinConfigured: Boolean,
    isUnlocked: Boolean,
    vaultError: String?,
    entries: List<VaultEntryEntity>,
    onBack: () -> Unit,
    onSetupPin: (String) -> Unit,
    onUnlock: (String) -> Unit,
    onLock: () -> Unit,
    onClearError: () -> Unit,
    onSaveEntry: (Long, String, String, String, String) -> Unit,
    onDecrypt: (VaultEntryEntity) -> String,
    onDeleteEntry: (VaultEntryEntity) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val accents = BrainTheme.accents
    var showAddSheet by remember { mutableStateOf(false) }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_vault_shield)
    } else null

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 12.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Private Vault", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Android Keystore AES-256-GCM encrypted",
                            style = MaterialTheme.typography.labelSmall,
                            color = accents.vaultAccent
                        )
                    }
                    if (isUnlocked) {
                        TextButton(onClick = onLock) {
                            Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(16.dp), tint = accents.vaultAccent)
                            Text(" Lock", color = accents.vaultAccent)
                        }
                    }
                }

                if (!isUnlocked) {
                    var pinInput by remember { mutableStateOf("") }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        AsyncImage(
                            model = R.drawable.img_vault_shield,
                            contentDescription = "Private Vault security shield",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(132.dp)
                                .clip(RoundedCornerShape(28.dp))
                        )
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = if (hasPinConfigured) "Vault is Locked" else "Create Vault PIN",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (hasPinConfigured) {
                                "Enter your PIN to decrypt and view stored credentials, ID numbers, and private notes."
                            } else {
                                "Set a 4+ digit PIN. Secrets are encrypted locally with hardware-backed AES-256-GCM and excluded from plain backups."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(20.dp))
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = {
                                if (it.length <= 8 && it.all(Char::isDigit)) {
                                    pinInput = it
                                    if (vaultError != null) onClearError()
                                }
                            },
                            label = { Text(if (hasPinConfigured) "Enter PIN" else "New PIN (4-8 digits)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            isError = vaultError != null,
                            supportingText = {
                                if (vaultError != null) Text(vaultError, color = accents.urgentAccent)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 280.dp)
                                .testTag("vault_pin_input"),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = {
                                val pin = pinInput
                                pinInput = ""
                                if (hasPinConfigured) onUnlock(pin) else onSetupPin(pin)
                            },
                            enabled = pinInput.length >= 4,
                            colors = ButtonDefaults.buttonColors(containerColor = accents.vaultAccent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 280.dp)
                                .height(50.dp)
                                .testTag("vault_unlock_button")
                        ) {
                            Icon(if (hasPinConfigured) Icons.Rounded.LockOpen else Icons.Rounded.Lock, null, modifier = Modifier.size(18.dp))
                            Text(if (hasPinConfigured) "  Unlock Vault" else "  Set PIN & Open Vault")
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (entries.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.Lock,
                                    title = "Your encrypted vault is empty",
                                    subtitle = "Store passport/visa references, account recovery notes, or private IDs safely on this device.",
                                    accentColor = accents.vaultAccent,
                                    actionLabel = "Add Secret Entry",
                                    onAction = { showAddSheet = true }
                                )
                            }
                        } else {
                            items(entries, key = { it.id }) { entry ->
                                var revealed by remember(entry.id) { mutableStateOf(false) }
                                val decrypted = remember(entry.id, revealed) {
                                    if (revealed) onDecrypt(entry) else "••••••••••••"
                                }
                                BrainCard(borderColor = accents.vaultAccent.copy(alpha = 0.28f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Surface(color = accents.vaultContainer, shape = RoundedCornerShape(8.dp)) {
                                            Text(
                                                entry.category,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accents.vaultAccent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        Row {
                                            IconButton(onClick = { revealed = !revealed }) {
                                                Icon(
                                                    if (revealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = if (revealed) "Hide secret" else "Reveal secret",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(onClick = {
                                                copyToSystemClipboard(context, entry.title, onDecrypt(entry))
                                                onMessage("Copied '${entry.title}' to clipboard")
                                            }) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy secret", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { onDeleteEntry(entry) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = accents.urgentAccent, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                    Text(entry.title, style = MaterialTheme.typography.titleMedium)
                                    if (entry.usernameHint.isNotBlank()) {
                                        Text(
                                            entry.usernameHint,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            decrypted,
                                            fontFamily = MonoFontFamily,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isUnlocked) {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = accents.vaultAccent,
                contentColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 18.dp)
                    .testTag("vault_add_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Vault Secret")
            }
        }
    }

    if (showAddSheet) {
        VaultEntrySheet(
            onDismiss = { showAddSheet = false },
            onSave = { title, cat, hint, secret ->
                onSaveEntry(0L, title, cat, hint, secret)
                showAddSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VaultEntrySheet(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Credential") }
    var hint by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("New Encrypted Entry", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close") }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Credential", "ID", "Visa", "Finance", "Note").forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title (e.g., Passport / Work Login)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = hint,
                onValueChange = { hint = it },
                label = { Text("Username / Reference hint (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = secret,
                onValueChange = { secret = it },
                label = { Text("Sensitive value (AES-256 encrypted)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { onSave(title, category, hint, secret) },
                enabled = title.isNotBlank() && secret.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = BrainTheme.accents.vaultAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Encrypt & Save")
            }
        }
    }
}
