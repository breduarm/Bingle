package com.beam.bingle.core.model

import kotlin.jvm.JvmInline

/** Stored with active Patterns and wins, so a built-in's id never changes. */
@JvmInline
public value class PatternId(public val value: String)
