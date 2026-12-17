package com.example

import com.example.ai.AiContentGenerator
import com.example.content.ContentSelectionEngine
import com.example.content.ContentSelectionResult
import com.example.content.SeedContentProvider
import com.example.database.IslamicContentEntity
import com.example.database.StudioDatabase
import com.example.models.ContentSourceMode
import com.example.models.ScheduleSlot
import com.example.models.SourceType
import com.example.models.VerificationStatus
import com.example.settings.StudioSettingsState
import com.example.utils.DateTimeUtils
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StudioCoreLogicTest {

    @Test
    fun `seed library items have valid hashes and non-blank bengali text`() {
        val seeds = SeedContentProvider.defaultContents()
        assertTrue(seeds.size >= 10)
        assertEquals(seeds.size, seeds.map { it.contentHash }.toSet().size)
        assertTrue(seeds.all { it.bengaliText.isNotBlank() && it.title.isNotBlank() })
    }

    @Test
    fun `religious accuracy validator strips unverified quran and ai claims`() {
        val ctx = RuntimeEnvironment.getApplication()
        val db = StudioDatabase.getInstance(ctx)
        val engine = ContentSelectionEngine(
            db.islamicContentDao(),
            db.generatedVideoDao(),
            AiContentGenerator(ctx)
        )

        val unverifiedQuran = IslamicContentEntity(
            category = "Test",
            title = "Unverified Quran",
            bengaliText = "একটি নমুনা বাক্য",
            sourceType = SourceType.QURAN.name,
            surahName = "",
            verseNumber = "",
            verificationStatus = VerificationStatus.UNVERIFIED_GENERAL_REMINDER.name,
            contentHash = DateTimeUtils.sha256("একটি নমুনা বাক্য")
        )
        val validated = engine.validateReligiousAccuracy(unverifiedQuran)
        assertNotEquals(SourceType.QURAN.name, validated.sourceType)
        assertEquals(VerificationStatus.UNVERIFIED_GENERAL_REMINDER.name, validated.verificationStatus)

        val aiClaimingHadith = IslamicContentEntity(
            category = "Test",
            title = "AI Draft",
            bengaliText = "সবর ও ধৈর্য ধারণ করুন",
            sourceType = SourceType.HADITH.name,
            hadithCollection = "Fabricated",
            hadithReference = "999",
            verificationStatus = VerificationStatus.VERIFIED.name,
            isAiGenerated = true,
            contentHash = DateTimeUtils.sha256("সবর ও ধৈর্য ধারণ করুন")
        )
        val validatedAi = engine.validateReligiousAccuracy(aiClaimingHadith)
        assertEquals(SourceType.AI_UNVERIFIED_REMINDER.name, validatedAi.sourceType)
        assertEquals(VerificationStatus.UNVERIFIED_GENERAL_REMINDER.name, validatedAi.verificationStatus)
        assertEquals("", validatedAi.hadithCollection)
    }

    @Test
    fun `both mode falls back gracefully to local library when offline or no api key`() = runTest {
        val ctx = RuntimeEnvironment.getApplication()
        val db = StudioDatabase.getInstance(ctx)
        val contentDao = db.islamicContentDao()
        if (contentDao.getAllApproved().isEmpty()) {
            contentDao.insertAll(SeedContentProvider.defaultContents())
        }
        val engine = ContentSelectionEngine(
            contentDao,
            db.generatedVideoDao(),
            AiContentGenerator(ctx)
        )
        val settings = StudioSettingsState(
            contentSourceMode = ContentSourceMode.BOTH,
            aiEnabled = false,
            aiApiKey = ""
        )
        val res = engine.selectNextContentForSlot(settings, DateTimeUtils.todayDateKey(), ScheduleSlot.SLOT_MORNING)
        assertTrue(res is ContentSelectionResult.Selected)
    }
}
