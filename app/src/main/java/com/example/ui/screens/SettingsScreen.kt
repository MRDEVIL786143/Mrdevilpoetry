package com.example.ui.screens

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.UserPreferences
import com.example.domain.model.AppThemeMode
import com.example.domain.model.ReadingTheme
import com.example.ui.util.ShareAndClipboardHelper
import com.example.worker.NotificationHelper
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    hasApiKey: Boolean,
    initialApiKeyValue: String,
    isTestingKey: Boolean,
    keyTestMessage: String?,
    onChangeAppTheme: (AppThemeMode) -> Unit,
    onChangeReadingTheme: (ReadingTheme) -> Unit,
    onChangeFontSize: (Float) -> Unit,
    onChangeDailyNotification: (Boolean, Int, Int) -> Unit,
    onChangeSyncNotification: (Boolean) -> Unit,
    onChangeAutoGrow: (Boolean, Int) -> Unit,
    onSavePoetryUrl: (String) -> Unit,
    onSyncNow: () -> Unit,
    onSaveApiKey: (String) -> Unit,
    onRemoveApiKey: () -> Unit,
    onTestApiKey: (String) -> Unit,
    onClearCache: () -> Unit,
    onExportFavorites: suspend () -> String,
    onExportLibraryJson: suspend () -> File,
    onOpenAbout: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenCommunityRules: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var urlInput by remember(preferences.poetrySyncUrl) { mutableStateOf(preferences.poetrySyncUrl) }
    var apiKeyInput by remember(hasApiKey) { mutableStateOf(initialApiKeyValue) }
    var showApiKey by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showClearCacheDialog by remember { mutableStateOf(false) }
    var isExportingJson by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onChangeDailyNotification(true, preferences.notificationHour, preferences.notificationMinute)
            Toast.makeText(context, "Daily Poetry notification enabled", Toast.LENGTH_SHORT).show()
        } else {
            onChangeDailyNotification(false, preferences.notificationHour, preferences.notificationMinute)
            Toast.makeText(context, "Notification permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "settings_title") {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Appearance & Reading Defaults
        item(key = "settings_appearance") {
            SettingsSectionCard(title = "Appearance & Reader") {
                Text(
                    text = "App Theme",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = preferences.appThemeMode == mode,
                            onClick = { onChangeAppTheme(mode) },
                            label = { Text(mode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("theme_${mode.name}")
                        )
                    }
                }

                Text(
                    text = "Default Reading Theme",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ReadingTheme.entries, key = { it.name }) { rTheme ->
                        FilterChip(
                            selected = preferences.readingTheme == rTheme,
                            onClick = { onChangeReadingTheme(rTheme) },
                            label = { Text(rTheme.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                            )
                        )
                    }
                }

                Text(
                    text = "Default Urdu Font Size (${preferences.fontSizeSp.toInt()}sp)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = preferences.fontSizeSp,
                    onValueChange = onChangeFontSize,
                    valueRange = 16f..38f
                )
            }
        }

        // Daily Notification
        item(key = "settings_notifications") {
            SettingsSectionCard(title = "Daily Poetry & Alerts") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Poetry of the Day",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Daily notification at ${String.format(Locale.US, "%02d:%02d", preferences.notificationHour, preferences.notificationMinute)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.dailyNotificationEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NotificationHelper.hasNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onChangeDailyNotification(
                                    enabled,
                                    preferences.notificationHour,
                                    preferences.notificationMinute
                                )
                            }
                        },
                        modifier = Modifier.testTag("daily_notif_switch")
                    )
                }

                OutlinedButton(
                    onClick = { showTimePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Change Daily Notification Time")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "New Poetry Sync Alert",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Notify when remote JSON adds new shayari",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.syncNotificationEnabled,
                        onCheckedChange = onChangeSyncNotification
                    )
                }
            }
        }

        // Auto-grow library with Gemini
        item(key = "settings_autogrow") {
            SettingsSectionCard(title = "Auto-Grow Library (Gemini AI)") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Auto-grow library daily",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Automatically generates original shers per category daily using your saved Gemini API key.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.autoGrowEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && !hasApiKey) {
                                Toast.makeText(
                                    context,
                                    "Save your Gemini API key below first",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                onChangeAutoGrow(enabled, preferences.autoGrowCountPerCategory)
                            }
                        },
                        modifier = Modifier.testTag("autogrow_switch")
                    )
                }

                Text(
                    text = "Daily new poems per category",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 20).forEach { count ->
                        FilterChip(
                            selected = preferences.autoGrowCountPerCategory == count,
                            onClick = { onChangeAutoGrow(preferences.autoGrowEnabled, count) },
                            label = { Text("$count / category") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }
        }

        // Remote Poetry JSON Sync URL
        item(key = "settings_sync") {
            SettingsSectionCard(title = "Online + Offline Sync") {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Poetry JSON Feed URL") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sync_url_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onSavePoetryUrl(urlInput)
                            Toast.makeText(context, "Sync URL saved", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save URL")
                    }
                    Button(
                        onClick = {
                            onSavePoetryUrl(urlInput)
                            onSyncNow()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sync Now")
                    }
                }
            }
        }

        // Encrypted Gemini API Key Management
        item(key = "settings_gemini_key") {
            SettingsSectionCard(title = "Gemini AI API Key (Encrypted)") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Key,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (hasApiKey) "Encrypted key stored on device" else "No API key configured",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasApiKey) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text("Gemini API Key") },
                    singleLine = true,
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        Row {
                            IconButton(onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clipText = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
                                if (!clipText.isNullOrBlank()) {
                                    apiKeyInput = clipText.trim()
                                }
                            }) {
                                Icon(Icons.Outlined.ContentPaste, contentDescription = "Paste API key")
                            }
                            IconButton(onClick = { showApiKey = !showApiKey }) {
                                Icon(
                                    imageVector = if (showApiKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showApiKey) "Hide key" else "Show key"
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gemini_key_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (apiKeyInput.isBlank()) {
                                Toast.makeText(context, "Enter a Gemini API key first", Toast.LENGTH_SHORT).show()
                            } else {
                                onSaveApiKey(apiKeyInput)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_key_btn")
                    ) {
                        Text("Save")
                    }
                    OutlinedButton(
                        onClick = { onTestApiKey(apiKeyInput) },
                        enabled = !isTestingKey,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("test_key_btn")
                    ) {
                        if (isTestingKey) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Test Key")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            apiKeyInput = ""
                            onRemoveApiKey()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("remove_key_btn")
                    ) {
                        Text("Remove")
                    }
                }

                if (!keyTestMessage.isNullOrBlank()) {
                    Text(
                        text = keyTestMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Data & Export
        item(key = "settings_data") {
            SettingsSectionCard(title = "Library Data & Backup") {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val txt = onExportFavorites()
                            if (txt.isBlank()) {
                                Toast.makeText(context, "No favorites to export yet", Toast.LENGTH_SHORT).show()
                            } else {
                                ShareAndClipboardHelper.sharePlainText(
                                    context,
                                    "MR DEVIL Poetry Favorites",
                                    txt
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_favorites_btn")
                ) {
                    Icon(Icons.Outlined.IosShare, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export Favorites as Text")
                }

                OutlinedButton(
                    onClick = {
                        if (isExportingJson) return@OutlinedButton
                        isExportingJson = true
                        scope.launch {
                            runCatching {
                                val file = onExportLibraryJson()
                                ShareAndClipboardHelper.shareExportedFile(
                                    context = context,
                                    file = file,
                                    mimeType = "application/json",
                                    title = "Export poetry.json"
                                )
                            }.onFailure { err ->
                                Toast.makeText(context, "Export failed: ${err.message}", Toast.LENGTH_SHORT).show()
                            }
                            isExportingJson = false
                        }
                    },
                    enabled = !isExportingJson,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_library_json_btn")
                ) {
                    if (isExportingJson) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Exporting poetry.json...")
                    } else {
                        Icon(Icons.Outlined.DataObject, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export library as poetry.json")
                    }
                }

                OutlinedButton(
                    onClick = { showClearCacheDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clear_cache_btn")
                ) {
                    Icon(
                        Icons.Outlined.DeleteSweep,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Clear Synced Cache & Restore Defaults", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        // About, Community Rules & Privacy
        item(key = "settings_about_privacy") {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAbout)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("open_about_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("About MR DEVIL Poetry", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Developed by MR DEVIL",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenCommunityRules)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("open_rules_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Community Rules & Terms", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Guidelines, daily limits & moderation policy",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenPrivacyPolicy)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("open_privacy_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.Policy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Privacy Policy", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Offline storage & encrypted API key details",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item(key = "settings_footer") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Developed by MR DEVIL",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "© MR DEVIL. All rights reserved.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = preferences.notificationHour,
            initialMinute = preferences.notificationMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Daily Poetry Time") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                Button(
                    onClick = {
                        onChangeDailyNotification(true, timeState.hour, timeState.minute)
                        showTimePicker = false
                        Toast.makeText(
                            context,
                            "Scheduled for ${String.format(Locale.US, "%02d:%02d", timeState.hour, timeState.minute)}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showClearCacheDialog) {
        AlertDialog(
            onDismissRequest = { showClearCacheDialog = false },
            title = { Text("Clear Synced Cache?") },
            text = {
                Text("This clears remote cached poems and restores the bundled offline archive. Your Favorites and custom shayari remain untouched.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearCacheDialog = false
                        onClearCache()
                        Toast.makeText(context, "Cache cleared and offline archive restored", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCacheDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}
