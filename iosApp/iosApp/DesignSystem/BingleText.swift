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

    /// A Pattern's name, with "(Lucky numbers)" for a lucky Pattern, wherever a win names it (spec 014 AC-24, AC-28).
    static func patternName(_ name: PatternName, lucky: Bool) -> String {
        let text = patternName(name)
        return lucky ? String(localized: "pattern_name_lucky \(text)") : text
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

    /// Why a Pattern name can't be used (spec 005 AC-14), in the Pattern editor and the lucky Card editor's name prompt.
    static func patternNameProblem(_ problem: PatternNameProblem, maxLength: Int32) -> LocalizedStringKey {
        switch problem {
        case .empty: "pattern_error_name_empty"
        case .tooLong: "pattern_error_name_too_long \(maxLength)"
        case .taken: "pattern_error_name_taken"
        }
    }

    /// The same text as `patternNameProblem`, for a VoiceOver announcement.
    static func patternNameProblemResource(_ problem: PatternNameProblem, maxLength: Int32) -> LocalizedStringResource {
        switch problem {
        case .empty: "pattern_error_name_empty"
        case .tooLong: "pattern_error_name_too_long \(maxLength)"
        case .taken: "pattern_error_name_taken"
        }
    }

    /// The Card's label, or "Card N" as in Game detail (spec 002 AC-5), or "Lucky card N" for a lucky Card (spec 014 AC-9).
    static func cardTitle(label: String?, number: Int32, lucky: Bool = false) -> String {
        if let label { return label }
        return lucky ? String(localized: "lucky_card_row_default \(number)") : String(localized: "card_row_default \(number)")
    }

    /// "B-7" (spec 003 AC-17).
    static func call(letter: String, number: Int32) -> String {
        String(localized: "play_call \(letter) \(number)")
    }
}
