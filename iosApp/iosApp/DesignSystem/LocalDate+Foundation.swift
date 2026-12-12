import Foundation
import Shared

/// Converts between Kotlin's calendar date and Foundation's `Date` for display and the date picker.
/// Formatting only: no business rules here.
extension Kotlinx_datetimeLocalDate {
    /// `LocalDate` is always Gregorian. Read and build dates with a Gregorian calendar in the device's
    /// time zone, never `Calendar.current`, which may be Buddhist or Japanese and would shift the year.
    private static var deviceGregorian: Calendar {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = .current
        return calendar
    }

    private static var utcGregorian: Calendar {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "UTC") ?? .gmt
        return calendar
    }

    /// Midnight of this calendar date in the device's time zone, so the picker and formatter show the same day.
    var localMidnight: Date {
        let utcMidnight = Date(timeIntervalSince1970: TimeInterval(toEpochDays()) * 86_400)
        let components = Self.utcGregorian.dateComponents([.year, .month, .day], from: utcMidnight)
        return Self.deviceGregorian.date(from: components) ?? utcMidnight
    }

    /// The date in the user's locale and calendar, e.g. "Dec 12, 2026" in en-US (spec 001 AC-9).
    var formattedMedium: String {
        localMidnight.formatted(date: .abbreviated, time: .omitted)
    }

    /// The calendar date the user picked, read in the device's time zone.
    static func from(_ date: Date) -> Kotlinx_datetimeLocalDate {
        let components = deviceGregorian.dateComponents([.year, .month, .day], from: date)
        return Kotlinx_datetimeLocalDate(
            year: Int32(components.year ?? 1970),
            month: Int32(components.month ?? 1),
            day: Int32(components.day ?? 1)
        )
    }
}
