package com.beam.bingle.core.database

/** A lucky Pattern save was refused: another live lucky Pattern has this shape (spec 014 AC-11, AC-30a). */
public class LuckyShapeTakenException(cells: String) : IllegalStateException("Lucky pattern shape is taken: $cells")
