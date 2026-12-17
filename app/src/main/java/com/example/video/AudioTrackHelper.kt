package com.example.video

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.min

/**
 * Optional AAC audio helper that extracts, trims/loops to exact video duration,
 * transcodes to AAC if needed, and fast-remuxes with the encoded H.264 MP4 track.
 */
object AudioTrackHelper {

    fun muxOptionalAudio(
        context: Context,
        videoOnlyFile: File,
        musicUriString: String,
        targetDurationMs: Long,
        volume: Float,
        outputFinalFile: File
    ): Boolean {
        if (musicUriString.isBlank()) return false
        val uri = runCatching { Uri.parse(musicUriString) }.getOrNull() ?: return false

        val tempAudioFile = File(videoOnlyFile.parentFile, "tmp_audio_${System.currentTimeMillis()}.m4a")
        return try {
            val transcodeOk = transcodeAudioToAac(context, uri, targetDurationMs, volume, tempAudioFile)
            if (!transcodeOk || !tempAudioFile.exists() || tempAudioFile.length() == 0L) {
                return false
            }
            remuxVideoAndAudio(videoOnlyFile, tempAudioFile, outputFinalFile)
        } catch (_: Exception) {
            false
        } finally {
            tempAudioFile.delete()
        }
    }

    private fun transcodeAudioToAac(
        context: Context,
        uri: Uri,
        targetDurationMs: Long,
        volume: Float,
        outputAacFile: File
    ): Boolean {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null

        return try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var inputFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    inputFormat = fmt
                    break
                }
            }
            if (audioTrackIndex == -1 || inputFormat == null) return false

            extractor.selectTrack(audioTrackIndex)
            val inputMime = inputFormat.getString(MediaFormat.KEY_MIME) ?: return false
            val sampleRate = if (inputFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else 44100
            val channelCount = if (inputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 2)
            } else 2

            // Fast passthrough if source is already AAC
            if (inputMime == MediaFormat.MIMETYPE_AUDIO_AAC) {
                return passthroughAac(extractor, inputFormat, targetDurationMs, outputAacFile)
            }

            decoder = MediaCodec.createDecoderByType(inputMime).apply {
                configure(inputFormat, null, null, 0)
                start()
            }

            val outFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channelCount).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }
            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                configure(outFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }

            muxer = MediaMuxer(outputAacFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var muxerTrackIndex = -1
            var muxerStarted = false

            val decInfo = MediaCodec.BufferInfo()
            val encInfo = MediaCodec.BufferInfo()
            val targetDurationUs = targetDurationMs * 1000L
            var ptsOffsetUs = 0L
            var lastDecPtsUs = 0L
            var done = false
            val clampedVol = volume.coerceIn(0.05f, 1.0f)

            while (!done) {
                // Feed decoder
                val decInIdx = decoder.dequeueInputBuffer(5_000)
                if (decInIdx >= 0) {
                    val buf = decoder.getInputBuffer(decInIdx)!!
                    val size = extractor.readSampleData(buf, 0)
                    if (size < 0) {
                        // Loop if duration not reached yet
                        if (lastDecPtsUs < targetDurationUs) {
                            ptsOffsetUs = lastDecPtsUs + 23_000L
                            extractor.seekTo(0, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                            val retrySize = extractor.readSampleData(buf, 0)
                            if (retrySize > 0) {
                                val sampleTime = ptsOffsetUs + extractor.sampleTime
                                decoder.queueInputBuffer(decInIdx, 0, retrySize, sampleTime, 0)
                                extractor.advance()
                            } else {
                                decoder.queueInputBuffer(decInIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            }
                        } else {
                            decoder.queueInputBuffer(decInIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        }
                    } else {
                        val sampleTime = ptsOffsetUs + extractor.sampleTime
                        lastDecPtsUs = sampleTime
                        if (sampleTime >= targetDurationUs) {
                            decoder.queueInputBuffer(decInIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        } else {
                            decoder.queueInputBuffer(decInIdx, 0, size, sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                // Drain decoder -> feed encoder
                val decOutIdx = decoder.dequeueOutputBuffer(decInfo, 5_000)
                if (decOutIdx >= 0) {
                    val decBuf = decoder.getOutputBuffer(decOutIdx)
                    if (decBuf != null && decInfo.size > 0) {
                        val encInIdx = encoder.dequeueInputBuffer(10_000)
                        if (encInIdx >= 0) {
                            val encBuf = encoder.getInputBuffer(encInIdx)!!
                            encBuf.clear()
                            val copyBytes = min(decInfo.size, encBuf.remaining())
                            decBuf.position(decInfo.offset)
                            decBuf.limit(decInfo.offset + copyBytes)
                            // Apply gentle volume scaling on 16-bit PCM
                            val shortCount = copyBytes / 2
                            val fadeStartUs = (targetDurationUs - 1_200_000L).coerceAtLeast(0L)
                            val fadeFactor = if (decInfo.presentationTimeUs > fadeStartUs) {
                                ((targetDurationUs - decInfo.presentationTimeUs).toFloat() / 1_200_000f).coerceIn(0f, 1f)
                            } else 1f
                            val gain = clampedVol * fadeFactor
                            for (s in 0 until shortCount) {
                                val sample = decBuf.short
                                val scaled = (sample * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                                encBuf.putShort(scaled)
                            }
                            encoder.queueInputBuffer(encInIdx, 0, shortCount * 2, decInfo.presentationTimeUs, 0)
                        }
                    }
                    val isEos = (decInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                    decoder.releaseOutputBuffer(decOutIdx, false)
                    if (isEos) {
                        val encInIdx = encoder.dequeueInputBuffer(10_000)
                        if (encInIdx >= 0) {
                            encoder.queueInputBuffer(encInIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        }
                    }
                }

                // Drain encoder -> muxer
                while (true) {
                    val encOutIdx = encoder.dequeueOutputBuffer(encInfo, 5_000)
                    when {
                        encOutIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                muxerTrackIndex = muxer.addTrack(encoder.outputFormat)
                                muxer.start()
                                muxerStarted = true
                            }
                        }
                        encOutIdx >= 0 -> {
                            val outBuf = encoder.getOutputBuffer(encOutIdx)
                            if (outBuf != null && encInfo.size > 0 && (encInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && muxerStarted) {
                                outBuf.position(encInfo.offset)
                                outBuf.limit(encInfo.offset + encInfo.size)
                                muxer.writeSampleData(muxerTrackIndex, outBuf, encInfo)
                            }
                            val eos = (encInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                            encoder.releaseOutputBuffer(encOutIdx, false)
                            if (eos) {
                                done = true
                                break
                            }
                        }
                        else -> break
                    }
                }
            }
            muxerStarted
        } catch (_: Exception) {
            false
        } finally {
            runCatching { extractor.release() }
            runCatching { decoder?.stop(); decoder?.release() }
            runCatching { encoder?.stop(); encoder?.release() }
            runCatching { muxer?.stop(); muxer?.release() }
        }
    }

    private fun passthroughAac(
        extractor: MediaExtractor,
        inputFormat: MediaFormat,
        targetDurationMs: Long,
        outputAacFile: File
    ): Boolean {
        val muxer = MediaMuxer(outputAacFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        return try {
            val trackIdx = muxer.addTrack(inputFormat)
            muxer.start()
            val buf = ByteBuffer.allocate(64 * 1024)
            val info = MediaCodec.BufferInfo()
            val maxUs = targetDurationMs * 1000L
            while (true) {
                val size = extractor.readSampleData(buf, 0)
                if (size < 0) break
                val pts = extractor.sampleTime
                if (pts > maxUs) break
                info.set(0, size, pts, extractor.sampleFlags)
                muxer.writeSampleData(trackIdx, buf, info)
                extractor.advance()
            }
            true
        } catch (_: Exception) {
            false
        } finally {
            runCatching { muxer.stop(); muxer.release() }
        }
    }

    private fun remuxVideoAndAudio(videoFile: File, audioFile: File, finalFile: File): Boolean {
        val videoEx = MediaExtractor()
        val audioEx = MediaExtractor()
        val muxer = MediaMuxer(finalFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        return try {
            videoEx.setDataSource(videoFile.absolutePath)
            audioEx.setDataSource(audioFile.absolutePath)

            videoEx.selectTrack(0)
            audioEx.selectTrack(0)

            val vOutTrack = muxer.addTrack(videoEx.getTrackFormat(0))
            val aOutTrack = muxer.addTrack(audioEx.getTrackFormat(0))
            muxer.start()

            val buffer = ByteBuffer.allocate(512 * 1024)
            val info = MediaCodec.BufferInfo()

            while (true) {
                val sz = videoEx.readSampleData(buffer, 0)
                if (sz < 0) break
                info.set(0, sz, videoEx.sampleTime, videoEx.sampleFlags)
                muxer.writeSampleData(vOutTrack, buffer, info)
                videoEx.advance()
            }

            while (true) {
                val sz = audioEx.readSampleData(buffer, 0)
                if (sz < 0) break
                info.set(0, sz, audioEx.sampleTime, audioEx.sampleFlags)
                muxer.writeSampleData(aOutTrack, buffer, info)
                audioEx.advance()
            }
            true
        } catch (_: Exception) {
            false
        } finally {
            runCatching { videoEx.release() }
            runCatching { audioEx.release() }
            runCatching { muxer.stop(); muxer.release() }
        }
    }
}
