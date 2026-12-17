package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object StudioNotificationHelper {
    const val CHANNEL_ID = "islamic_studio_automation"

    private const val ID_FIRST_COMPLETED = 1001
    private const val ID_SECOND_COMPLETED = 1002
    private const val ID_FAILED = 1003
    private const val ID_AI_UNAVAILABLE = 1004
    private const val ID_INSUFFICIENT_CONTENT = 1005

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.channel_automation_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.channel_automation_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun notifyFirstVideoCompleted(context: Context, title: String) {
        postNotification(
            context = context,
            id = ID_FIRST_COMPLETED,
            title = "আজকের ১ম ভিডিও সম্পন্ন হয়েছে",
            body = "“$title” সফলভাবে রেন্ডার ও সংরক্ষণ করা হয়েছে।"
        )
    }

    fun notifySecondVideoCompleted(context: Context, title: String) {
        postNotification(
            context = context,
            id = ID_SECOND_COMPLETED,
            title = "আজকের ২য় ভিডিও সম্পন্ন হয়েছে (২/২)",
            body = "“$title” তৈরি হয়েছে। আজকের দৈনিক লক্ষ্য পূর্ণ!"
        )
    }

    fun notifyGenerationFailed(context: Context, reasonBn: String) {
        postNotification(
            context = context,
            id = ID_FAILED,
            title = "ভিডিও তৈরি ব্যর্থ হয়েছে",
            body = reasonBn
        )
    }

    fun notifyAiUnavailable(context: Context, detailBn: String) {
        postNotification(
            context = context,
            id = ID_AI_UNAVAILABLE,
            title = "AI সংযোগ অনুপলব্ধ",
            body = detailBn
        )
    }

    fun notifyInsufficientContent(context: Context, detailBn: String) {
        postNotification(
            context = context,
            id = ID_INSUFFICIENT_CONTENT,
            title = "পর্যাপ্ত ইসলামিক কনটেন্ট নেই",
            body = detailBn
        )
    }

    private fun postNotification(context: Context, id: Int, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(id, notification)
    }
}
