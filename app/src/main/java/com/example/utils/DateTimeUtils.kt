package com.example.utils

import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateTimeUtils {

    fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(Date(nowMillis))
    }

    fun formatDateTime(millis: Long): String {
        if (millis <= 0L) return "এখনো তৈরি হয়নি"
        val formatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        return formatter.format(Date(millis))
    }

    fun formatDateShort(millis: Long): String {
        if (millis <= 0L) return "-"
        val formatter = SimpleDateFormat("dd MMM", Locale.getDefault())
        return formatter.format(Date(millis))
    }

    fun formatTime12h(hour24: Int, minute: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour24)
            set(Calendar.MINUTE, minute)
        }
        val formatter = SimpleDateFormat("hh:mm a", Locale.US)
        return formatter.format(cal.time)
    }

    fun computeNextScheduleMillis(
        firstHour: Int,
        firstMinute: Int,
        secondHour: Int,
        secondMinute: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<Long, String> {
        val now = Calendar.getInstance().apply { timeInMillis = nowMillis }

        val slot1Today = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, firstHour)
            set(Calendar.MINUTE, firstMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val slot2Today = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, secondHour)
            set(Calendar.MINUTE, secondMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val candidates = mutableListOf<Pair<Long, String>>()
        if (slot1Today.after(now)) {
            candidates.add(slot1Today.timeInMillis to "আজ ${formatTime12h(firstHour, firstMinute)}")
        } else {
            val slot1Tomorrow = (slot1Today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
            candidates.add(slot1Tomorrow.timeInMillis to "আগামীকাল ${formatTime12h(firstHour, firstMinute)}")
        }

        if (slot2Today.after(now)) {
            candidates.add(slot2Today.timeInMillis to "আজ ${formatTime12h(secondHour, secondMinute)}")
        } else {
            val slot2Tomorrow = (slot2Today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
            candidates.add(slot2Tomorrow.timeInMillis to "আগামীকাল ${formatTime12h(secondHour, secondMinute)}")
        }

        return candidates.minBy { it.first }
    }

    fun sha256(input: String): String {
        val normalized = input.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
