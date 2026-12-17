package com.example.models

import kotlinx.serialization.Serializable

@Serializable
enum class ContentSourceMode(val labelBn: String, val labelEn: String) {
    AI("শুধু AI", "AI Only"),
    LOCAL("লোকাল লাইব্রেরি", "Local Library"),
    BOTH("AI + লোকাল (উভয়)", "Both (AI + Local)")
}

@Serializable
enum class SourceType(val labelBn: String, val labelEn: String) {
    QURAN("কুরআনুল কারীম", "Quran"),
    HADITH("হাদীস শরীফ", "Hadith"),
    DUA("মাসনূন দুআ", "Dua"),
    REMINDER("ইসলামিক রিমাইন্ডার", "Islamic Reminder"),
    AI_UNVERIFIED_REMINDER("অযাচাইকৃত AI রিমাইন্ডার", "Unverified AI Reminder")
}

@Serializable
enum class VerificationStatus(val labelBn: String) {
    VERIFIED("যাচাইকৃত সূত্র"),
    PENDING_REVIEW("পর্যালোচনা বাকি"),
    UNVERIFIED_GENERAL_REMINDER("অযাচাইকৃত সাধারণ রিমাইন্ডার")
}

@Serializable
enum class VideoQuality(
    val width: Int,
    val height: Int,
    val bitrate: Int,
    val labelBn: String
) {
    HD_1080P(1080, 1920, 4_500_000, "Full HD (1080×1920)"),
    PREVIEW_540P(540, 960, 1_800_000, "Low-RAM Preview (540×960)")
}

@Serializable
enum class TextAlignmentOption(val labelBn: String) {
    CENTER("মাঝখানে"),
    START("বাম/শুরু"),
    END("ডান/শেষ")
}

@Serializable
enum class TextPositionOption(val labelBn: String) {
    TOP("উপরে"),
    CENTER("মাঝে"),
    BOTTOM("নিচে")
}

@Serializable
enum class BackgroundMode(val labelBn: String) {
    PRESET_IMAGE("বিল্ট-ইন আর্ট"),
    CUSTOM_IMAGE("গ্যালারি ছবি"),
    CUSTOM_VIDEO("ব্যাকগ্রাউন্ড ভিডিও"),
    SOLID_COLOR("সলিড রঙ")
}

@Serializable
enum class FontOption(val key: String, val displayName: String, val isArabicCapable: Boolean) {
    NOTO_SANS_BENGALI("NOTO_SANS_BENGALI", "Noto Sans Bengali", false),
    AMIRI("AMIRI", "Amiri (Classic Naskh)", true),
    NOTO_NASKH_ARABIC("NOTO_NASKH_ARABIC", "Noto Naskh Arabic", true),
    PLAYFAIR_DISPLAY("PLAYFAIR_DISPLAY", "Playfair Display", false),
    PLUS_JAKARTA_SANS("PLUS_JAKARTA_SANS", "Plus Jakarta Sans", false);

    companion object {
        fun fromKey(key: String): FontOption =
            entries.firstOrNull { it.key == key } ?: NOTO_SANS_BENGALI
    }
}

@Serializable
enum class AiProviderType(val label: String, val defaultBaseUrl: String, val defaultModel: String) {
    GEMINI("Google Gemini API", "https://generativelanguage.googleapis.com/", "gemini-2.5-flash"),
    OPENAI_COMPATIBLE("OpenAI-Compatible Endpoint", "https://api.openai.com/", "gpt-4o-mini")
}

@Serializable
enum class ScheduleSlot(val labelBn: String) {
    SLOT_MORNING("সকালের ভিডিও (১ম)"),
    SLOT_EVENING("রাতের ভিডিও (২য়)"),
    MANUAL("ম্যানুয়াল জেনারেট")
}

@Serializable
enum class RenderStage(val labelBn: String) {
    IDLE("প্রস্তুত"),
    PREPARING_CONTENT("কনটেন্ট যাচাই চলছে..."),
    LOADING_TEMPLATE("টেমপ্লেট লোড হচ্ছে..."),
    RENDERING_VIDEO("ভিডিও রেন্ডার হচ্ছে..."),
    SAVING_OUTPUT("MP4 সংরক্ষণ হচ্ছে..."),
    COMPLETED("সম্পন্ন হয়েছে"),
    FAILED("ব্যর্থ হয়েছে")
}
