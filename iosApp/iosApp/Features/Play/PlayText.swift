import SwiftUI
import Shared

/// Formatting only: the shared state carries the data, and the text is localized here.
enum PlayText {
    /// "B-7" (spec 003 AC-17).
    static func call(_ call: CallUi) -> String {
        BingleText.call(letter: call.letter, number: call.number)
    }

    /// "20 calls, 2 bingos. A finished game moves to History and can't be changed." (spec 004 AC-3)
    static func finishBody(_ prompt: FinishPromptUi) -> String {
        let calls = String(localized: "play_call_count \(prompt.callCount)")
        let wins = String(localized: "finish_win_count \(prompt.winCount)")
        return String(localized: "finish_body \(calls) \(wins)")
    }

    /// The label, or "Card N" ("Lucky card N") as in Game detail.
    static func cardTitle(_ card: PlayCardUi) -> String {
        BingleText.cardTitle(label: card.label, number: card.number, lucky: card.isLuckyNumbers)
    }
}
