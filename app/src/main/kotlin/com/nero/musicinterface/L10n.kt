package com.nero.musicinterface

import java.util.Locale

/**
 * Idioma de la app: español si el dispositivo (o el idioma elegido para la app) está en español
 * de cualquier país; inglés en cualquier otro caso. Android actualiza Locale.getDefault() al
 * cambiar de idioma y recrea las pantallas, así que basta con leerlo cada vez.
 */
val isSpanish: Boolean get() = Locale.getDefault().language == "es"

/** Texto en el idioma de la app: `tr("Siguiente", "Next")`. */
fun tr(es: String, en: String): String = if (isSpanish) es else en
