package com.example.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.StatFs
import java.io.File

object NetworkMonitor {
    fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}

object StorageHelper {
    private const val MIN_REQUIRED_BYTES = 80L * 1024L * 1024L // 80 MB safety threshold

    fun getVideosDir(context: Context): File =
        File(context.filesDir, "videos").apply { if (!exists()) mkdirs() }

    fun getThumbnailsDir(context: Context): File =
        File(context.filesDir, "media/thumbnails").apply { if (!exists()) mkdirs() }

    fun getMediaCacheDir(context: Context): File =
        File(context.filesDir, "media").apply { if (!exists()) mkdirs() }

    fun getAvailableBytes(context: Context): Long {
        val stat = StatFs(context.filesDir.absolutePath)
        return stat.availableBytes
    }

    fun hasEnoughStorage(context: Context): Boolean =
        getAvailableBytes(context) >= MIN_REQUIRED_BYTES

    fun getStudioUsedBytes(context: Context): Long {
        return directorySize(getVideosDir(context)) + directorySize(getMediaCacheDir(context))
    }

    private fun directorySize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun formatSize(bytes: Long): String {
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format("%.2f GB", gb)
            mb >= 1.0 -> String.format("%.1f MB", mb)
            kb >= 1.0 -> String.format("%.0f KB", kb)
            else -> "$bytes B"
        }
    }
}
