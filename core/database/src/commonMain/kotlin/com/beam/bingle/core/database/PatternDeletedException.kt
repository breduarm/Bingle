package com.beam.bingle.core.database

/** A custom Pattern save was refused: the Pattern was deleted meanwhile (e.g. from another screen). Nothing is stored. */
public class PatternDeletedException(id: String) : IllegalStateException("Pattern $id is deleted")
