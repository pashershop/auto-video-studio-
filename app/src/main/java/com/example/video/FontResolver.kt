package com.example.video

import android.content.Context
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.models.FontOption

object FontResolver {
    private val cache = mutableMapOf<String, Typeface>()

    fun resolveTypeface(context: Context, fontKey: String): Pair<Typeface, String?> {
        cache[fontKey]?.let { return it to null }

        val resId = when (FontOption.fromKey(fontKey)) {
            FontOption.NOTO_SANS_BENGALI -> R.font.noto_sans_bengali
            FontOption.AMIRI -> R.font.amiri
            FontOption.NOTO_NASKH_ARABIC -> R.font.noto_naskh_arabic
            FontOption.PLAYFAIR_DISPLAY -> R.font.playfair_display
            FontOption.PLUS_JAKARTA_SANS -> R.font.plus_jakarta_sans
        }

        return try {
            val tf = ResourcesCompat.getFont(context, resId)
            if (tf != null) {
                cache[fontKey] = tf
                tf to null
            } else {
                Typeface.SANS_SERIF to "ফন্ট ($fontKey) লোড ব্যর্থ—ডিফল্ট ফন্ট ব্যবহৃত হয়েছে।"
            }
        } catch (_: Exception) {
            Typeface.SANS_SERIF to "ফন্ট ($fontKey) লোড ব্যর্থ—ডিফল্ট ফন্ট ব্যবহৃত হয়েছে।"
        }
    }
}
