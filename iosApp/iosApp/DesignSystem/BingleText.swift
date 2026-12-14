import SwiftUI
import Shared

/// Text every feature screen shows the same way. Formatting only: the shared state carries the data.
enum BingleText {
    /// A built-in Pattern's localized name, or a custom Pattern's name as typed (spec 005 AC-30).
    static func patternName(_ name: PatternName) -> String {
        switch onEnum(of: name) {
        case .custom(let custom):
            return custom.text
        case .builtIn(let builtIn):
            return builtInPatternName(builtIn.pattern)
        }
    }

    static func builtInPatternName(_ pattern: BuiltInPattern) -> String {
        switch pattern {
        case .singleLine: return String(localized: "pattern_single_line")
        case .fourCorners: return String(localized: "pattern_four_corners")
        case .x: return String(localized: "pattern_x")
        case .blackout: return String(localized: "pattern_blackout")
        }
    }

    /// The built-ins' names as shown, for the Pattern editor's name check (spec 005 AC-14).
    static var builtInPatternNames: [String] {
        [BuiltInPattern.singleLine, .fourCorners, .x, .blackout].map(builtInPatternName)
    }

    /// The Card's label, or "Card N" as in Game detail (spec 002 AC-5).
    static func cardTitle(label: String?, number: Int32) -> String {
        label ?? String(localized: "card_row_default \(number)")
    }

    /// "B-7" (spec 003 AC-17).
    static func call(letter: String, number: Int32) -> String {
        String(localized: "play_call \(letter) \(number)")
    }
}
