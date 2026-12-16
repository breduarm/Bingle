import SwiftUI

/// How a read-only Card shows the Cells of a won shape.
enum WinStyle {
    /// A thick outline in the accent color: the finished-game view (spec 013 Non-goals).
    case outline
    /// A gold neon glow with a gentle sparkle while playing (spec 013 AC-17); still with Reduce Motion (AC-20).
    case glow
}

/// The gold of a win (spec 013 UX notes), as on Android. A won Cell's dauber is `dauber` with its number in `onDauber`
/// (over 10:1), so the number stays readable (AC-21). `border` keeps at least 3:1 against the Card's background in
/// light and dark mode; `glow` is the neon light around it.
struct WinGold {
    let border: Color
    let glow: Color
    let dauber = Color(red: 1, green: 0.784, blue: 0.239)
    let onDauber = Color(red: 0.137, green: 0.102, blue: 0)

    static func `for`(_ scheme: ColorScheme) -> WinGold {
        scheme == .dark
            ? WinGold(border: Color(red: 1, green: 0.847, blue: 0.4), glow: Color(red: 1, green: 0.784, blue: 0.239))
            : WinGold(border: Color(red: 0.659, green: 0.455, blue: 0), glow: Color(red: 1, green: 0.702, blue: 0))
    }
}

/// A won Cell's glow: a neon halo that stays inside `gap`, the space between Cells, so it never paints over a
/// neighbour, and, on a full-size Card, a small sparkle that comes and goes. Every glowing Cell reads the same clock
/// (the system time), so they pulse together; `seed` (the Cell's index) spreads the sparkles. With Reduce Motion the
/// timeline is paused: the halo stays, still, and no sparkle shows (AC-20). Only the halo and sparkle redraw on each
/// frame, never the Card (AC-22).
struct WinGlowModifier: ViewModifier {
    let gold: WinGold
    let cornerRadius: CGFloat
    let gap: CGFloat
    let seed: Int
    let sparkles: Bool

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    func body(content: Content) -> some View {
        content
            .background {
                TimelineView(.animation(minimumInterval: Self.frameInterval, paused: reduceMotion)) { context in
                    let pulse = reduceMotion ? 0.9 : 0.75 + 0.25 * sin(2 * .pi * Self.phase(context.date))
                    halo(pulse: pulse)
                }
                .padding(-gap)
                .allowsHitTesting(false)
                .accessibilityHidden(true)
            }
            .overlay {
                if sparkles && !reduceMotion {
                    TimelineView(.animation(minimumInterval: Self.frameInterval)) { context in
                        sparkle(phase: (Self.phase(context.date) + Double(seed) * 0.137).truncatingRemainder(dividingBy: 1))
                    }
                    .allowsHitTesting(false)
                    .accessibilityHidden(true)
                }
            }
    }

    /// A slow pulse needs no more than 30 frames a second: it keeps many glowing Cards cheap (AC-22).
    private static let frameInterval: Double = 1.0 / 30

    /// 0 → 1 every 1.8 s, the same for every Cell.
    private static func phase(_ date: Date) -> Double {
        date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1.8) / 1.8
    }

    /// Three widening strokes, fainter outward; the outer edge is 7/6 of the spread, which is 5/7 of the gap, so a
    /// neighbour's border stays clear.
    private func halo(pulse: Double) -> some View {
        Canvas { context, size in
            let spread = gap * 5 / 7
            let width = spread / 3
            for ring in 1...3 {
                let offset = spread * CGFloat(ring) / 3
                let rect = CGRect(x: gap - offset, y: gap - offset, width: size.width - 2 * (gap - offset), height: size.height - 2 * (gap - offset))
                let path = Path(roundedRect: rect, cornerRadius: cornerRadius + offset)
                context.stroke(path, with: .color(gold.glow.opacity(pulse * (0.95 - 0.28 * Double(ring)))), lineWidth: width)
            }
        }
    }

    /// A four-point star in the top-right corner, clear of the number in the middle and inside the Cell.
    private func sparkle(phase: Double) -> some View {
        Canvas { context, size in
            let alpha = max(0, sin(2 * .pi * phase))
            guard alpha > 0 else { return }
            let outer = min(size.width, size.height) * 0.15
            let center = CGPoint(x: size.width - outer - 2, y: outer + 2)
            let radius = outer * (0.6 + 0.4 * alpha)
            // A gold edge keeps the white star visible on the gold dauber.
            context.fill(Self.star(center: center, radius: radius), with: .color(gold.border.opacity(alpha)))
            context.fill(Self.star(center: center, radius: radius * 0.8), with: .color(.white.opacity(alpha)))
        }
    }

    private static func star(center: CGPoint, radius: CGFloat) -> Path {
        let inner = radius * 0.28
        var path = Path()
        path.move(to: CGPoint(x: center.x, y: center.y - radius))
        path.addLine(to: CGPoint(x: center.x + inner, y: center.y - inner))
        path.addLine(to: CGPoint(x: center.x + radius, y: center.y))
        path.addLine(to: CGPoint(x: center.x + inner, y: center.y + inner))
        path.addLine(to: CGPoint(x: center.x, y: center.y + radius))
        path.addLine(to: CGPoint(x: center.x - inner, y: center.y + inner))
        path.addLine(to: CGPoint(x: center.x - radius, y: center.y))
        path.addLine(to: CGPoint(x: center.x - inner, y: center.y - inner))
        path.closeSubpath()
        return path
    }
}
