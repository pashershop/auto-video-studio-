package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.database.GeneratedVideoEntity
import com.example.database.VideoTemplateEntity
import com.example.models.BackgroundMode
import com.example.models.FontOption
import com.example.models.TextAlignmentOption
import com.example.models.TextPositionOption
import com.example.ui.theme.AmiriArabicFamily
import com.example.ui.theme.NotoNaskhArabicFamily
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaFamily
import java.io.File

@Composable
fun StudioSectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    containerColor: Color,
    contentColor: Color,
    icon: ImageVector? = null
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MetricStatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

fun resolveComposeFontFamily(fontKey: String) = when (FontOption.fromKey(fontKey)) {
    FontOption.NOTO_SANS_BENGALI -> NotoSansBengaliFamily
    FontOption.AMIRI -> AmiriArabicFamily
    FontOption.NOTO_NASKH_ARABIC -> NotoNaskhArabicFamily
    FontOption.PLAYFAIR_DISPLAY -> PlayfairDisplayFamily
    FontOption.PLUS_JAKARTA_SANS -> PlusJakartaFamily
}

fun parseComposeColor(hex: String, fallback: Color): Color {
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
}

@Composable
fun TemplateLivePreviewCard(
    template: VideoTemplateEntity,
    previewFadeVisible: Boolean = true,
    modifier: Modifier = Modifier
) {
    val fadeAlpha by animateFloatAsState(
        targetValue = if (previewFadeVisible) 1f else 0.08f,
        animationSpec = tween(durationMillis = template.fadeInMs.coerceIn(200, 1500)),
        label = "template_fade_preview"
    )

    val bgMode = runCatching { BackgroundMode.valueOf(template.backgroundMode) }
        .getOrDefault(BackgroundMode.PRESET_IMAGE)
    val bgColor = parseComposeColor(template.backgroundColorHex, Color(0xFF121318))
    val textColor = parseComposeColor(template.textColorHex, Color(0xFFF5F2EB))
    val accentColor = parseComposeColor(template.accentColorHex, Color(0xFFD4AF37))

    val alignment = when (
        runCatching { TextAlignmentOption.valueOf(template.textAlignment) }.getOrDefault(TextAlignmentOption.CENTER)
    ) {
        TextAlignmentOption.CENTER -> TextAlign.Center
        TextAlignmentOption.START -> TextAlign.Start
        TextAlignmentOption.END -> TextAlign.End
    }

    val colAlign = when (alignment) {
        TextAlign.Start -> Alignment.Start
        TextAlign.End -> Alignment.End
        else -> Alignment.CenterHorizontally
    }

    val verticalArrangement = when (
        runCatching { TextPositionOption.valueOf(template.textPosition) }.getOrDefault(TextPositionOption.CENTER)
    ) {
        TextPositionOption.TOP -> Arrangement.Top
        TextPositionOption.CENTER -> Arrangement.Center
        TextPositionOption.BOTTOM -> Arrangement.Bottom
    }

    Box(
        modifier = modifier
            .aspectRatio(9f / 16f)
            .clip(RoundedCornerShape(18.dp))
            .border(1.5.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .background(bgColor)
    ) {
        when (bgMode) {
            BackgroundMode.PRESET_IMAGE -> {
                val resId = when (template.presetBackgroundKey) {
                    "emerald_night" -> R.drawable.img_bg_emerald_night
                    "warm_parchment" -> R.drawable.img_bg_warm_parchment
                    else -> R.drawable.img_bg_obsidian_arch
                }
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = "Template background preview",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            BackgroundMode.CUSTOM_IMAGE -> {
                if (template.backgroundUri.isNotBlank()) {
                    AsyncImage(
                        model = Uri.parse(template.backgroundUri),
                        contentDescription = "Custom template background",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            BackgroundMode.CUSTOM_VIDEO, BackgroundMode.SOLID_COLOR -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(bgColor, bgColor.copy(alpha = 0.72f))
                            )
                        )
                )
            }
        }

        // Scrim overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = template.overlayDimAlpha.coerceIn(0f, 0.75f)))
        )

        // Subtle inner golden frame
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
                .border(0.75.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
        )

        // Dynamic Typography Preview
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 26.dp)
                .alpha(fadeAlpha),
            horizontalAlignment = colAlign,
            verticalArrangement = verticalArrangement
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = accentColor.copy(alpha = 0.16f),
                border = BorderStroke(0.75.dp, accentColor.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = "আল-কুরআন",
                        fontSize = 8.sp,
                        fontFamily = NotoSansBengaliFamily,
                        color = accentColor
                    )
                }
            }

            if (template.sampleTitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = template.sampleTitle,
                    fontSize = 10.sp,
                    fontFamily = resolveComposeFontFamily(template.bengaliFontKey),
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    textAlign = alignment
                )
            }

            if (template.sampleArabicText.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = template.sampleArabicText,
                    fontSize = (template.arabicFontSizeSp * 0.44f).sp,
                    lineHeight = (template.arabicFontSizeSp * 0.62f).sp,
                    fontFamily = resolveComposeFontFamily(template.arabicFontKey),
                    color = textColor,
                    textAlign = alignment
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = template.sampleBengaliText,
                fontSize = (template.bengaliFontSizeSp * 0.44f).sp,
                lineHeight = (template.bengaliFontSizeSp * 0.60f).sp,
                fontFamily = resolveComposeFontFamily(template.bengaliFontKey),
                color = textColor,
                textAlign = alignment
            )

            if (template.sampleEnglishText.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = template.sampleEnglishText,
                    fontSize = 8.5.sp,
                    lineHeight = 12.sp,
                    fontFamily = PlusJakartaFamily,
                    color = textColor.copy(alpha = 0.82f),
                    textAlign = alignment
                )
            }

            if (template.sampleReference.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(
                    modifier = Modifier.width(38.dp),
                    thickness = 1.dp,
                    color = accentColor.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = template.sampleReference,
                    fontSize = 8.5.sp,
                    fontFamily = resolveComposeFontFamily(template.bengaliFontKey),
                    color = accentColor,
                    textAlign = alignment
                )
            }
        }
    }
}

@Composable
fun VideoPreviewDialog(
    video: GeneratedVideoEntity,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val player = remember(video.filePath) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.fromFile(File(video.filePath))))
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(player) {
        onDispose {
            player.release()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(vertical = 24.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = video.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${video.width}×${video.height} • ${video.durationSeconds}s",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close preview"
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                this.player = player
                                useController = true
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
