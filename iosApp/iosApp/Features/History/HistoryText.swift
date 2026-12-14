import SwiftUI
import Shared

/// Formatting only: the shared state carries the data, and the text is localized here.
enum HistoryText {
    /// "2 bingos", or "No bingo" (spec 004 AC-11).
    static func winCount(_ count: Int32) -> String {
        count == 0 ? String(localized: "history_no_bingo") : String(localized: "finish_win_count \(count)")
    }

    /// The label, or "Card N" as in Game detail.
    static func cardTitle(label: String?, number: Int32) -> String {
        label ?? String(localized: "card_row_default \(number)")
    }

    /// "B-7" (spec 003 AC-17).
    static func call(_ call: FinishedCallUi) -> String {
        String(localized: "play_call \(call.letter) \(call.number)")
    }
}
