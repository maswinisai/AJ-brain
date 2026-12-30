package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.BrainCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BrainTheme

@Composable
fun HubScreen(
    workCount: Int,
    personalCount: Int,
    projectCount: Int,
    fileCount: Int,
    clipboardCount: Int,
    vaultCount: Int,
    onNavigate: (String) -> Unit
) {
    val accents = BrainTheme.accents

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Brain Hub", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Dedicated workspaces, tools, privacy vault & preferences",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item { SectionHeader(title = "Workspaces") }
            item {
                HubRowCard(
                    title = "Work Brain",
                    subtitle = "Checklists, shifts, stock & expiry, maintenance, sales & inspections",
                    badge = "$workCount open",
                    icon = Icons.Rounded.Work,
                    accent = accents.workAccent,
                    container = accents.workContainer,
                    testTag = "hub_work_brain",
                    onClick = { onNavigate("work_brain") }
                )
            }
            item {
                HubRowCard(
                    title = "Personal Brain",
                    subtitle = "Family, finances, property, visa deadlines, shopping & goals",
                    badge = "$personalCount open",
                    icon = Icons.Rounded.Person,
                    accent = accents.personalAccent,
                    container = accents.personalContainer,
                    testTag = "hub_personal_brain",
                    onClick = { onNavigate("personal_brain") }
                )
            }

            item { Spacer(Modifier.height(4.dp)); SectionHeader(title = "Ecosystem Tools") }
            item {
                HubRowCard(
                    title = "Project Hub",
                    subtitle = "Track progress, milestones, and target completion dates",
                    badge = "$projectCount projects",
                    icon = Icons.Rounded.RocketLaunch,
                    accent = accents.projectAccent,
                    container = accents.projectContainer,
                    testTag = "hub_projects",
                    onClick = { onNavigate("projects") }
                )
            }
            item {
                HubRowCard(
                    title = "File Hub",
                    subtitle = "Local document catalog using zero-permission Android picker",
                    badge = "$fileCount files",
                    icon = Icons.Rounded.FolderOpen,
                    accent = accents.aiAccent,
                    container = accents.aiContainer,
                    testTag = "hub_files",
                    onClick = { onNavigate("files") }
                )
            }
            item {
                HubRowCard(
                    title = "Universal Clipboard",
                    subtitle = "Save, pin, copy & share reusable snippets and templates",
                    badge = "$clipboardCount clips",
                    icon = Icons.Rounded.ContentPaste,
                    accent = accents.personalAccent,
                    container = accents.personalContainer,
                    testTag = "hub_clipboard",
                    onClick = { onNavigate("clipboard") }
                )
            }
            item {
                HubRowCard(
                    title = "Private Vault",
                    subtitle = "PIN-protected & encrypted with Android Keystore AES-256-GCM",
                    badge = "$vaultCount encrypted",
                    icon = Icons.Rounded.Lock,
                    accent = accents.vaultAccent,
                    container = accents.vaultContainer,
                    testTag = "hub_vault",
                    onClick = { onNavigate("vault") }
                )
            }

            item { Spacer(Modifier.height(4.dp)); SectionHeader(title = "System & Privacy") }
            item {
                HubRowCard(
                    title = "AI Brain Assistant",
                    subtitle = "English, தமிழ் & Tanglish voice, vision & bulletin analysis",
                    badge = "Gemini",
                    icon = Icons.Rounded.AutoAwesome,
                    accent = accents.aiAccent,
                    container = accents.aiContainer,
                    testTag = "hub_ai",
                    onClick = { onNavigate("ai") }
                )
            }
            item {
                HubRowCard(
                    title = "Settings, Privacy & Backup",
                    subtitle = "Theme, AI context permissions, JSON backup export/restore",
                    badge = "Local-first",
                    icon = Icons.Rounded.Settings,
                    accent = MaterialTheme.colorScheme.onSurfaceVariant,
                    container = MaterialTheme.colorScheme.surfaceVariant,
                    testTag = "hub_settings",
                    onClick = { onNavigate("settings") }
                )
            }
        }
    }
}

@Composable
private fun HubRowCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    accent: Color,
    container: Color,
    testTag: String,
    onClick: () -> Unit
) {
    BrainCard(
        modifier = Modifier.testTag(testTag),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(container),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
