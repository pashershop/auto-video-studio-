package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.models.AiProviderType
import com.example.models.ContentSourceMode
import com.example.models.FontOption
import com.example.models.VideoQuality
import com.example.settings.StudioSettingsState
import com.example.ui.components.StudioSectionHeader
import com.example.utils.DateTimeUtils
import com.example.utils.StorageHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: StudioSettingsState,
    isTestingAi: Boolean,
    onToggleAutomation: (Boolean) -> Unit,
    onUpdateScheduleTimes: (Int, Int, Int, Int) -> Unit,
    onUpdateSourceMode: (ContentSourceMode) -> Unit,
    onUpdateAllowRepetition: (Boolean) -> Unit,
    onUpdateRequireAiApproval: (Boolean) -> Unit,
    onUpdateDuration: (Int) -> Unit,
    onUpdateQuality: (VideoQuality) -> Unit,
    onUpdateFonts: (String, String) -> Unit,
    onUpdateMusicUri: (String) -> Unit,
    onSaveAiConfig: (Boolean, AiProviderType, String, String, String, String) -> Unit,
    onTestAiConnection: () -> Unit,
    onUpdateNotifications: (Boolean) -> Unit,
    onUpdateDarkMode: (Boolean) -> Unit,
    onExportBackupUri: (android.net.Uri) -> Unit,
    onImportBackupUri: (android.net.Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var aiEnabled by remember(settings.aiEnabled) { mutableStateOf(settings.aiEnabled) }
    var aiProvider by remember(settings.aiProvider) { mutableStateOf(settings.aiProvider) }
    var aiApiKey by remember(settings.aiApiKey) { mutableStateOf(settings.aiApiKey) }
    var aiBaseUrl by remember(settings.aiBaseUrl) { mutableStateOf(settings.aiBaseUrl) }
    var aiModelName by remember(settings.aiModelName) { mutableStateOf(settings.aiModelName) }
    var aiTopicFocus by remember(settings.aiTopicFocus) { mutableStateOf(settings.aiTopicFocus) }
    var showApiKey by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onUpdateNotifications(granted)
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onUpdateMusicUri(uri.toString())
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(onExportBackupUri) }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(onImportBackupUri) }

    val freeSpaceText = remember(settings.lastGenerationTimeMillis) {
        StorageHelper.formatSize(StorageHelper.getAvailableBytes(context))
    }
    val usedSpaceText = remember(settings.lastGenerationTimeMillis) {
        StorageHelper.formatSize(StorageHelper.getStudioUsedBytes(context))
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StudioSectionHeader(
                title = "সেটিংস ও অটোমেশন",
                subtitle = "সময়সূচি, কনটেন্ট উৎস, কোয়ালিটি ও AI কনফিগারেশন"
            )
        }

        // 1. Daily Automation Schedule
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("দৈনিক অটোমেশন", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "প্রতিদিন ২টি ভিডিও স্বয়ংক্রিয়ভাবে তৈরি হবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.automationEnabled,
                            onCheckedChange = onToggleAutomation,
                            modifier = Modifier.testTag("settings_automation_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m ->
                                        onUpdateScheduleTimes(h, m, settings.secondTimeHour, settings.secondTimeMinute)
                                    },
                                    settings.firstTimeHour,
                                    settings.firstTimeMinute,
                                    false
                                ).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("১ম: ${DateTimeUtils.formatTime12h(settings.firstTimeHour, settings.firstTimeMinute)}")
                        }

                        OutlinedButton(
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m ->
                                        onUpdateScheduleTimes(settings.firstTimeHour, settings.firstTimeMinute, h, m)
                                    },
                                    settings.secondTimeHour,
                                    settings.secondTimeMinute,
                                    false
                                ).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("২য়: ${DateTimeUtils.formatTime12h(settings.secondTimeHour, settings.secondTimeMinute)}")
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BatteryAlert,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "নোট: Android ব্যাটারি সেভিং ও Doze মোডের কারণে নির্দিষ্ট সময়ের কয়েক মিনিট আগে-পরে কাজ শুরু হতে পারে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 2. Content Source & Accuracy Rules
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("কনটেন্ট উৎস মোড", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ContentSourceMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.contentSourceMode == mode,
                                onClick = { onUpdateSourceMode(mode) },
                                label = { Text(mode.labelBn) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("সব লেখা শেষ হলে পুনরাবৃত্তি", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "বন্ধ থাকলে লাইব্রেরি শেষ হলে অপেক্ষা করবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.allowRepetition,
                            onCheckedChange = onUpdateAllowRepetition
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AI কনটেন্ট রেন্ডারের আগে অনুমোদন", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "ধর্মীয় নির্ভুলতা বজায় রাখতে চালু রাখা সুপারিশকৃত",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.requireAiApproval,
                            onCheckedChange = onUpdateRequireAiApproval
                        )
                    }
                }
            }
        }

        // 3. Video Quality, Duration, Fonts & Music
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("ভিডিও কোয়ালিটি ও ফন্ট", style = MaterialTheme.typography.titleMedium)

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VideoQuality.entries.forEach { q ->
                            FilterChip(
                                selected = settings.videoQuality == q,
                                onClick = { onUpdateQuality(q) },
                                label = { Text(q.labelBn) }
                            )
                        }
                    }

                    Text(
                        "ডিফল্ট ভিডিও সময়কাল: ${settings.videoDurationSeconds} সেকেন্ড",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = settings.videoDurationSeconds.toFloat(),
                        onValueChange = { onUpdateDuration(it.toInt()) },
                        valueRange = 6f..30f
                    )

                    Text("ডিফল্ট আরবি ফন্ট", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(FontOption.AMIRI, FontOption.NOTO_NASKH_ARABIC).forEach { opt ->
                            FilterChip(
                                selected = settings.arabicFontKey == opt.key,
                                onClick = { onUpdateFonts(settings.bengaliFontKey, opt.key) },
                                label = { Text(opt.displayName) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(if (settings.backgroundMusicUri.isBlank()) "ব্যাকগ্রাউন্ড অডিও যোগ" else "অডিও পরিবর্তন")
                        }
                        if (settings.backgroundMusicUri.isNotBlank()) {
                            OutlinedButton(
                                onClick = { onUpdateMusicUri("") },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("মুছুন")
                            }
                        }
                    }
                }
            }
        }

        // 4. Optional AI Configuration
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ঐচ্ছিক AI কনটেন্ট জেনারেটর", style = MaterialTheme.typography.titleMedium)
                            Text(
                                settings.aiConnectionStatusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Switch(
                            checked = aiEnabled,
                            onCheckedChange = { aiEnabled = it }
                        )
                    }

                    // Explicit APK Key Security Warning
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "নিরাপত্তা সতর্কতা: কোনো ব্যক্তিগত API কী সরাসরি অ্যাপ/APK-এর ভেতর সংরক্ষণ করা সম্পূর্ণ নিরাপদ নয়, কারণ APK ডিকম্পাইল বা ডিভাইস মেমোরি বিশ্লেষণের ঝুঁকি থাকে। শুধুমাত্র নিজস্ব সীমিত কোটার কী ব্যবহার করুন এবং APK অন্যদের সাথে শেয়ার করবেন না।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiProviderType.entries.forEach { p ->
                            FilterChip(
                                selected = aiProvider == p,
                                onClick = {
                                    aiProvider = p
                                    aiBaseUrl = p.defaultBaseUrl
                                    aiModelName = p.defaultModel
                                },
                                label = { Text(p.label) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = aiApiKey,
                        onValueChange = { aiApiKey = it },
                        label = { Text("ব্যক্তিগত API কী (ব্যবহারকারী কর্তৃক প্রদত্ত)") },
                        singleLine = true,
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showApiKey = !showApiKey }) {
                                Icon(
                                    imageVector = if (showApiKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Toggle API key visibility"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = aiBaseUrl,
                        onValueChange = { aiBaseUrl = it },
                        label = { Text("API বেস URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = aiModelName,
                        onValueChange = { aiModelName = it },
                        label = { Text("মডেল নাম") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = aiTopicFocus,
                        onValueChange = { aiTopicFocus = it },
                        label = { Text("ইসলামিক আলোচ্য বিষয়") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onSaveAiConfig(aiEnabled, aiProvider, aiApiKey, aiBaseUrl, aiModelName, aiTopicFocus)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("সেভ করুন")
                        }
                        OutlinedButton(
                            onClick = {
                                onSaveAiConfig(aiEnabled, aiProvider, aiApiKey, aiBaseUrl, aiModelName, aiTopicFocus)
                                onTestAiConnection()
                            },
                            enabled = !isTestingAi,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            if (isTestingAi) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                            } else {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text("কানেকশন টেস্ট")
                        }
                    }
                }
            }
        }

        // 5. Notifications, Theme, Storage & Backup
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("থিম, নোটিফিকেশন ও স্টোরেজ", style = MaterialTheme.typography.titleMedium)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ডার্ক থিম (ডিফল্ট)", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.darkMode,
                            onCheckedChange = onUpdateDarkMode
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("নোটিফিকেশন সতর্কতা", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onUpdateNotifications(enabled)
                                }
                            }
                        )
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        OutlinedButton(
                            onClick = {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("নোটিফিকেশন অনুমতি যাচাই")
                        }
                    }

                    Text(
                        text = "স্টুডিও ব্যবহৃত স্টোরেজ: $usedSpaceText • খালি জায়গা: $freeSpaceText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { exportBackupLauncher.launch("islamic_studio_full_backup.json") },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ব্যাকআপ সেভ")
                        }
                        OutlinedButton(
                            onClick = { importBackupLauncher.launch(arrayOf("application/json")) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("রিস্টোর")
                        }
                    }
                }
            }
        }
    }
}
