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

    /// The label, or "Card N" as in Game detail.
    static func cardTitle(_ card: PlayCardUi) -> String {
        card.label ?? String(localized: "card_row_default \(card.number)")
    }
}
