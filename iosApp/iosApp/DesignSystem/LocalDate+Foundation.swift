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

extension Kotlinx_datetimeLocalDateTime {
    /// The date and time in the user's locale, e.g. "Dec 14, 2026 at 9:30 PM" in en-US (spec 004 AC-14).
    /// The shared state already converted it to the device's time zone, so it is rebuilt here as is.
    var formattedMediumShort: String {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = .current
        let utcMidnight = Date(timeIntervalSince1970: TimeInterval(date.toEpochDays()) * 86_400)
        var utc = Calendar(identifier: .gregorian)
        utc.timeZone = TimeZone(identifier: "UTC") ?? .gmt
        var components = utc.dateComponents([.year, .month, .day], from: utcMidnight)
        components.hour = Int(hour)
        components.minute = Int(minute)
        let instant = calendar.date(from: components) ?? date.localMidnight
        return instant.formatted(date: .abbreviated, time: .shortened)
    }
}
