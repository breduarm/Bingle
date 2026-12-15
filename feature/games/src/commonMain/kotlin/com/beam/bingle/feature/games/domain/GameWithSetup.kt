package com.beam.bingle.feature.games.domain

import com.beam.bingle.core.model.Game

/** An active Game and where it opens from Home (spec 012 AC-15, AC-16). */
internal data class GameWithSetup(val game: Game, val setupStep: SetupStep)
