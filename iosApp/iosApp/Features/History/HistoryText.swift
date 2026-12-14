import SwiftUI
import Shared

/// Formatting only: the shared state carries the data, and the text is localized here.
enum HistoryText {
    /// "2 bingos", or "No bingo" (spec 004 AC-11).
    static func winCount(_ count: Int32) -> String {
        count == 0 ? String(localized: "history_no_bingo") : String(localized: "finish_win_count \(count)")
    }
}
