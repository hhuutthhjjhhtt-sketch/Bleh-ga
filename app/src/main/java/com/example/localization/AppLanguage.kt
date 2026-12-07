package com.example.localization

import android.content.Context
import android.telephony.TelephonyManager
import java.util.Locale

data class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val isRtl: Boolean = false
)

data class CountryInfo(
    val code: String,
    val name: String,
    val flagEmoji: String
)

object LanguageRegistry {
    val allLanguages: List<AppLanguage> = listOf(
        AppLanguage("en", "English", "English"),
        AppLanguage("ar", "العربية", "Arabic", isRtl = true),
        AppLanguage("es", "Español", "Spanish"),
        AppLanguage("fr", "Français", "French"),
        AppLanguage("de", "Deutsch", "German"),
        AppLanguage("pt", "Português", "Portuguese"),
        AppLanguage("ja", "日本語", "Japanese"),
        AppLanguage("ko", "한국어", "Korean"),
        AppLanguage("zh", "中文 (简体)", "Chinese (Simplified)"),
        AppLanguage("zh-TW", "中文 (繁體)", "Chinese (Traditional)"),
        AppLanguage("hi", "हिन्दी", "Hindi"),
        AppLanguage("tr", "Türkçe", "Turkish"),
        AppLanguage("ru", "Русский", "Russian"),
        AppLanguage("it", "Italiano", "Italian"),
        AppLanguage("id", "Bahasa Indonesia", "Indonesian"),
        AppLanguage("ms", "Bahasa Melayu", "Malay"),
        AppLanguage("nl", "Nederlands", "Dutch"),
        AppLanguage("pl", "Polski", "Polish"),
        AppLanguage("vi", "Tiếng Việt", "Vietnamese"),
        AppLanguage("th", "ไทย", "Thai"),
        AppLanguage("uk", "Українська", "Ukrainian"),
        AppLanguage("sv", "Svenska", "Swedish"),
        AppLanguage("no", "Norsk", "Norwegian"),
        AppLanguage("da", "Dansk", "Danish"),
        AppLanguage("fi", "Suomi", "Finnish"),
        AppLanguage("fa", "فارسی", "Persian", isRtl = true),
        AppLanguage("ur", "اردو", "Urdu", isRtl = true),
        AppLanguage("he", "עברית", "Hebrew", isRtl = true),
        AppLanguage("bn", "বাংলা", "Bengali"),
        AppLanguage("sw", "Kiswahili", "Swahili"),
        AppLanguage("tl", "Filipino", "Filipino"),
        AppLanguage("el", "Ελληνικά", "Greek"),
        AppLanguage("cs", "Čeština", "Czech"),
        AppLanguage("ro", "Română", "Romanian"),
        AppLanguage("hu", "Magyar", "Hungarian"),
        AppLanguage("am", "አማርኛ", "Amharic"),
        AppLanguage("ta", "தமிழ்", "Tamil"),
        AppLanguage("te", "తెలుగు", "Telugu"),
        AppLanguage("mr", "मराठी", "Marathi"),
        AppLanguage("pa", "ਪੰਜਾਬੀ", "Punjabi"),
        AppLanguage("af", "Afrikaans", "Afrikaans")
    )

    fun findByCode(code: String): AppLanguage =
        allLanguages.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: allLanguages.first()
}

object CountryRegistry {
    fun countryCodeToFlag(code: String): String {
        val clean = code.uppercase(Locale.US).take(2)
        if (clean.length != 2 || !clean[0].isLetter() || !clean[1].isLetter()) return "🌍"
        val first = Character.codePointAt(clean, 0) - 0x41 + 0x1F1E6
        val second = Character.codePointAt(clean, 1) - 0x41 + 0x1F1E6
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }

    fun detectDeviceCountryCode(context: Context): String {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        val simCountry = tm?.simCountryIso?.takeIf { it.length == 2 }
        val networkCountry = tm?.networkCountryIso?.takeIf { it.length == 2 }
        val localeCountry = Locale.getDefault().country.takeIf { it.length == 2 }
        return (networkCountry ?: simCountry ?: localeCountry ?: "US").uppercase(Locale.US)
    }

    fun getAllCountries(): List<CountryInfo> {
        return Locale.getISOCountries()
            .map { code ->
                val locale = Locale.Builder().setRegion(code).build()
                CountryInfo(
                    code = code,
                    name = locale.getDisplayCountry(Locale.ENGLISH).ifBlank { code },
                    flagEmoji = countryCodeToFlag(code)
                )
            }
            .sortedBy { it.name }
    }

    fun findCountry(code: String): CountryInfo {
        val upper = code.uppercase(Locale.US)
        val locale = Locale.Builder().setRegion(upper).build()
        return CountryInfo(
            code = upper,
            name = locale.getDisplayCountry(Locale.ENGLISH).ifBlank { upper },
            flagEmoji = countryCodeToFlag(upper)
        )
    }
}
