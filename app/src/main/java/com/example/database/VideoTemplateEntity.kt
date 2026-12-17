package com.example.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.models.BackgroundMode
import com.example.models.FontOption
import com.example.models.TextAlignmentOption
import com.example.models.TextPositionOption

@Entity(tableName = "video_templates")
data class VideoTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val isDefault: Boolean = false,
    val backgroundMode: String = BackgroundMode.PRESET_IMAGE.name,
    val presetBackgroundKey: String = "obsidian_arch",
    val backgroundUri: String = "",
    val backgroundColorHex: String = "#121318",
    val sampleArabicText: String = "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا",
    val sampleBengaliText: String = "নিশ্চয়ই কষ্টের সাথেই রয়েছে স্বস্তি।",
    val sampleEnglishText: String = "Indeed, with hardship comes ease.",
    val sampleTitle: String = "দৈনিক কুরআন বার্তা",
    val sampleReference: String = "সূরা আল-ইনশিরাহ • আয়াত ৫",
    val bengaliFontKey: String = FontOption.NOTO_SANS_BENGALI.key,
    val arabicFontKey: String = FontOption.AMIRI.key,
    val bengaliFontSizeSp: Float = 26f,
    val arabicFontSizeSp: Float = 32f,
    val textAlignment: String = TextAlignmentOption.CENTER.name,
    val textPosition: String = TextPositionOption.CENTER.name,
    val textColorHex: String = "#F5F2EB",
    val accentColorHex: String = "#D4AF37",
    val overlayDimAlpha: Float = 0.25f,
    val musicUri: String = "",
    val musicVolume: Float = 0.35f,
    val fadeInMs: Int = 900,
    val fadeOutMs: Int = 900,
    val durationSeconds: Int = 12,
    val updatedAt: Long = System.currentTimeMillis()
)
