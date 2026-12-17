package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.database.VideoTemplateEntity
import com.example.models.BackgroundMode
import com.example.models.FontOption
import com.example.models.TextAlignmentOption
import com.example.models.TextPositionOption
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.TemplateLivePreviewCard
import com.example.ui.components.parseComposeColor
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TemplatesScreen(
    templates: List<VideoTemplateEntity>,
    onSaveTemplate: (VideoTemplateEntity, Boolean) -> Unit,
    onSetDefaultTemplate: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val initialTemplate = templates.firstOrNull { it.isDefault } ?: templates.firstOrNull()
        ?: VideoTemplateEntity(name = "Obsidian Gold Arch", isDefault = true)

    var draft by remember(initialTemplate.id) { mutableStateOf(initialTemplate) }
    var fadePreviewActive by remember { mutableStateOf(true) }

    LaunchedEffect(fadePreviewActive) {
        if (!fadePreviewActive) {
            delay(500)
            fadePreviewActive = true
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            draft = draft.copy(
                backgroundMode = BackgroundMode.CUSTOM_IMAGE.name,
                backgroundUri = uri.toString()
            )
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            draft = draft.copy(
                backgroundMode = BackgroundMode.CUSTOM_VIDEO.name,
                backgroundUri = uri.toString()
            )
        }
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
            draft = draft.copy(musicUri = uri.toString())
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StudioSectionHeader(
                title = "টেমপ্লেট স্টুডিও",
                subtitle = "একবার ডিজাইন করুন—প্রতিদিন সব ভিডিওতে স্বয়ংক্রিয়ভাবে ব্যবহৃত হবে"
            )
        }

        // Saved Templates Switcher
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(templates, key = { it.id }) { tpl ->
                    FilterChip(
                        selected = draft.id == tpl.id,
                        onClick = { draft = tpl },
                        label = {
                            Text(if (tpl.isDefault) "${tpl.name} ★" else tpl.name)
                        }
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = {
                            draft = draft.copy(
                                id = 0L,
                                name = "নতুন টেমপ্লেট ${templates.size + 1}",
                                isDefault = false
                            )
                        },
                        label = { Text("নতুন") },
                        leadingIcon = {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                }
            }
        }

        // Live 9:16 Preview
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TemplateLivePreviewCard(
                    template = draft,
                    previewFadeVisible = fadePreviewActive,
                    modifier = Modifier.widthIn(max = 210.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { fadePreviewActive = false },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Filled.Animation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("অ্যানিমেশন দেখুন")
                    }
                    if (draft.id > 0 && !draft.isDefault) {
                        OutlinedButton(
                            onClick = { onSetDefaultTemplate(draft.id) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ডিফল্ট করুন")
                        }
                    }
                }
            }
        }

        // Template Name & Background Section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("১. ব্যাকগ্রাউন্ড ও নাম", style = MaterialTheme.typography.titleMedium)

                    OutlinedTextField(
                        value = draft.name,
                        onValueChange = { draft = draft.copy(name = it) },
                        label = { Text("টেমপ্লেটের নাম") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("ব্যাকগ্রাউন্ড ধরন", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "obsidian_arch" to "অবসিডিয়ান গোল্ড",
                            "emerald_night" to "এমেরাল্ড নাইট",
                            "warm_parchment" to "উষ্ণ পার্চমেন্ট"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = draft.backgroundMode == BackgroundMode.PRESET_IMAGE.name &&
                                    draft.presetBackgroundKey == key,
                                onClick = {
                                    draft = draft.copy(
                                        backgroundMode = BackgroundMode.PRESET_IMAGE.name,
                                        presetBackgroundKey = key
                                    )
                                },
                                label = { Text(label) }
                            )
                        }
                        FilterChip(
                            selected = draft.backgroundMode == BackgroundMode.SOLID_COLOR.name,
                            onClick = {
                                draft = draft.copy(backgroundMode = BackgroundMode.SOLID_COLOR.name)
                            },
                            label = { Text("সলিড রঙ") }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("গ্যালারি ছবি", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ভিডিও ব্যাকগ্রাউন্ড", maxLines = 1)
                        }
                    }

                    if (draft.backgroundMode == BackgroundMode.SOLID_COLOR.name) {
                        Text("ব্যাকগ্রাউন্ড রঙ", style = MaterialTheme.typography.labelMedium)
                        ColorSwatchRow(
                            hexList = listOf("#121318", "#0D1A17", "#1A1423", "#231914", "#F4EFE4"),
                            selectedHex = draft.backgroundColorHex,
                            onSelect = { draft = draft.copy(backgroundColorHex = it) }
                        )
                    }

                    Text(
                        text = "স্ক্রিন ডার্কনেস (টেক্সট স্পষ্টতার জন্য): ${(draft.overlayDimAlpha * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = draft.overlayDimAlpha,
                        onValueChange = { draft = draft.copy(overlayDimAlpha = it) },
                        valueRange = 0f..0.7f
                    )
                }
            }
        }

        // Sample Preview Text Section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("২. প্রিভিউ নমুনা লেখা (রেন্ডারে স্বয়ংক্রিয়ভাবে বদলাবে)", style = MaterialTheme.typography.titleMedium)

                    OutlinedTextField(
                        value = draft.sampleTitle,
                        onValueChange = { draft = draft.copy(sampleTitle = it) },
                        label = { Text("মূল শিরোনাম") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.sampleArabicText,
                        onValueChange = { draft = draft.copy(sampleArabicText = it) },
                        label = { Text("আরবি লেখা") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.sampleBengaliText,
                        onValueChange = { draft = draft.copy(sampleBengaliText = it) },
                        label = { Text("বাংলা লেখা") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.sampleEnglishText,
                        onValueChange = { draft = draft.copy(sampleEnglishText = it) },
                        label = { Text("ইংরেজি অনুবাদ (ঐচ্ছিক)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.sampleReference,
                        onValueChange = { draft = draft.copy(sampleReference = it) },
                        label = { Text("সূত্র / রেফারেন্স") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Typography, Alignment, Position, Colors
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("৩. ফন্ট, অবস্থান ও রঙ", style = MaterialTheme.typography.titleMedium)

                    Text("বাংলা ফন্ট", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(FontOption.NOTO_SANS_BENGALI, FontOption.PLUS_JAKARTA_SANS).forEach { opt ->
                            FilterChip(
                                selected = draft.bengaliFontKey == opt.key,
                                onClick = { draft = draft.copy(bengaliFontKey = opt.key) },
                                label = { Text(opt.displayName) }
                            )
                        }
                    }

                    Text("আরবি ফন্ট", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(FontOption.AMIRI, FontOption.NOTO_NASKH_ARABIC).forEach { opt ->
                            FilterChip(
                                selected = draft.arabicFontKey == opt.key,
                                onClick = { draft = draft.copy(arabicFontKey = opt.key) },
                                label = { Text(opt.displayName) }
                            )
                        }
                    }

                    Text("বাংলা সাইজ: ${draft.bengaliFontSizeSp.toInt()}sp", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = draft.bengaliFontSizeSp,
                        onValueChange = { draft = draft.copy(bengaliFontSizeSp = it) },
                        valueRange = 18f..36f
                    )

                    Text("আরবি সাইজ: ${draft.arabicFontSizeSp.toInt()}sp", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = draft.arabicFontSizeSp,
                        onValueChange = { draft = draft.copy(arabicFontSizeSp = it) },
                        valueRange = 22f..44f
                    )

                    Text("টেক্সট অ্যালাইনমেন্ট", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextAlignmentOption.entries.forEach { align ->
                            FilterChip(
                                selected = draft.textAlignment == align.name,
                                onClick = { draft = draft.copy(textAlignment = align.name) },
                                label = { Text(align.labelBn) }
                            )
                        }
                    }

                    Text("টেক্সট অবস্থান", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextPositionOption.entries.forEach { pos ->
                            FilterChip(
                                selected = draft.textPosition == pos.name,
                                onClick = { draft = draft.copy(textPosition = pos.name) },
                                label = { Text(pos.labelBn) }
                            )
                        }
                    }

                    Text("মূল টেক্সট রঙ", style = MaterialTheme.typography.labelMedium)
                    ColorSwatchRow(
                        hexList = listOf("#F5F2EB", "#FFFFFF", "#F3DE95", "#1A1B1E"),
                        selectedHex = draft.textColorHex,
                        onSelect = { draft = draft.copy(textColorHex = it) }
                    )

                    Text("গোল্ড অ্যাকসেন্ট রঙ", style = MaterialTheme.typography.labelMedium)
                    ColorSwatchRow(
                        hexList = listOf("#D4AF37", "#E6C667", "#9A7414", "#4DB697"),
                        selectedHex = draft.accentColorHex,
                        onSelect = { draft = draft.copy(accentColorHex = it) }
                    )
                }
            }
        }

        // Audio & Duration & Animation
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("৪. অডিও, সময় ও অ্যানিমেশন", style = MaterialTheme.typography.titleMedium)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (draft.musicUri.isBlank()) "মিউজিক যোগ (ঐচ্ছিক)" else "মিউজিক বদলান")
                        }
                        if (draft.musicUri.isNotBlank()) {
                            OutlinedButton(
                                onClick = { draft = draft.copy(musicUri = "") },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("সরান")
                            }
                        }
                    }

                    Text("ভিডিও সময়কাল: ${draft.durationSeconds} সেকেন্ড", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = draft.durationSeconds.toFloat(),
                        onValueChange = { draft = draft.copy(durationSeconds = it.toInt()) },
                        valueRange = 6f..30f
                    )

                    Text("ফেইড-ইন / ফেইড-আউট: ${draft.fadeInMs} ms", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = draft.fadeInMs.toFloat(),
                        onValueChange = {
                            val v = it.toInt()
                            draft = draft.copy(fadeInMs = v, fadeOutMs = v)
                        },
                        valueRange = 300f..1800f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSaveTemplate(draft, false) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_template_button")
                        ) {
                            Text("সংরক্ষণ")
                        }
                        Button(
                            onClick = { onSaveTemplate(draft, true) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_default_template_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ডিফল্ট সেভ")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    hexList: List<String>,
    selectedHex: String,
    onSelect: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        hexList.forEach { hex ->
            val color = parseComposeColor(hex, Color.Black)
            val isSelected = selectedHex.equals(hex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSizeSafe()
                    .clickable { onSelect(hex) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                )
            }
        }
    }
}

private fun Modifier.minimumInteractiveComponentSizeSafe(): Modifier = this.size(48.dp)
