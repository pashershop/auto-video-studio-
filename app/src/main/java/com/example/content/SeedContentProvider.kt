package com.example.content

import com.example.database.IslamicContentEntity
import com.example.database.VideoTemplateEntity
import com.example.models.BackgroundMode
import com.example.models.FontOption
import com.example.models.SourceType
import com.example.models.TextAlignmentOption
import com.example.models.TextPositionOption
import com.example.models.VerificationStatus
import com.example.utils.DateTimeUtils

object SeedContentProvider {

    fun defaultContents(): List<IslamicContentEntity> {
        val items = listOf(
            IslamicContentEntity(
                category = "সবর ও স্বস্তি",
                title = "কষ্টের সাথেই স্বস্তি",
                arabicText = "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا",
                bengaliText = "নিশ্চয়ই কষ্টের সাথেই রয়েছে স্বস্তি। নিশ্চয়ই কষ্টের সাথেই রয়েছে স্বস্তি।",
                englishTranslation = "For indeed, with hardship will be ease. Indeed, with hardship will be ease.",
                sourceType = SourceType.QURAN.name,
                surahName = "আল-ইনশিরাহ (আশ-শারহ)",
                verseNumber = "৫-৬",
                verificationStatus = VerificationStatus.VERIFIED.name,
                contentHash = DateTimeUtils.sha256("নিশ্চয়ই কষ্টের সাথেই রয়েছে স্বস্তি। নিশ্চয়ই কষ্টের সাথেই রয়েছে স্বস্তি।")
            ),
            IslamicContentEntity(
                category = "যিকির ও কৃতজ্ঞতা",
                title = "আল্লাহর স্মরণ ও শোকর",
                arabicText = "فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ",
                bengaliText = "অতএব তোমরা আমাকে স্মরণ করো, আমিও তোমাদের স্মরণ করব। আর আমার কৃতজ্ঞতা আদায় করো, অকৃতজ্ঞ হয়ো না।",
                englishTranslation = "So remember Me; I will remember you. And be grateful to Me and do not deny Me.",
                sourceType = SourceType.QURAN.name,
                surahName = "আল-বাকারা",
                verseNumber = "১৫২",
                verificationStatus = VerificationStatus.VERIFIED.name,
                contentHash = DateTimeUtils.sha256("অতএব তোমরা আমাকে স্মরণ করো, আমিও তোমাদের স্মরণ করব। আর আমার কৃতজ্ঞতা আদায় করো, অকৃতজ্ঞ হয়ো না।")
            ),
            IslamicContentEntity(
                category = "অন্তরের প্রশান্তি",
                title = "যিকিরেই অন্তরের প্রশান্তি",
                arabicText = "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
                bengaliText = "জেনে রেখো, আল্লাহর স্মরণেই অন্তরসমূহ প্রশান্তি লাভ করে।",
                englishTranslation = "Unquestionably, by the remembrance of Allah hearts are assured.",
                sourceType = SourceType.QURAN.name,
                surahName = "আর-রাদ",
                verseNumber = "২৮",
                verificationStatus = VerificationStatus.VERIFIED.name,
                contentHash = DateTimeUtils.sha256("জেনে রেখো, আল্লাহর স্মরণেই অন্তরসমূহ প্রশান্তি লাভ করে।")
            ),
            IslamicContentEntity(
                category = "তাওয়াক্কুল",
                title = "আল্লাহই যথেষ্ট",
                arabicText = "وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ",
                bengaliText = "আর যে ব্যক্তি আল্লাহর ওপর ভরসা করে, তিনিই তার জন্য যথেষ্ট।",
                englishTranslation = "And whoever relies upon Allah - then He is sufficient for him.",
                sourceType = SourceType.QURAN.name,
                surahName = "আত-তালাক",
                verseNumber = "৩",
                verificationStatus = VerificationStatus.VERIFIED.name,
                contentHash = DateTimeUtils.sha256("আর যে ব্যক্তি আল্লাহর ওপর ভরসা করে, তিনিই তার জন্য যথেষ্ট।")
            ),
            IslamicContentEntity(
                category = "সহনশীলতা",
                title = "সাধ্যের অতিরিক্ত বোঝা নয়",
                arabicText = "لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا",
                bengaliText = "আল্লাহ কোনো সত্তার ওপর তার সাধ্যের অতিরিক্ত বোঝা চাপিয়ে দেন না।",
                englishTranslation = "Allah does not charge a soul except within its capacity.",
                sourceType = SourceType.QURAN.name,
                surahName = "আল-বাকারা",
                verseNumber = "২৮৬",
                verificationStatus = VerificationStatus.VERIFIED.name,
                contentHash = DateTimeUtils.sha256("আল্লাহ কোনো সত্তার ওপর তার সাধ্যের অতিরিক্ত বোঝা চাপিয়ে দেন না।")
            ),
            IslamicContentEntity(
                category = "কৃতজ্ঞতা",
                title = "নিয়ামত বৃদ্ধির ওয়াদা",
                arabicText = "لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ",
                bengaliText = "তোমরা যদি কৃতজ্ঞতা প্রকাশ করো, তবে আমি অবশ্যই তোমাদের জন্য আরও বাড়িয়ে দেব।",
                englishTranslation = "If you are grateful, I will surely increase you in favor.",
                sourceType = SourceType.QURAN.name,
                surahName = "ইবরাহীম",
                verseNumber = "৭",
                verificationStatus = VerificationStatus.VERIFIED.name,
                contentHash = DateTimeUtils.sha256("তোমরা যদি কৃতজ্ঞতা প্রকাশ করো, তবে আমি অবশ্যই তোমাদের জন্য আরও বাড়িয়ে দেব।")
            ),
            IslamicContentEntity(
                category = "নিয়ত ও আমল",
                title = "নিয়তের বিশুদ্ধতা",
                arabicText = "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ",
                bengaliText = "নিশ্চয়ই সকল কাজ নিয়তের ওপর নির্ভরশীল। প্রত্যেকে তাই পাবে, যা সে নিয়ত করে।",
                englishTranslation = "Actions are judged by intentions, and every person will get what they intended.",
                sourceType = SourceType.HADITH.name,
                hadithCollection = "সহীহ বুখারী",
                hadithReference = "হাদীস ১",
                verificationStatus = VerificationStatus.VERIFIED.name,
                contentHash = DateTimeUtils.sha256("নিশ্চয়ই সকল কাজ নিয়তের ওপর নির্ভরশীল। প্রত্যেকে তাই পাবে, যা সে নিয়ত করে।")
            ),
            IslamicContentEntity(
                category = "আখলাক ও অন্তর",
                title = "অন্তর ও আমলের মূল্য",
                arabicText = "إِنَّ اللَّهَ لاَ يَنْظُرُ إِلَى صُوَرِكُمْ وَأَمْوَالِكُمْ وَلَكِنْ يَنْظُرُ إِلَى قُلُوبِكُمْ وَأَعْمَالِكُمْ",
                bengaliText = "নিশ্চয়ই আল্লাহ তোমাদের চেহারা ও সম্পদের দিকে তাকান না; বরং তিনি তোমাদের অন্তর ও আমলের দিকে তাকান।",
                englishTranslation = "Allah does not look at your appearance or wealth, but rather at your hearts and deeds.",
                sourceType = SourceType.HADITH.name,
                hadithCollection = "সহীহ মুসলিম",
                hadithReference = "হাদীস ২৫৬৪",
                verificationStatus = VerificationStatus.VERIFIED.name,
                contentHash = DateTimeUtils.sha256("নিশ্চয়ই আল্লাহ তোমাদের চেহারা ও সম্পদের দিকে তাকান না; বরং তিনি তোমাদের অন্তর ও আমলের দিকে তাকান।")
            ),
            IslamicContentEntity(
                category = "দুনিয়া ও আখিরাত",
                title = "দুনিয়ায় মুসাফিরের মতো থাকো",
                arabicText = "كُنْ فِي الدُّنْيَا كَأَنَّكَ غَرِيبٌ أَوْ عَابِرُ سَبِيلٍ",
                bengaliText = "দুনিয়াতে এমনভাবে বসবাস করো যেন তুমি একজন আগন্তুক বা পথিক।",
                englishTranslation = "Be in this world as though you were a stranger or a traveler.",
                sourceType = SourceType.HADITH.name,
                hadithCollection = "সহীহ বুখারী",
                hadithReference = "হাদীস ৬৪১২",
                verificationStatus = VerificationStatus.VERIFIED.name,
                contentHash = DateTimeUtils.sha256("দুনিয়াতে এমনভাবে বসবাস করো যেন তুমি একজন আগন্তুক বা পথিক।")
            ),
            IslamicContentEntity(
                category = "আত্মনিয়ন্ত্রণ",
                title = "রাগ সংবরণ করো",
                arabicText = "لَا تَغْضَبْ",
                bengaliText = "রাগ করো না। নবী করীম (সা.) বারবার এই উপদেশই দিয়েছিলেন।",
                englishTranslation = "Do not get angry.",
                sourceType = SourceType.HADITH.name,
                hadithCollection = "সহীহ বুখারী",
                hadithReference = "হাদীস ৬১১৬",
                verificationStatus = VerificationStatus.VERIFIED.name,
                contentHash = DateTimeUtils.sha256("রাগ করো না। নবী করীম (সা.) বারবার এই উপদেশই দিয়েছিলেন।")
            ),
            IslamicContentEntity(
                category = "দৈনিক দুআ",
                title = "যিকির ও শোকরের দুআ",
                arabicText = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ",
                bengaliText = "হে আল্লাহ! আপনার যিকির, শোকর এবং সুন্দরভাবে ইবাদত করার জন্য আমাকে সাহায্য করুন।",
                englishTranslation = "O Allah, help me remember You, thank You, and worship You in the best manner.",
                sourceType = SourceType.DUA.name,
                hadithCollection = "সুনান আবু দাউদ",
                hadithReference = "হাদীস ১৫২২ (সহীহ)",
                verificationStatus = VerificationStatus.VERIFIED.name,
                contentHash = DateTimeUtils.sha256("হে আল্লাহ! আপনার যিকির, শোকর এবং সুন্দরভাবে ইবাদত করার জন্য আমাকে সাহায্য করুন।")
            ),
            IslamicContentEntity(
                category = "দৈনিক আমল",
                title = "প্রতিদিনের ছোট আমল",
                arabicText = "",
                bengaliText = "প্রতিদিন অল্প হলেও কুরআন তিলাওয়াত করুন, পাঁচ ওয়াক্ত নামাজ সময়মতো আদায় করুন এবং মানুষের সাথে উত্তম আচরণ করুন।",
                englishTranslation = "Recite the Quran daily, pray on time, and treat others with kindness.",
                sourceType = SourceType.REMINDER.name,
                verificationStatus = VerificationStatus.VERIFIED.name,
                contentHash = DateTimeUtils.sha256("প্রতিদিন অল্প হলেও কুরআন তিলাওয়াত করুন, পাঁচ ওয়াক্ত নামাজ সময়মতো আদায় করুন এবং মানুষের সাথে উত্তম আচরণ করুন।")
            )
        )
        return items
    }

    fun defaultTemplates(): List<VideoTemplateEntity> = listOf(
        VideoTemplateEntity(
            name = "Obsidian Gold Arch",
            isDefault = true,
            backgroundMode = BackgroundMode.PRESET_IMAGE.name,
            presetBackgroundKey = "obsidian_arch",
            backgroundColorHex = "#121318",
            bengaliFontKey = FontOption.NOTO_SANS_BENGALI.key,
            arabicFontKey = FontOption.AMIRI.key,
            bengaliFontSizeSp = 26f,
            arabicFontSizeSp = 34f,
            textAlignment = TextAlignmentOption.CENTER.name,
            textPosition = TextPositionOption.CENTER.name,
            textColorHex = "#F5F2EB",
            accentColorHex = "#D4AF37",
            overlayDimAlpha = 0.20f,
            fadeInMs = 900,
            fadeOutMs = 900,
            durationSeconds = 12
        ),
        VideoTemplateEntity(
            name = "Emerald Night Sky",
            isDefault = false,
            backgroundMode = BackgroundMode.PRESET_IMAGE.name,
            presetBackgroundKey = "emerald_night",
            backgroundColorHex = "#0D1715",
            bengaliFontKey = FontOption.NOTO_SANS_BENGALI.key,
            arabicFontKey = FontOption.NOTO_NASKH_ARABIC.key,
            bengaliFontSizeSp = 25f,
            arabicFontSizeSp = 32f,
            textAlignment = TextAlignmentOption.CENTER.name,
            textPosition = TextPositionOption.CENTER.name,
            textColorHex = "#F4F6F4",
            accentColorHex = "#D4AF37",
            overlayDimAlpha = 0.25f,
            fadeInMs = 800,
            fadeOutMs = 800,
            durationSeconds = 12
        ),
        VideoTemplateEntity(
            name = "Warm Ivory Parchment",
            isDefault = false,
            backgroundMode = BackgroundMode.PRESET_IMAGE.name,
            presetBackgroundKey = "warm_parchment",
            backgroundColorHex = "#F4EFE4",
            bengaliFontKey = FontOption.NOTO_SANS_BENGALI.key,
            arabicFontKey = FontOption.AMIRI.key,
            bengaliFontSizeSp = 25f,
            arabicFontSizeSp = 32f,
            textAlignment = TextAlignmentOption.CENTER.name,
            textPosition = TextPositionOption.CENTER.name,
            textColorHex = "#1A1B1E",
            accentColorHex = "#9A7414",
            overlayDimAlpha = 0.05f,
            fadeInMs = 850,
            fadeOutMs = 850,
            durationSeconds = 12
        )
    )
}
