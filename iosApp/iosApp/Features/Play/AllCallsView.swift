import SwiftUI
import Shared

/// Every Call of the Game, newest first (spec 003 AC-21, Q6).
struct AllCallsView: View {
    let calls: [CallUi]
    let onClose: () -> Void

    private let columns = [GridItem(.adaptive(minimum: 64), spacing: 8)]

    var body: some View {
        NavigationStack {
            ScrollView {
                if calls.isEmpty {
                    Text("play_no_calls").padding()
                }
                LazyVGrid(columns: columns, spacing: 8) {
                    ForEach(calls, id: \.number) { call in
                        Text(verbatim: PlayText.call(call))
                            .font(.headline.monospacedDigit())
                            .frame(maxWidth: .infinity, minHeight: 36)
                            .background(BingleColors.tagBackground, in: RoundedRectangle(cornerRadius: 6))
                    }
                }
                .padding()
            }
            .navigationTitle(Text("play_all_calls"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("action_done", action: onClose)
                }
            }
        }
    }
}
