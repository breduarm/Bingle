import SwiftUI
import Shared

/// Formatting only: the shared state carries the data, and the text is localized here.
enum PlayText {
    static func patternName(_ name: PatternName) -> String {
        switch onEnum(of: name) {
        case .custom(let custom):
            return custom.text
        case .builtIn(let builtIn):
            switch builtIn.pattern {
            case .singleLine: return String(localized: "pattern_single_line")
            case .fourCorners: return String(localized: "pattern_four_corners")
            case .x: return String(localized: "pattern_x")
            case .blackout: return String(localized: "pattern_blackout")
            }
        }
    }

    /// "B-7" (spec 003 AC-17).
    static func call(_ call: CallUi) -> String {
        String(localized: "play_call \(call.letter) \(call.number)")
    }

    /// "20 calls, 2 bingos. A finished game moves to History and can't be changed." (spec 004 AC-3)
    static func finishBody(_ prompt: FinishPromptUi) -> String {
        let calls = String(localized: "play_call_count \(prompt.callCount)")
        let wins = String(localized: "finish_win_count \(prompt.winCount)")
        return String(localized: "finish_body \(calls) \(wins)")
    }

    /// The label, or "Card N" as in Game detail.
    static func cardTitle(_ card: PlayCardUi) -> String {
        card.label ?? String(localized: "card_row_default \(card.number)")
    }
}
