package com.example.timeismoney

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

fun setLanguage(tag: String) = AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
