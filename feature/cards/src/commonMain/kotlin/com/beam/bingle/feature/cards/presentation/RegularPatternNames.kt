package com.beam.bingle.feature.cards.presentation

/**
 * The regular built-in Patterns' names as the app shows them, in its language, in `BuiltInPattern` order. They're
 * platform strings, so the screen passes them in: a new lucky Pattern of a built-in's shape takes its name (spec 014
 * AC-12). The regular Card editor doesn't need them.
 */
class RegularPatternNames(val builtIns: List<String>)
