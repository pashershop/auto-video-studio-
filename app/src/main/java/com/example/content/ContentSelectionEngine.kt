package com.example.content

import com.example.ai.AiContentGenerator
import com.example.ai.AiResult
import com.example.database.GeneratedVideoDao
import com.example.database.IslamicContentDao
import com.example.database.IslamicContentEntity
import com.example.models.ContentSourceMode
import com.example.models.ScheduleSlot
import com.example.models.SourceType
import com.example.models.VerificationStatus
import com.example.settings.StudioSettingsState
import com.example.utils.StudioError

sealed class ContentSelectionResult {
    data class Selected(
        val content: IslamicContentEntity,
        val fallbackNoticeBn: String? = null
    ) : ContentSelectionResult()

    data class Unavailable(val error: StudioError) : ContentSelectionResult()
}

class ContentSelectionEngine(
    private val contentDao: IslamicContentDao,
    private val videoDao: GeneratedVideoDao,
    private val aiGenerator: AiContentGenerator
) {

    /**
     * Enforces religious accuracy rules before rendering:
     * - Quran claims require VERIFIED status + non-blank Surah name & verse number.
     * - Hadith claims require VERIFIED status + non-blank collection & reference.
     * - AI or unverified items are always classified as UNVERIFIED_GENERAL_REMINDER.
     */
    fun validateReligiousAccuracy(item: IslamicContentEntity): IslamicContentEntity {
        val type = runCatching { SourceType.valueOf(item.sourceType) }.getOrDefault(SourceType.REMINDER)
        val status = runCatching { VerificationStatus.valueOf(item.verificationStatus) }
            .getOrDefault(VerificationStatus.UNVERIFIED_GENERAL_REMINDER)

        if (item.isAiGenerated) {
            return item.copy(
                sourceType = SourceType.AI_UNVERIFIED_REMINDER.name,
                verificationStatus = VerificationStatus.UNVERIFIED_GENERAL_REMINDER.name,
                surahName = "",
                verseNumber = "",
                hadithCollection = "",
                hadithReference = ""
            )
        }

        return when (type) {
            SourceType.QURAN -> {
                if (status == VerificationStatus.VERIFIED && item.surahName.isNotBlank() && item.verseNumber.isNotBlank()) {
                    item
                } else {
                    item.copy(
                        sourceType = SourceType.REMINDER.name,
                        verificationStatus = VerificationStatus.UNVERIFIED_GENERAL_REMINDER.name
                    )
                }
            }
            SourceType.HADITH -> {
                if (status == VerificationStatus.VERIFIED && item.hadithCollection.isNotBlank() && item.hadithReference.isNotBlank()) {
                    item
                } else {
                    item.copy(
                        sourceType = SourceType.REMINDER.name,
                        verificationStatus = VerificationStatus.UNVERIFIED_GENERAL_REMINDER.name
                    )
                }
            }
            else -> item
        }
    }

    suspend fun selectNextContentForSlot(
        settings: StudioSettingsState,
        dateKey: String,
        slot: ScheduleSlot
    ): ContentSelectionResult {
        val allApproved = contentDao.getAllApproved()
        val existingHashes = allApproved.map { it.contentHash }.toSet()

        return when (settings.contentSourceMode) {
            ContentSourceMode.LOCAL -> selectFromLocal(allApproved, dateKey, settings.allowRepetition)

            ContentSourceMode.AI -> {
                val aiResult = selectOrGenerateAi(settings, allApproved, existingHashes, dateKey)
                when (aiResult) {
                    is ContentSelectionResult.Selected -> aiResult
                    is ContentSelectionResult.Unavailable -> aiResult
                }
            }

            ContentSourceMode.BOTH -> {
                // Slot 1 prefers AI draft if available/configured; Slot 2 prefers Local verified item.
                // Both modes guarantee two different items on the same day and fall back gracefully.
                val preferAiFirst = slot == ScheduleSlot.SLOT_MORNING ||
                    (slot == ScheduleSlot.MANUAL && (System.currentTimeMillis() % 2L == 0L))

                if (preferAiFirst && settings.aiEnabled && settings.aiApiKey.isNotBlank()) {
                    val aiAttempt = selectOrGenerateAi(settings, allApproved, existingHashes, dateKey)
                    if (aiAttempt is ContentSelectionResult.Selected) {
                        return aiAttempt
                    }
                    val localFallback = selectFromLocal(allApproved, dateKey, settings.allowRepetition)
                    return when (localFallback) {
                        is ContentSelectionResult.Selected -> localFallback.copy(
                            fallbackNoticeBn = "AI অনুপলব্ধ থাকায় লোকাল লাইব্রেরি থেকে কনটেন্ট নেওয়া হয়েছে।"
                        )
                        is ContentSelectionResult.Unavailable -> aiAttempt
                    }
                } else {
                    val localFirst = selectFromLocal(allApproved, dateKey, settings.allowRepetition)
                    if (localFirst is ContentSelectionResult.Selected) {
                        return localFirst
                    }
                    if (settings.aiEnabled && settings.aiApiKey.isNotBlank()) {
                        return selectOrGenerateAi(settings, allApproved, existingHashes, dateKey)
                    }
                    return ContentSelectionResult.Unavailable(StudioError.EmptyLibrary)
                }
            }
        }
    }

    private suspend fun selectOrGenerateAi(
        settings: StudioSettingsState,
        allApproved: List<IslamicContentEntity>,
        existingHashes: Set<String>,
        dateKey: String
    ): ContentSelectionResult {
        // 1. Check already approved unused AI drafts not used today
        val approvedUnusedAi = allApproved.filter {
            it.isAiGenerated && !it.isUsed && !videoDao.wasHashUsedOnDate(dateKey, it.contentHash)
        }
        if (approvedUnusedAi.isNotEmpty()) {
            return ContentSelectionResult.Selected(validateReligiousAccuracy(approvedUnusedAi.first()))
        }

        // 2. If auto-approve is off, do not silently render unapproved AI drafts
        if (settings.requireAiApproval) {
            val pendingCount = contentDao.getPendingAiDrafts().size
            if (pendingCount > 0) {
                return ContentSelectionResult.Unavailable(
                    StudioError.Generic(
                        "AI খসড়া তৈরি আছে—রেন্ডার করার আগে টেক্সট লাইব্রেরি থেকে অনুমোদন করুন।",
                        "Pending AI drafts require user approval."
                    )
                )
            }
        }

        // 3. Try generating 2 fresh drafts via configured AI endpoint
        return when (val gen = aiGenerator.generateDailyDrafts(settings, existingHashes, count = 2)) {
            is AiResult.Success -> {
                val inserted = gen.data.map { entity ->
                    val id = contentDao.insert(entity)
                    entity.copy(id = id)
                }
                if (settings.requireAiApproval) {
                    ContentSelectionResult.Unavailable(
                        StudioError.Generic(
                            "২টি নতুন AI খসড়া তৈরি হয়েছে। অনুমোদনের পর ভিডিও রেন্ডার হবে।",
                            "Generated drafts awaiting approval."
                        )
                    )
                } else {
                    val firstValid = inserted.firstOrNull { !videoDao.wasHashUsedOnDate(dateKey, it.contentHash) }
                    if (firstValid != null) {
                        ContentSelectionResult.Selected(validateReligiousAccuracy(firstValid))
                    } else {
                        ContentSelectionResult.Unavailable(StudioError.DuplicateContent)
                    }
                }
            }
            is AiResult.Failure -> ContentSelectionResult.Unavailable(gen.error)
        }
    }

    private suspend fun selectFromLocal(
        allApproved: List<IslamicContentEntity>,
        dateKey: String,
        allowRepetition: Boolean
    ): ContentSelectionResult {
        val localItems = allApproved.filter { !it.isAiGenerated }
        if (localItems.isEmpty()) {
            return ContentSelectionResult.Unavailable(StudioError.EmptyLibrary)
        }

        val notUsedToday = localItems.filter { !videoDao.wasHashUsedOnDate(dateKey, it.contentHash) }
        if (notUsedToday.isEmpty()) {
            return ContentSelectionResult.Unavailable(StudioError.DuplicateContent)
        }

        val unusedPool = notUsedToday.filter { !it.isUsed }
        val chosen = when {
            unusedPool.isNotEmpty() -> unusedPool.first()
            allowRepetition -> {
                // Least recently used item that hasn't been used today
                notUsedToday.minByOrNull { it.usedCount }
            }
            else -> {
                // If user disabled repetition, check if the entire library has been exhausted
                val totalUnusedInLibrary = localItems.count { !it.isUsed }
                if (totalUnusedInLibrary == 0) {
                    return ContentSelectionResult.Unavailable(
                        StudioError.Generic(
                            "লোকাল লাইব্রেরির সব লেখা ইতিমধ্যে ব্যবহৃত হয়েছে। নতুন লেখা যোগ করুন অথবা সেটিংস থেকে পুনরাবৃত্তি চালু করুন।",
                            "Local library exhausted and repetition disabled."
                        )
                    )
                }
                null
            }
        }

        return if (chosen != null) {
            ContentSelectionResult.Selected(validateReligiousAccuracy(chosen))
        } else {
            ContentSelectionResult.Unavailable(StudioError.EmptyLibrary)
        }
    }
}
