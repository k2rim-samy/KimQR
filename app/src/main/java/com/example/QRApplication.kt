package com.example

import android.app.Application
import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

class QRApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        applySavedLocale(this)
    }

    companion object {
        fun applySavedLocale(context: Context) {
            val prefs = context.getSharedPreferences("qr_master_prefs", Context.MODE_PRIVATE)
            val lang = prefs.getString("app_language", "SYSTEM") ?: "SYSTEM"
            val locales = when (lang) {
                "ar" -> LocaleListCompat.forLanguageTags("ar")
                "en" -> LocaleListCompat.forLanguageTags("en")
                else -> LocaleListCompat.getEmptyLocaleList()
            }
            AppCompatDelegate.setApplicationLocales(locales)
        }
    }
}
