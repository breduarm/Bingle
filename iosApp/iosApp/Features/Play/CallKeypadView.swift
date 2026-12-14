import SwiftUI
import Shared

/// The call keypad (plan decision 6), pinned at the bottom of Play: digits, ⌫, Undo and Call. A Call is
/// the digits plus one tap on Call (spec 003 AC-12, Principle 1).
struct CallKeypadView: View {
    let isEnabled: Bool
    let canCall: Bool
    let canUndo: Bool
    let send: (PlayEvent) -> Void

    private let digitRows: [[Int32]] = [[1, 2, 3, 4, 5], [6, 7, 8, 9, 0]]

    var body: some View {
        VStack(spacing: 8) {
            ForEach(digitRows, id: \.self) { row in
                HStack(spacing: 8) {
                    ForEach(row, id: \.self) { digit in
                        key { send(PlayEventDigit(value: digit)) } label: {
                            Text(verbatim: "\(digit)").font(.title2.monospacedDigit())
                        }
                        .disabled(!isEnabled)
                    }
                }
            }
            HStack(spacing: 8) {
                key { send(PlayEventUndo.shared) } label: { Text("play_key_undo") }
                    .accessibilityLabel(Text("play_key_undo_description"))
                    .disabled(!canUndo)
                    .layoutPriority(1)
                key { send(PlayEventBackspace.shared) } label: { Image(systemName: "delete.left") }
                    .accessibilityLabel(Text("play_key_backspace"))
                    .disabled(!isEnabled)
                    .frame(minWidth: 64)
                key(prominent: true) { send(PlayEventConfirmCall.shared) } label: { Text("play_key_call").bold() }
                    .disabled(!isEnabled || !canCall)
                    .layoutPriority(1)
            }
        }
    }

    @ViewBuilder
    private func key<Label: View>(
        prominent: Bool = false,
        action: @escaping () -> Void,
        @ViewBuilder label: () -> Label
    ) -> some View {
        let button = Button(action: action) {
            label().frame(maxWidth: .infinity, minHeight: 48)
        }
        .controlSize(.large)
        if prominent {
            button.buttonStyle(.borderedProminent)
        } else {
            button.buttonStyle(.bordered)
        }
    }
}
