package com.beam.bingle.core.database

/** A custom Pattern save was refused: another live Pattern has this name, ignoring case (spec 005 AC-14). */
public class PatternNameTakenException(name: String) : IllegalStateException("Pattern name is taken: $name")
