import SwiftUI
import Shared

/// The in-app numeric keypad (plan decision 3): digits, FREE/Number for the focused Cell, clear and Next.
struct CardKeypadView: View {
    let mode: KeypadMode
    let focusedIndex: Int32
    let send: (CardEditorEvent) -> Void

    private let digitRows: [[Int32]] = [[1, 2, 3, 4, 5], [6, 7, 8, 9, 0]]

    private var acceptsDigits: Bool {
        switch mode {
        case .number: true
        case .free: false
        }
    }

    var body: some View {
        VStack(spacing: 8) {
            ForEach(digitRows, id: \.self) { row in
                HStack(spacing: 8) {
                    ForEach(row, id: \.self) { digit in
                        key { send(CardEditorEventDigit(value: digit)) } label: {
                            Text(verbatim: "\(digit)").font(.title3.monospacedDigit())
                        }
                        .disabled(!acceptsDigits)
                    }
                }
            }
            HStack(spacing: 8) {
                switch mode {
                case .number:
                    key { send(CardEditorEventMakeFree(index: focusedIndex)) } label: { Text("editor_key_free") }
                        .accessibilityLabel(Text("editor_make_free"))
                        .layoutPriority(1)
                case .free:
                    key { send(CardEditorEventMakeNumber(index: focusedIndex)) } label: { Text("editor_key_number") }
                        .accessibilityLabel(Text("editor_make_number"))
                        .layoutPriority(1)
                }
                key { send(CardEditorEventBackspace.shared) } label: { Image(systemName: "delete.left") }
                    .accessibilityLabel(Text("editor_key_backspace"))
                    .disabled(!acceptsDigits)
                key(prominent: true) { send(CardEditorEventNext.shared) } label: { Text("editor_key_next") }
                    .layoutPriority(1)
            }
        }
        .padding(8)
        .background(.bar)
    }

    @ViewBuilder
    private func key<Label: View>(
        prominent: Bool = false,
        action: @escaping () -> Void,
        @ViewBuilder label: () -> Label
    ) -> some View {
        let button = Button(action: action) {
            // A compact key, like Android's 52dp: `.large` draws ~80pt capsules on iOS 26 and the keypad
            // then covers the Card's last row. Still a full 48pt touch target.
            label().frame(maxWidth: .infinity, minHeight: 36)
        }
        .controlSize(.regular)
        .frame(minHeight: 48)
        if prominent {
            button.buttonStyle(.borderedProminent)
        } else {
            button.buttonStyle(.bordered)
        }
    }
}
