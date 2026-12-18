import SwiftUI
import Shared

/// Every win from one action (spec 003 AC-26). Presented as a full-screen cover with interactive dismiss
/// disabled: only "Keep playing" closes it, and the ViewModel ignores the board meanwhile (AC-27; spec 010 AC-10).
struct BingoView: View {
    let bingo: BingoUi
    /// "Keep playing": Play and Game detail each clear their own Bingo! (spec 012 plan R1).
    let onDismiss: () -> Void

    @ScaledMetric(relativeTo: .largeTitle) private var titleSize: CGFloat = 56

    private var winLines: [String] {
        bingo.wins.map { win in
            String(localized: "bingo_win \(PlayText.cardTitle(win.card)) \(BingleText.patternName(win.patternName, lucky: win.isLuckyPattern))")
        }
    }

    var body: some View {
        ScrollView {
            VStack(spacing: 16) {
                Text("bingo_title")
                    .font(.system(size: titleSize, weight: .black))
                    .foregroundStyle(Color.accentColor)
                    .accessibilityAddTraits(.isHeader)
                ForEach(Array(bingo.wins.enumerated()), id: \.offset) { index, win in
                    Text(verbatim: winLines[index]).font(.title2.bold())
                    PlayCardGridView(card: win.card, winningCells: Set(win.winningCells.map { $0.int32Value }))
                }
            }
            .padding()
        }
        .safeAreaInset(edge: .bottom) {
            Button(action: onDismiss) {
                Text("bingo_keep_playing").font(.headline).frame(maxWidth: .infinity, minHeight: 48)
            }
            .buttonStyle(.borderedProminent)
            .controlSize(.large)
            .padding()
            .background(.bar)
        }
        .interactiveDismissDisabled()
        .onAppear {
            AccessibilityNotification.Announcement(String(localized: "bingo_announcement \(winLines.joined(separator: ", "))")).post()
        }
    }
}
