package com.beam.bingle.feature.games.presentation

import kotlinx.datetime.LocalDate

sealed interface CreateGameEvent {
    data class NicknameChanged(val nickname: String) : CreateGameEvent
    data class DateChanged(val date: LocalDate) : CreateGameEvent
    data object Confirm : CreateGameEvent
    data object Cancel : CreateGameEvent
}
