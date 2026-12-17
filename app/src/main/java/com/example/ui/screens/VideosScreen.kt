package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.database.GeneratedVideoEntity
import com.example.storage.MediaExportManager
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioSectionHeader
import com.example.utils.DateTimeUtils
import com.example.utils.StorageHelper
import java.io.File

@Composable
fun VideosScreen(
    videos: List<GeneratedVideoEntity>,
    onPlayVideo: (GeneratedVideoEntity) -> Unit,
    onExportToGallery: (GeneratedVideoEntity) -> Unit,
    onRegenerate: (GeneratedVideoEntity) -> Unit,
    onDelete: (GeneratedVideoEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var dateFilter by remember { mutableStateOf("ALL") }
    var categoryFilter by remember { mutableStateOf("ALL") }

    val todayKey = remember { DateTimeUtils.todayDateKey() }
    val categories = remember(videos) {
        listOf("ALL") + videos.map { it.category }.distinct()
    }

    val filtered = remember(videos, dateFilter, categoryFilter, todayKey) {
        videos.filter { video ->
            val matchDate = when (dateFilter) {
                "TODAY" -> video.dateKey == todayKey
                "EARLIER" -> video.dateKey != todayKey
                else -> true
            }
            val matchCat = categoryFilter == "ALL" || video.category == categoryFilter
            matchDate && matchCat
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioSectionHeader(
                title = "তৈরিকৃত ভিডিও লাইব্রেরি",
                subtitle = "মোট ${videos.size}টি MP4 ভিডিও"
            )
        }

        // Date Filter
        item {
            val dateOptions = listOf("ALL" to "সব তারিখ", "TODAY" to "আজকের", "EARLIER" to "আগের দিন")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(dateOptions) { (key, label) ->
                    FilterChip(
                        selected = dateFilter == key,
                        onClick = { dateFilter = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        // Category Filter
        if (categories.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = categoryFilter == cat,
                            onClick = { categoryFilter = cat },
                            label = { Text(if (cat == "ALL") "সব ক্যাটাগরি" else cat) }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Movie,
                    title = "কোনো ভিডিও নেই",
                    subtitle = "হোম স্ক্রিন থেকে “এখনই তৈরি” চাপুন অথবা দৈনিক অটোমেশন চালু করুন।"
                )
            }
        } else {
            items(filtered, key = { it.id }) { video ->
                VideoHistoryCard(
                    video = video,
                    onPlay = { onPlayVideo(video) },
                    onShare = {
                        val intent = MediaExportManager.createShareIntent(
                            context,
                            File(video.filePath),
                            video.title
                        )
                        if (intent != null) {
                            context.startActivity(Intent.createChooser(intent, "ভিডিও শেয়ার করুন"))
                        }
                    },
                    onExportGallery = { onExportToGallery(video) },
                    onRegenerate = { onRegenerate(video) },
                    onDelete = { onDelete(video) }
                )
            }
        }
    }
}

@Composable
private fun VideoHistoryCard(
    video: GeneratedVideoEntity,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onExportGallery: () -> Unit,
    onRegenerate: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 9:16 Thumbnail
            Box(
                modifier = Modifier
                    .width(74.dp)
                    .aspectRatio(9f / 16f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(onClick = onPlay)
            ) {
                if (video.thumbnailPath.isNotBlank() && File(video.thumbnailPath).exists()) {
                    AsyncImage(
                        model = File(video.thumbnailPath),
                        contentDescription = video.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_video),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = video.contentOriginLabel,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (video.mediaStoreUri.isNotBlank()) {
                        StatusPill(
                            label = "গ্যালারি সেভড",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${DateTimeUtils.formatDateTime(video.createdAt)} • ${video.category}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${video.width}×${video.height} • ${video.durationSeconds}s • ${StorageHelper.formatSize(video.fileSizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Accessible 48dp action icon row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start
                ) {
                    IconButton(onClick = onPlay) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_video),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onExportGallery) {
                        Icon(
                            imageVector = Icons.Filled.SaveAlt,
                            contentDescription = stringResource(R.string.cd_export_video)
                        )
                    }
                    IconButton(onClick = onShare) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.cd_share_video)
                        )
                    }
                    IconButton(onClick = onRegenerate) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.cd_regenerate_video)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.cd_delete_video),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
