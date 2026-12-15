import SwiftUI
import Shared

/// The 75-number board (spec 010 AC-1 to AC-3): five letter boxes of 3 rows of 5. A tap calls a number, or
/// removes it if it is called; the shared ViewModel decides which. Every number keeps the 48pt touch target,
/// so the board scrolls (Q3).
struct CallBoardView: View {
    let board: [BoardGroupUi]
    let isEnabled: Bool
    let send: (PlayEvent) -> Void

    var body: some View {
        ScrollView {
            LazyVStack(spacing: 8) {
                ForEach(board, id: \.letter) { group in
                    LetterBox(group: group, isEnabled: isEnabled, send: send)
                }
            }
            .padding(8)
        }
    }
}

private struct LetterBox: View {
    let group: BoardGroupUi
    let isEnabled: Bool
    let send: (PlayEvent) -> Void

    private let columns = Array(repeating: GridItem(.flexible(), spacing: 8), count: 5)

    var body: some View {
        VStack(spacing: 8) {
            Text(verbatim: group.letter)
                .font(.headline.bold())
                .padding(.horizontal, 16)
                .padding(.vertical, 2)
                .background(BingleColors.boardLetterBackground, in: RoundedRectangle(cornerRadius: 8))
                .accessibilityAddTraits(.isHeader)
            LazyVGrid(columns: columns, spacing: 8) {
                ForEach(group.numbers, id: \.number) { number in
                    NumberButton(letter: group.letter, number: number, isEnabled: isEnabled) {
                        send(PlayEventTapNumber(number: number.number))
                    }
                }
            }
        }
        .padding(8)
        .background(BingleColors.boardBox, in: RoundedRectangle(cornerRadius: 16))
    }
}

/// Called is said in words and shown filled and bold, never by color alone.
private struct NumberButton: View {
    let letter: String
    let number: BoardNumberUi
    let isEnabled: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(verbatim: "\(number.number)")
                .font(.title2.monospacedDigit())
                .fontWeight(number.isCalled ? .bold : .regular)
                .foregroundStyle(number.isCalled ? BingleColors.onDauber : Color.primary)
                .frame(maxWidth: .infinity, minHeight: 48)
                .background(
                    number.isCalled ? BingleColors.dauber : BingleColors.boardNumberBackground,
                    in: RoundedRectangle(cornerRadius: 10)
                )
                .overlay {
                    if number.isCalled { RoundedRectangle(cornerRadius: 10).stroke(BingleColors.cellBorder) }
                }
                .contentShape(RoundedRectangle(cornerRadius: 10))
        }
        .buttonStyle(.plain)
        .disabled(!isEnabled)
        .opacity(isEnabled ? 1 : 0.38)
        .accessibilityLabel(Text("play_board_number \(letter) \(number.number)"))
        .accessibilityValue(number.isCalled ? Text("play_board_called") : Text("play_board_not_called"))
        .accessibilityHint(number.isCalled ? Text("play_board_remove_hint") : Text("play_board_call_hint"))
    }
}

#Preview("Board") {
    CallBoardView(board: PlayPreviews.board(called: [4, 16, 31, 52, 75]), isEnabled: true, send: { _ in })
}

#Preview("Board disabled") {
    CallBoardView(board: PlayPreviews.board(called: []), isEnabled: false, send: { _ in })
}
