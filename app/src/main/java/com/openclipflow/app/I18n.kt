package com.openclipflow.app

import java.util.Locale

/** Interfejs po polsku, gdy telefon jest po polsku; w każdym innym języku – po angielsku. Ustalane raz na uruchomienie. */
private val polish = Locale.getDefault().language == "pl"

val appLocale: Locale = if (polish) Locale.forLanguageTag("pl") else Locale.ENGLISH

fun tr(pl: String, en: String): String = if (polish) pl else en
