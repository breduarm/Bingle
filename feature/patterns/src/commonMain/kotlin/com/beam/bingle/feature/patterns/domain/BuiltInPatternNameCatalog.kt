package com.beam.bingle.feature.patterns.domain

/**
 * The built-in Patterns' names in every language the app ships (spec 011 Q8). A custom name may match none of them, so a
 * name stays unique when the device switches language. Kept equal to the string files by `TranslationCompletenessTest`
 * in `sharedUI`: Compose resources can't read another language's strings at runtime.
 *
 * Not to be confused with `presentation.BuiltInPatternNames`, which the platform passes in: the names as shown, in the
 * current language only.
 */
object BuiltInPatternNameCatalog {
    /** English, then Spanish. */
    val all: List<String> = listOf(
        "Single line", "Four corners", "X", "Blackout",
        "Línea", "Cuatro esquinas", "X", "Tabla llena",
    )
}
