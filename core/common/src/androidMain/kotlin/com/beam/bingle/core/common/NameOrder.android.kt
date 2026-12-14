package com.beam.bingle.core.common

import java.text.Collator

// SECONDARY strength: accents count, case doesn't. A new instance each call: Collator isn't thread-safe.
internal actual fun compareNames(a: String, b: String): Int =
    Collator.getInstance().apply { strength = Collator.SECONDARY }.compare(a, b)
