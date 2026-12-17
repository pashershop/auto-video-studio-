package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.database.IslamicContentEntity
import com.example.models.SourceType
import com.example.models.VerificationStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.AmiriArabicFamily
import com.example.ui.theme.NotoSansBengaliFamily

@Composable
fun LibraryScreen(
    contents: List<IslamicContentEntity>,
    isGeneratingDrafts: Boolean,
    aiEnabled: Boolean,
    onSaveContent: (IslamicContentEntity) -> Unit,
    onDeleteContent: (IslamicContentEntity) -> Unit,
    onApproveDraft: (Long) -> Unit,
    onGenerateAiDrafts: () -> Unit,
    onRenderWithContent: (IslamicContentEntity) -> Unit,
    onResetUsedFlags: () -> Unit,
    onExportLibraryUri: (android.net.Uri) -> Unit,
    onImportLibraryUri: (android.net.Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }
    var editingItem by remember { mutableStateOf<IslamicContentEntity?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(onExportLibraryUri) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(onImportLibraryUri) }

    val filtered = remember(contents, searchQuery, selectedFilter) {
        contents.filter { item ->
            val matchesFilter = when (selectedFilter) {
                "PENDING" -> !item.isApprovedForRender
                "QURAN" -> item.sourceType == SourceType.QURAN.name
                "HADITH" -> item.sourceType == SourceType.HADITH.name
                "DUA" -> item.sourceType == SourceType.DUA.name
                "REMINDER" -> item.sourceType == SourceType.REMINDER.name || item.sourceType == SourceType.AI_UNVERIFIED_REMINDER.name
                else -> true
            }
            val matchesQuery = searchQuery.isBlank() ||
                item.title.contains(searchQuery, ignoreCase = true) ||
                item.bengaliText.contains(searchQuery, ignoreCase = true) ||
                item.category.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioSectionHeader(
                title = "ইসলামিক টেক্সট লাইব্রেরি",
                subtitle = "যাচাইকৃত কুরআন, হাদীস, দুআ ও AI রিমাইন্ডার",
                trailing = {
                    IconButton(onClick = onResetUsedFlags) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "ব্যবহৃত স্ট্যাটাস রিসেট"
                        )
                    }
                }
            )
        }

        // Action Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        editingItem = IslamicContentEntity(
                            category = "দৈনিক আমল",
                            title = "",
                            bengaliText = "",
                            sourceType = SourceType.REMINDER.name,
                            verificationStatus = VerificationStatus.VERIFIED.name,
                            contentHash = ""
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("add_content_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("নতুন লেখা", maxLines = 1)
                }

                OutlinedButton(
                    onClick = onGenerateAiDrafts,
                    enabled = aiEnabled && !isGeneratingDrafts,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("generate_ai_drafts_button")
                ) {
                    if (isGeneratingDrafts) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("AI খসড়া", maxLines = 1)
                }
            }
        }

        // Import / Export Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json")) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ইমপোর্ট JSON", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { exportLauncher.launch("islamic_library_backup.json") },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("এক্সপোর্ট JSON", maxLines = 1)
                }
            }
        }

        // Search
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("শিরোনাম বা লেখা খুঁজুন") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Filter Chips
        item {
            val pendingCount = contents.count { !it.isApprovedForRender }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val chips = listOf(
                    "ALL" to "সব (${contents.size})",
                    "PENDING" to "অনুমোদন বাকি ($pendingCount)",
                    "QURAN" to "কুরআন",
                    "HADITH" to "হাদীস",
                    "DUA" to "দুআ",
                    "REMINDER" to "রিমাইন্ডার"
                )
                items(chips) { (key, label) ->
                    FilterChip(
                        selected = selectedFilter == key,
                        onClick = { selectedFilter = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.LibraryBooks,
                    title = "কোনো কনটেন্ট পাওয়া যায়নি",
                    subtitle = "ফিল্টার পরিবর্তন করুন অথবা “নতুন লেখা” বোতাম থেকে যাচাইকৃত ইসলামিক কনটেন্ট যোগ করুন।"
                )
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                ContentLibraryCard(
                    item = item,
                    onApprove = { onApproveDraft(item.id) },
                    onEdit = { editingItem = item },
                    onDelete = { onDeleteContent(item) },
                    onRenderNow = { onRenderWithContent(item) }
                )
            }
        }
    }

    editingItem?.let { current ->
        ContentEditorDialog(
            initial = current,
            onDismiss = { editingItem = null },
            onSave = { updated ->
                onSaveContent(updated)
                editingItem = null
            }
        )
    }
}

@Composable
private fun ContentLibraryCard(
    item: IslamicContentEntity,
    onApprove: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRenderNow: () -> Unit
) {
    val isVerified = item.verificationStatus == VerificationStatus.VERIFIED.name && !item.isAiGenerated

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            1.dp,
            if (!item.isApprovedForRender) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    label = if (isVerified) "যাচাইকৃত সূত্র" else "অযাচাইকৃত রিমাইন্ডার",
                    containerColor = if (isVerified) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (isVerified) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    icon = if (isVerified) Icons.Filled.Verified else Icons.Filled.WarningAmber
                )
                StatusPill(
                    label = if (item.isUsed) "ব্যবহৃত (${item.usedCount})" else "অব্যবহৃত",
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (item.arabicText.isNotBlank()) {
                Text(
                    text = item.arabicText,
                    fontFamily = AmiriArabicFamily,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = item.bengaliText,
                fontFamily = NotoSansBengaliFamily,
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = "সূত্র: ${item.formattedReference()}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!item.isApprovedForRender) {
                    Button(
                        onClick = onApprove,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("অনুমোদন করুন")
                    }
                } else {
                    TextButton(
                        onClick = onRenderNow,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Filled.MovieCreation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ভিডিও বানান")
                    }
                }

                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.cd_edit_item)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.cd_delete_item),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContentEditorDialog(
    initial: IslamicContentEntity,
    onDismiss: () -> Unit,
    onSave: (IslamicContentEntity) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var category by remember { mutableStateOf(initial.category) }
    var arabic by remember { mutableStateOf(initial.arabicText) }
    var bengali by remember { mutableStateOf(initial.bengaliText) }
    var english by remember { mutableStateOf(initial.englishTranslation) }
    var sourceType by remember {
        mutableStateOf(
            runCatching { SourceType.valueOf(initial.sourceType) }.getOrDefault(SourceType.REMINDER)
        )
    }
    var surahName by remember { mutableStateOf(initial.surahName) }
    var verseNumber by remember { mutableStateOf(initial.verseNumber) }
    var hadithCollection by remember { mutableStateOf(initial.hadithCollection) }
    var hadithReference by remember { mutableStateOf(initial.hadithReference) }
    var isVerified by remember {
        mutableStateOf(initial.verificationStatus == VerificationStatus.VERIFIED.name && !initial.isAiGenerated)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initial.id == 0L) "নতুন ইসলামিক কনটেন্ট" else "কনটেন্ট সম্পাদনা")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("উৎসের ধরন", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(SourceType.QURAN, SourceType.HADITH, SourceType.DUA, SourceType.REMINDER).forEach { st ->
                        FilterChip(
                            selected = sourceType == st,
                            onClick = { sourceType = st },
                            label = { Text(st.labelBn) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("শিরোনাম") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("ক্যাটাগরি") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = arabic,
                    onValueChange = { arabic = it },
                    label = { Text("আরবি টেক্সট (ঐচ্ছিক)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bengali,
                    onValueChange = { bengali = it },
                    label = { Text("বাংলা টেক্সট *") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = english,
                    onValueChange = { english = it },
                    label = { Text("ইংরেজি অনুবাদ (ঐচ্ছিক)") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (sourceType == SourceType.QURAN) {
                    OutlinedTextField(
                        value = surahName,
                        onValueChange = { surahName = it },
                        label = { Text("সূরার নাম *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = verseNumber,
                        onValueChange = { verseNumber = it },
                        label = { Text("আয়াত নম্বর *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (sourceType == SourceType.HADITH || sourceType == SourceType.DUA) {
                    OutlinedTextField(
                        value = hadithCollection,
                        onValueChange = { hadithCollection = it },
                        label = { Text("হাদীস গ্রন্থ (যেমন: সহীহ বুখারী)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = hadithReference,
                        onValueChange = { hadithReference = it },
                        label = { Text("হাদীস নম্বর / সূত্র") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = isVerified,
                        onCheckedChange = { isVerified = it }
                    )
                    Text(
                        text = "আমি মূল নির্ভরযোগ্য সূত্র থেকে এই তথ্য যাচাই করেছি",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = bengali.isNotBlank(),
                onClick = {
                    val status = if (isVerified) {
                        VerificationStatus.VERIFIED.name
                    } else {
                        VerificationStatus.UNVERIFIED_GENERAL_REMINDER.name
                    }
                    onSave(
                        initial.copy(
                            title = title.ifBlank { "ইসলামিক বার্তা" },
                            category = category.ifBlank { "ইসলামিক রিমাইন্ডার" },
                            arabicText = arabic.trim(),
                            bengaliText = bengali.trim(),
                            englishTranslation = english.trim(),
                            sourceType = sourceType.name,
                            surahName = surahName.trim(),
                            verseNumber = verseNumber.trim(),
                            hadithCollection = hadithCollection.trim(),
                            hadithReference = hadithReference.trim(),
                            verificationStatus = status,
                            isApprovedForRender = true,
                            isAiGenerated = false
                        )
                    )
                }
            ) {
                Text("সংরক্ষণ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
