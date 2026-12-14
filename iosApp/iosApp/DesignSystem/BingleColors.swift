import SwiftUI

/// Design-system colors. Views use these instead of literal colors.
enum BingleColors {
    static let error = Color.red
    static let focus = Color.accentColor
    static let cellBackground = Color(uiColor: .systemBackground)
    static let freeCellBackground = Color(uiColor: .secondarySystemFill)
    static let cellBorder = Color(uiColor: .separator)
    static let tagBackground = Color.secondary.opacity(0.15)
    static let emphasizedTagBackground = Color.red.opacity(0.15)
    /// A marked Cell's dauber circle in Play, and the text on it.
    static let dauber = Color.accentColor
    static let onDauber = Color.white
    static let wonTagBackground = Color.accentColor.opacity(0.2)
}
