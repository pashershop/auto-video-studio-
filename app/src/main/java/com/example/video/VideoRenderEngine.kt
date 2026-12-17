package com.example.video

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import com.example.database.IslamicContentEntity
import com.example.database.VideoTemplateEntity
import com.example.models.SourceType
import com.example.models.VerificationStatus
import com.example.models.VideoQuality
import com.example.utils.StorageHelper
import com.example.utils.StudioError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

sealed class VideoRenderOutcome {
    data class Success(
        val outputFile: File,
        val thumbnailFile: File,
        val width: Int,
        val height: Int,
        val durationSeconds: Int,
        val fileSizeBytes: Long
    ) : VideoRenderOutcome()

    data class Failure(val error: StudioError) : VideoRenderOutcome()
}

class VideoRenderEngine(private val context: Context) {

    suspend fun renderVideo(
        template: VideoTemplateEntity,
        content: IslamicContentEntity,
        quality: VideoQuality,
        durationSecondsOverride: Int? = null,
        musicUriOverride: String? = null,
        onProgress: ((Float) -> Unit)? = null
    ): VideoRenderOutcome = withContext(Dispatchers.Default) {
        if (!StorageHelper.hasEnoughStorage(context)) {
            return@withContext VideoRenderOutcome.Failure(StudioError.InsufficientStorage)
        }

        val width = quality.width
        val height = quality.height
        val fps = 30
        val durationSeconds = (durationSecondsOverride ?: template.durationSeconds).coerceIn(5, 30)
        val totalFrames = durationSeconds * fps
        val totalDurationMs = durationSeconds * 1000L

        val timestamp = System.currentTimeMillis()
        val videoDir = StorageHelper.getVideosDir(context)
        val thumbDir = StorageHelper.getThumbnailsDir(context)
        val tempVideoFile = File(videoDir, "tmp_vid_$timestamp.mp4")
        val finalFile = File(videoDir, "islamic_studio_$timestamp.mp4")
        val thumbFile = File(thumbDir, "thumb_$timestamp.jpg")

        val dynamicText = buildDynamicText(content)
        val drawer = VideoFrameDrawer(context, template, dynamicText, width, height)

        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var eglRenderer: EglSurfaceRenderer? = null
        var reusableBitmap: Bitmap? = null

        try {
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, quality.bitrate)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC).apply {
                configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            }

            val inputSurface = encoder.createInputSurface()
            eglRenderer = EglSurfaceRenderer(inputSurface, width, height)
            encoder.start()

            muxer = MediaMuxer(tempVideoFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var videoTrackIndex = -1
            var muxerStarted = false
            val bufferInfo = MediaCodec.BufferInfo()

            reusableBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(reusableBitmap)

            val midFrame = totalFrames / 2
            for (frameIdx in 0 until totalFrames) {
                val elapsedMs = (frameIdx * 1000L) / fps
                val ptsNs = frameIdx * (1_000_000_000L / fps)

                drawer.drawFrame(canvas, elapsedMs, totalDurationMs)
                eglRenderer.renderBitmapFrame(reusableBitmap, ptsNs)

                if (frameIdx == midFrame) {
                    saveThumbnail(reusableBitmap, thumbFile)
                }

                val drained = drainEncoder(encoder, muxer, bufferInfo, videoTrackIndex, muxerStarted, endOfStream = false)
                videoTrackIndex = drained.first
                muxerStarted = drained.second

                if (frameIdx % 10 == 0) {
                    onProgress?.invoke(frameIdx.toFloat() / totalFrames.toFloat())
                }
            }

            encoder.signalEndOfInputStream()
            drainEncoder(encoder, muxer, bufferInfo, videoTrackIndex, muxerStarted, endOfStream = true)

            // Release encoder/muxer before optional audio remux
            eglRenderer.release()
            eglRenderer = null
            encoder.stop()
            encoder.release()
            encoder = null
            muxer.stop()
            muxer.release()
            muxer = null

            val musicUri = musicUriOverride?.takeIf { it.isNotBlank() } ?: template.musicUri
            val audioMuxed = if (musicUri.isNotBlank()) {
                AudioTrackHelper.muxOptionalAudio(
                    context = context,
                    videoOnlyFile = tempVideoFile,
                    musicUriString = musicUri,
                    targetDurationMs = totalDurationMs,
                    volume = template.musicVolume,
                    outputFinalFile = finalFile
                )
            } else {
                false
            }

            if (!audioMuxed) {
                if (!tempVideoFile.renameTo(finalFile)) {
                    tempVideoFile.copyTo(finalFile, overwrite = true)
                    tempVideoFile.delete()
                }
            } else {
                tempVideoFile.delete()
            }

            if (!finalFile.exists() || finalFile.length() < 1024L) {
                return@withContext VideoRenderOutcome.Failure(
                    StudioError.RenderingFailed("আউটপুট MP4 ফাইল সঠিকভাবে তৈরি হয়নি")
                )
            }

            onProgress?.invoke(1f)
            VideoRenderOutcome.Success(
                outputFile = finalFile,
                thumbnailFile = thumbFile,
                width = width,
                height = height,
                durationSeconds = durationSeconds,
                fileSizeBytes = finalFile.length()
            )
        } catch (e: Exception) {
            tempVideoFile.delete()
            finalFile.delete()
            VideoRenderOutcome.Failure(
                StudioError.RenderingFailed(e.localizedMessage ?: "অজানা এনকোডিং ত্রুটি")
            )
        } finally {
            reusableBitmap?.recycle()
            drawer.release()
            eglRenderer?.release()
            runCatching { encoder?.stop(); encoder?.release() }
            runCatching { muxer?.stop(); muxer?.release() }
        }
    }

    private fun drainEncoder(
        encoder: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        initialTrackIndex: Int,
        initialMuxerStarted: Boolean,
        endOfStream: Boolean
    ): Pair<Int, Boolean> {
        var trackIndex = initialTrackIndex
        var muxerStarted = initialMuxerStarted

        while (true) {
            val status = encoder.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000 else 0)
            when {
                status == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) break
                }
                status == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    check(!muxerStarted) { "Format changed twice" }
                    trackIndex = muxer.addTrack(encoder.outputFormat)
                    muxer.start()
                    muxerStarted = true
                }
                status >= 0 -> {
                    val encodedData = encoder.getOutputBuffer(status)
                    if (encodedData != null && bufferInfo.size > 0 &&
                        (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && muxerStarted
                    ) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                    }
                    val eos = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                    encoder.releaseOutputBuffer(status, false)
                    if (eos) break
                }
            }
        }
        return trackIndex to muxerStarted
    }

    private fun saveThumbnail(bitmap: Bitmap, thumbFile: File) {
        runCatching {
            val scaled = Bitmap.createScaledBitmap(bitmap, 360, 640, true)
            FileOutputStream(thumbFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            if (scaled !== bitmap) scaled.recycle()
        }
    }

    private fun buildDynamicText(content: IslamicContentEntity): DynamicVideoText {
        val type = runCatching { SourceType.valueOf(content.sourceType) }.getOrDefault(SourceType.REMINDER)
        val status = runCatching { VerificationStatus.valueOf(content.verificationStatus) }
            .getOrDefault(VerificationStatus.UNVERIFIED_GENERAL_REMINDER)

        val badge = when {
            type == SourceType.QURAN && status == VerificationStatus.VERIFIED -> "আল-কুরআন"
            type == SourceType.HADITH && status == VerificationStatus.VERIFIED -> "সহীহ হাদীস"
            type == SourceType.DUA -> "মাসনূন দুআ"
            content.isAiGenerated || status == VerificationStatus.UNVERIFIED_GENERAL_REMINDER -> "সাধারণ ইসলামিক রিমাইন্ডার"
            else -> content.category.ifBlank { "ইসলামিক বার্তা" }
        }

        return DynamicVideoText(
            title = content.title,
            arabicText = content.arabicText,
            bengaliText = content.bengaliText,
            englishText = content.englishTranslation,
            referenceText = content.formattedReference(),
            sourceBadge = badge
        )
    }
}
