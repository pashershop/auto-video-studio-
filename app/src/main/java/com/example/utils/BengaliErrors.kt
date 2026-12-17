package com.example.utils

sealed class StudioError(val userMessageBn: String, val detailEn: String) {
    data object NoInternet : StudioError(
        "ইন্টারনেট সংযোগ নেই। অফলাইন লোকাল লাইব্রেরি মোড স্বাভাবিকভাবে কাজ করবে।",
        "No active internet connection."
    )

    data object InvalidApiKey : StudioError(
        "AI API কী সঠিক নয় বা অনুমোদিত নয়। সেটিংস থেকে সঠিক কী দিন।",
        "Invalid or unauthorized API key."
    )

    data object AiRateLimitReached : StudioError(
        "AI API-এর দৈনিক বা মিনিট লিমিট শেষ হয়েছে। কিছুক্ষণ পর আবার চেষ্টা করুন বা লোকাল লাইব্রেরি ব্যবহার করুন।",
        "AI API quota or rate limit exceeded."
    )

    data object EmptyLibrary : StudioError(
        "লোকাল ইসলামিক লাইব্রেরিতে কোনো অনুমোদিত লেখা নেই। অনুগ্রহ করে নতুন লেখা যোগ করুন।",
        "No eligible content available in local library."
    )

    data object InsufficientStorage : StudioError(
        "ডিভাইসে পর্যাপ্ত স্টোরেজ নেই (কমপক্ষে ৮০ MB খালি জায়গা প্রয়োজন)। পুরনো ভিডিও মুছে আবার চেষ্টা করুন।",
        "Insufficient internal storage space."
    )

    data class RenderingFailed(val reason: String) : StudioError(
        "ভিডিও রেন্ডার করতে সমস্যা হয়েছে: $reason। রেজোলিউশন ৫৪০p করে আবার চেষ্টা করুন।",
        "Video rendering failed: $reason"
    )

    data class InvalidFont(val fontName: String) : StudioError(
        "নির্বাচিত ফন্ট ($fontName) লোড করা যায়নি। ডিফল্ট ফন্ট ব্যবহার করা হয়েছে।",
        "Could not load font: $fontName"
    )

    data object BackgroundRestricted : StudioError(
        "ব্যাটারি সেভার বা ব্যাকগ্রাউন্ড সীমাবদ্ধতার কারণে অটোমেশন বিলম্বিত হতে পারে। ডিভাইস সেটিংস থেকে অ্যাপটি আনরেস্ট্রিক্টেড রাখুন।",
        "Background execution restricted by OS."
    )

    data object PermissionDenied : StudioError(
        "প্রয়োজনীয় নোটিফিকেশন বা মিডিয়া অনুমতি দেওয়া হয়নি। অনুগ্রহ করে অনুমতি প্রদান করুন।",
        "Required permission was denied."
    )

    data object DuplicateContent : StudioError(
        "আজকের জন্য এই লেখাটি ইতিমধ্যে ব্যবহৃত হয়েছে। ডুপ্লিকেট এড়াতে অন্য লেখা নির্বাচন করা হয়েছে।",
        "Content already used today."
    )

    data class Generic(val messageBn: String, val raw: String) : StudioError(messageBn, raw)
}
