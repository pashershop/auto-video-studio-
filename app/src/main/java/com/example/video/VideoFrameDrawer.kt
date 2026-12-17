package com.example.video

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.R
import com.example.database.VideoTemplateEntity
import com.example.models.BackgroundMode
import com.example.models.TextAlignmentOption
import com.example.models.TextPositionOption
import kotlin.math.max
import kotlin.math.min

data class DynamicVideoText(
    val title: String,
    val arabicText: String,
    val bengaliText: String,
    val englishText: String,
    val referenceText: String,
    val sourceBadge: String
)

/**
 * Low-RAM Canvas frame drawer. Decodes background once and draws animated typography
 * onto a single reusable Bitmap per render session.
 */
class VideoFrameDrawer(
    private val context: Context,
    private val template: VideoTemplateEntity,
    private val dynamicText: DynamicVideoText,
    private val width: Int,
    private val height: Int
) {
    private val scale = width / 1080f
    private val bengaliTf = FontResolver.resolveTypeface(context, template.bengaliFontKey).first
    private val arabicTf = FontResolver.resolveTypeface(context, template.arabicFontKey).first
    private val uiTf = FontResolver.resolveTypeface(context, "PLUS_JAKARTA_SANS").first

    private val bgColor = parseColorSafe(template.backgroundColorHex, 0xFF121318.toInt())
    private val textColor = parseColorSafe(template.textColorHex, 0xFFF5F2EB.toInt())
    private val accentColor = parseColorSafe(template.accentColorHex, 0xFFD4AF37.toInt())

    private val staticBgBitmap: Bitmap? = loadStaticBackground()
    private val videoRetriever: MediaMetadataRetriever? = initVideoRetriever()
    private var lastVideoSampleTimeMs: Long = -1000L
    private var cachedVideoFrame: Bitmap? = null

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val scrimPaint = Paint()
    private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        strokeWidth = 3f * scale
    }
    private val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val badgeStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f * scale
    }

    private val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = bengaliTf
        textSize = 36f * scale
        color = accentColor
        isFakeBoldText = true
    }
    private val arabicPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = arabicTf
        textSize = (template.arabicFontSizeSp * 2.15f) * scale
        color = textColor
    }
    private val bengaliPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = bengaliTf
        textSize = (template.bengaliFontSizeSp * 2.1f) * scale
        color = textColor
    }
    private val englishPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = uiTf
        textSize = 32f * scale
        color = textColor
    }
    private val refPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = bengaliTf
        textSize = 30f * scale
        color = accentColor
    }
    private val watermarkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = uiTf
        textSize = 24f * scale
        color = textColor
        textAlign = Paint.Align.CENTER
    }

    private val layoutWidth = (width * 0.82f).toInt()
    private val alignment: Layout.Alignment = when (
        runCatching { TextAlignmentOption.valueOf(template.textAlignment) }.getOrDefault(TextAlignmentOption.CENTER)
    ) {
        TextAlignmentOption.CENTER -> Layout.Alignment.ALIGN_CENTER
        TextAlignmentOption.START -> Layout.Alignment.ALIGN_NORMAL
        TextAlignmentOption.END -> Layout.Alignment.ALIGN_OPPOSITE
    }

    private val titleLayout = buildLayout(dynamicText.title, titlePaint, layoutWidth, alignment, 1.18f)
    private val arabicLayout = if (dynamicText.arabicText.isNotBlank()) {
        buildLayout(dynamicText.arabicText, arabicPaint, layoutWidth, alignment, 1.35f)
    } else null
    private val bengaliLayout = buildLayout(dynamicText.bengaliText, bengaliPaint, layoutWidth, alignment, 1.32f)
    private val englishLayout = if (dynamicText.englishText.isNotBlank()) {
        buildLayout(dynamicText.englishText, englishPaint, layoutWidth, alignment, 1.25f)
    } else null
    private val refLayout = if (dynamicText.referenceText.isNotBlank()) {
        buildLayout(dynamicText.referenceText, refPaint, layoutWidth, alignment, 1.2f)
    } else null

    fun drawFrame(canvas: Canvas, elapsedMs: Long, totalDurationMs: Long) {
        // 1. Background layer
        drawBackground(canvas, elapsedMs)

        // 2. Scrim overlay for text legibility
        val dimAlpha = (template.overlayDimAlpha.coerceIn(0f, 0.75f) * 255).toInt()
        if (dimAlpha > 0) {
            scrimPaint.color = Color.argb(dimAlpha, 8, 9, 12)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrimPaint)
        }

        // 3. Subtle luxury border line
        val inset = 44f * scale
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f * scale
            color = Color.argb(75, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        }
        canvas.drawRoundRect(
            RectF(inset, inset, width - inset, height - inset),
            28f * scale,
            28f * scale,
            borderPaint
        )

        // 4. Compute fade-in / fade-out alpha + gentle upward slide
        val fadeIn = template.fadeInMs.coerceAtLeast(100).toFloat()
        val fadeOut = template.fadeOutMs.coerceAtLeast(100).toFloat()
        val fadeAlpha = when {
            elapsedMs < fadeIn -> (elapsedMs / fadeIn).coerceIn(0f, 1f)
            elapsedMs > totalDurationMs - fadeOut -> ((totalDurationMs - elapsedMs) / fadeOut).coerceIn(0f, 1f)
            else -> 1f
        }
        val alphaInt = (fadeAlpha * 255).toInt().coerceIn(0, 255)
        val driftY = if (elapsedMs < fadeIn) (1f - fadeAlpha) * (24f * scale) else 0f

        titlePaint.alpha = alphaInt
        arabicPaint.alpha = alphaInt
        bengaliPaint.alpha = alphaInt
        englishPaint.alpha = (alphaInt * 0.85f).toInt()
        refPaint.alpha = alphaInt
        dividerPaint.alpha = (alphaInt * 0.7f).toInt()
        watermarkPaint.alpha = (alphaInt * 0.5f).toInt()

        // 5. Measure total content block height for clean vertical positioning
        val gapLarge = 38f * scale
        val gapMed = 26f * scale
        val badgeHeight = if (dynamicText.sourceBadge.isNotBlank()) 52f * scale else 0f

        val totalBlockHeight =
            (if (badgeHeight > 0f) badgeHeight + gapMed else 0f) +
                (if (dynamicText.title.isNotBlank()) titleLayout.height + gapMed else 0f) +
                (arabicLayout?.let { it.height + gapLarge } ?: 0f) +
                bengaliLayout.height +
                (englishLayout?.let { gapMed + it.height } ?: 0f) +
                (refLayout?.let { gapLarge + 18f * scale + it.height } ?: 0f)

        val position = runCatching { TextPositionOption.valueOf(template.textPosition) }
            .getOrDefault(TextPositionOption.CENTER)
        var currentY = when (position) {
            TextPositionOption.TOP -> height * 0.16f
            TextPositionOption.CENTER -> ((height - totalBlockHeight) / 2f).coerceAtLeast(height * 0.12f)
            TextPositionOption.BOTTOM -> (height * 0.86f - totalBlockHeight).coerceAtLeast(height * 0.14f)
        } + driftY

        val startX = (width - layoutWidth) / 2f

        // 6. Draw Source Badge pill
        if (dynamicText.sourceBadge.isNotBlank()) {
            val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = bengaliTf
                textSize = 24f * scale
                color = accentColor
                alpha = alphaInt
            }
            val textW = badgeTextPaint.measureText(dynamicText.sourceBadge)
            val pillW = min(layoutWidth.toFloat(), textW + 52f * scale)
            val pillX = when (alignment) {
                Layout.Alignment.ALIGN_CENTER -> (width - pillW) / 2f
                Layout.Alignment.ALIGN_NORMAL -> startX
                Layout.Alignment.ALIGN_OPPOSITE -> startX + layoutWidth - pillW
            }
            badgeBgPaint.color = Color.argb((alphaInt * 0.14f).toInt(), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
            badgeStrokePaint.color = Color.argb((alphaInt * 0.55f).toInt(), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
            val pillRect = RectF(pillX, currentY, pillX + pillW, currentY + badgeHeight)
            canvas.drawRoundRect(pillRect, 26f * scale, 26f * scale, badgeBgPaint)
            canvas.drawRoundRect(pillRect, 26f * scale, 26f * scale, badgeStrokePaint)
            val textBaseline = currentY + (badgeHeight - (badgeTextPaint.descent() + badgeTextPaint.ascent())) / 2f
            canvas.drawText(dynamicText.sourceBadge, pillX + (pillW - textW) / 2f, textBaseline, badgeTextPaint)
            currentY += badgeHeight + gapMed
        }

        // 7. Title
        if (dynamicText.title.isNotBlank()) {
            drawLayout(canvas, titleLayout, startX, currentY)
            currentY += titleLayout.height + gapMed
        }

        // 8. Arabic
        arabicLayout?.let { layout ->
            drawLayout(canvas, layout, startX, currentY)
            currentY += layout.height + gapLarge
        }

        // 9. Bengali Main Message
        drawLayout(canvas, bengaliLayout, startX, currentY)
        currentY += bengaliLayout.height

        // 10. Optional English Translation
        englishLayout?.let { layout ->
            currentY += gapMed
            drawLayout(canvas, layout, startX, currentY)
            currentY += layout.height
        }

        // 11. Divider + Reference
        refLayout?.let { layout ->
            currentY += gapLarge
            val lineW = 140f * scale
            val lineStart = when (alignment) {
                Layout.Alignment.ALIGN_CENTER -> (width - lineW) / 2f
                Layout.Alignment.ALIGN_NORMAL -> startX
                Layout.Alignment.ALIGN_OPPOSITE -> startX + layoutWidth - lineW
            }
            canvas.drawLine(lineStart, currentY, lineStart + lineW, currentY, dividerPaint)
            currentY += 20f * scale
            drawLayout(canvas, layout, startX, currentY)
        }

        // 12. Subtle bottom studio label
        canvas.drawText("Islamic Auto Video Studio", width / 2f, height - 80f * scale, watermarkPaint)
    }

    private fun drawBackground(canvas: Canvas, elapsedMs: Long) {
        val mode = runCatching { BackgroundMode.valueOf(template.backgroundMode) }
            .getOrDefault(BackgroundMode.PRESET_IMAGE)

        val retriever = videoRetriever
        if (mode == BackgroundMode.CUSTOM_VIDEO && retriever != null) {
            if (elapsedMs - lastVideoSampleTimeMs >= 100L || cachedVideoFrame == null) {
                lastVideoSampleTimeMs = elapsedMs
                val frame = runCatching {
                    retriever.getFrameAtTime(
                        (elapsedMs % 15_000L) * 1000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                    )
                }.getOrNull()
                if (frame != null) {
                    val scaled = scaleCenterCrop(frame, width, height)
                    if (scaled !== frame) frame.recycle()
                    cachedVideoFrame?.recycle()
                    cachedVideoFrame = scaled
                }
            }
            cachedVideoFrame?.let {
                canvas.drawBitmap(it, 0f, 0f, bgPaint)
                return
            }
        }

        if (staticBgBitmap != null) {
            canvas.drawBitmap(staticBgBitmap, 0f, 0f, bgPaint)
            return
        }

        // Gradient solid fallback
        val shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            bgColor,
            darkenColor(bgColor, 0.72f),
            Shader.TileMode.CLAMP
        )
        val gradPaint = Paint().apply { this.shader = shader }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), gradPaint)
    }

    private fun loadStaticBackground(): Bitmap? {
        val mode = runCatching { BackgroundMode.valueOf(template.backgroundMode) }
            .getOrDefault(BackgroundMode.PRESET_IMAGE)

        if (mode == BackgroundMode.SOLID_COLOR || mode == BackgroundMode.CUSTOM_VIDEO) return null

        val rawBitmap = if (mode == BackgroundMode.CUSTOM_IMAGE && template.backgroundUri.isNotBlank()) {
            decodeSampledUri(Uri.parse(template.backgroundUri))
        } else {
            val resId = when (template.presetBackgroundKey) {
                "emerald_night" -> R.drawable.img_bg_emerald_night
                "warm_parchment" -> R.drawable.img_bg_warm_parchment
                else -> R.drawable.img_bg_obsidian_arch
            }
            decodeSampledResource(resId)
        } ?: return null

        val cropped = scaleCenterCrop(rawBitmap, width, height)
        if (cropped !== rawBitmap) rawBitmap.recycle()
        return cropped
    }

    private fun initVideoRetriever(): MediaMetadataRetriever? {
        val mode = runCatching { BackgroundMode.valueOf(template.backgroundMode) }
            .getOrDefault(BackgroundMode.PRESET_IMAGE)
        if (mode != BackgroundMode.CUSTOM_VIDEO || template.backgroundUri.isBlank()) return null

        return runCatching {
            MediaMetadataRetriever().apply {
                setDataSource(context, Uri.parse(template.backgroundUri))
            }
        }.getOrNull()
    }

    private fun decodeSampledResource(resId: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, opts)
        opts.inSampleSize = calculateInSampleSize(opts.outWidth, opts.outHeight, width, height)
        opts.inJustDecodeBounds = false
        return BitmapFactory.decodeResource(context.resources, resId, opts)
    }

    private fun decodeSampledUri(uri: Uri): Bitmap? = runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        opts.inSampleSize = calculateInSampleSize(opts.outWidth, opts.outHeight, width, height)
        opts.inJustDecodeBounds = false
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }.getOrNull()

    private fun calculateInSampleSize(srcW: Int, srcH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (srcH > reqH || srcW > reqW) {
            val halfH = srcH / 2
            val halfW = srcW / 2
            while (halfH / inSampleSize >= reqH && halfW / inSampleSize >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun scaleCenterCrop(src: Bitmap, targetW: Int, targetH: Int): Bitmap {
        if (src.width == targetW && src.height == targetH) return src
        val scaleFactor = max(targetW.toFloat() / src.width, targetH.toFloat() / src.height)
        val scaledW = (src.width * scaleFactor).toInt()
        val scaledH = (src.height * scaleFactor).toInt()
        val left = (targetW - scaledW) / 2
        val top = (targetH - scaledH) / 2
        val dest = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(dest)
        val srcRect = Rect(0, 0, src.width, src.height)
        val dstRect = Rect(left, top, left + scaledW, top + scaledH)
        canvas.drawBitmap(src, srcRect, dstRect, bgPaint)
        return dest
    }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        maxWidth: Int,
        align: Layout.Alignment,
        lineSpacingMult: Float
    ): StaticLayout {
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth)
            .setAlignment(align)
            .setLineSpacing(0f, lineSpacingMult)
            .setIncludePad(true)
            .build()
    }

    private fun drawLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun parseColorSafe(hex: String, fallback: Int): Int {
        return runCatching { Color.parseColor(hex) }.getOrDefault(fallback)
    }

    private fun darkenColor(color: Int, factor: Float): Int {
        return Color.rgb(
            (Color.red(color) * factor).toInt().coerceIn(0, 255),
            (Color.green(color) * factor).toInt().coerceIn(0, 255),
            (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        )
    }

    fun release() {
        staticBgBitmap?.recycle()
        cachedVideoFrame?.recycle()
        runCatching { videoRetriever?.release() }
    }
}
