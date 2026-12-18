package com.beam.bingle.core.model

import kotlin.time.Instant

/**
 * One Card in a Game (glossary).
 *
 * @property label trimmed, 1 to 20 user-visible characters, or null for no label.
 * @property createdAt when the Card was first saved; orders the card list and is kept on edit (spec 002 AC-4).
 * @property kind stored, set by where the Card was added (spec 014 AC-8); it never changes.
 */
public data class BingoCard(
    val id: CardId,
    val gameId: GameId,
    val label: String?,
    val layout: CardLayout,
    val createdAt: Instant,
    val kind: CardKind,
) {
    /** Validity and draft state are derived from the Cells, never stored. Computed once per instance. */
    public val validation: CardValidation by lazy { CardRules.validate(layout) }

    /** A Draft is never played until it is valid (bingo rules: card kinds). */
    public val isDraft: Boolean get() = !validation.isValid
}
