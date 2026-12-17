package com.example.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.models.SourceType
import com.example.models.VerificationStatus

@Entity(
    tableName = "islamic_contents",
    indices = [Index(value = ["contentHash"]), Index(value = ["sourceType", "isUsed"])]
)
data class IslamicContentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: String,
    val title: String,
    val arabicText: String = "",
    val bengaliText: String,
    val englishTranslation: String = "",
    val sourceType: String = SourceType.REMINDER.name,
    val surahName: String = "",
    val verseNumber: String = "",
    val hadithCollection: String = "",
    val hadithReference: String = "",
    val verificationStatus: String = VerificationStatus.VERIFIED.name,
    val isUsed: Boolean = false,
    val usedCount: Int = 0,
    val lastUsedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val isAiGenerated: Boolean = false,
    val isApprovedForRender: Boolean = true,
    val contentHash: String
) {
    fun formattedReference(): String {
        val type = runCatching { SourceType.valueOf(sourceType) }.getOrDefault(SourceType.REMINDER)
        val status = runCatching { VerificationStatus.valueOf(verificationStatus) }
            .getOrDefault(VerificationStatus.UNVERIFIED_GENERAL_REMINDER)

        return when {
            type == SourceType.QURAN && status == VerificationStatus.VERIFIED && surahName.isNotBlank() -> {
                if (verseNumber.isNotBlank()) "সূরা $surahName • আয়াত $verseNumber" else "সূরা $surahName"
            }
            type == SourceType.HADITH && status == VerificationStatus.VERIFIED && hadithCollection.isNotBlank() -> {
                if (hadithReference.isNotBlank()) "$hadithCollection • $hadithReference" else hadithCollection
            }
            type == SourceType.DUA && hadithReference.isNotBlank() -> hadithReference
            status == VerificationStatus.UNVERIFIED_GENERAL_REMINDER || type == SourceType.AI_UNVERIFIED_REMINDER -> {
                "সাধারণ ইসলামিক রিমাইন্ডার (অযাচাইকৃত AI খসড়া)"
            }
            else -> category
        }
    }
}
