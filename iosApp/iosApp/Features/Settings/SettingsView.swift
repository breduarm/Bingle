import SwiftUI
import Shared

/// Settings (spec 005 AC-2): "Patterns", then "Delete all games" (spec 009 AC-11 to AC-17). Back returns to Home.
struct SettingsView: View {
    @State private var model = SettingsModel()
    let onOpenPatterns: () -> Void
    @State private var showsDone = false

    var body: some View {
        SettingsContent(state: model.state, onOpenPatterns: onOpenPatterns, onEvent: model.send)
            .task { await model.observe() }
            .task { await model.observeEffects(onAllDeleted: { showsDone = true }) }
            // AC-15: stay in Settings with a short confirmation.
            .overlay(alignment: .bottom) {
                if showsDone {
                    DoneBanner(text: "delete_all_done")
                        .task {
                            try? await Task.sleep(for: .seconds(3))
                            showsDone = false
                        }
                }
            }
            .animation(.default, value: showsDone)
    }
}

/// Stateless and previewable.
struct SettingsContent: View {
    let state: DeleteAllGamesUiState
    let onOpenPatterns: () -> Void
    let onEvent: (DeleteAllGamesEvent) -> Void

    var body: some View {
        List {
            Button(action: onOpenPatterns) {
                VStack(alignment: .leading, spacing: 2) {
                    Text("settings_patterns").font(.body)
                    Text("settings_patterns_body").font(.subheadline).foregroundStyle(.secondary)
                }
                .frame(maxWidth: .infinity, minHeight: 48, alignment: .leading)
                .contentShape(Rectangle())
            }
            .foregroundStyle(.primary)

            // AC-11: the whole section is hidden, not disabled, below two Games.
            if state.isVisible {
                Section("settings_data") {
                    Button(role: .destructive) {
                        onEvent(DeleteAllGamesEventDeleteAllTapped.shared)
                    } label: {
                        Text("action_delete_all_games").frame(maxWidth: .infinity, minHeight: 48, alignment: .leading)
                    }
                    .disabled(state.isDeleting)
                }
            }
        }
        .navigationTitle("settings_title")
        .alert("delete_all_title", isPresented: warningShown) {
            // AC-13: destructive and not the default; Cancel is the default.
            Button("action_delete_all", role: .destructive) { onEvent(DeleteAllGamesEventDeleteAllConfirmed.shared) }
            Button("action_cancel", role: .cancel) { onEvent(DeleteAllGamesEventDeleteAllDismissed.shared) }
        } message: {
            Text(verbatim: DeleteAllWarning(activeCount: state.activeCount, finishedCount: state.finishedCount).message)
        }
        .alert("delete_all_error_title", isPresented: errorShown) {
            Button("action_ok", role: .cancel) { onEvent(DeleteAllGamesEventDeleteErrorShown.shared) }
        } message: {
            Text("game_delete_error_body")
        }
    }

    // Read-only bindings, as in `DeleteGameAlerts`: each alert closes only through its buttons, and each button sends
    // its own event. A setter would send "dismissed" before the button's action and cancel "Delete all".
    private var warningShown: Binding<Bool> {
        Binding(get: { state.isWarningShown }, set: { _ in })
    }

    private var errorShown: Binding<Bool> {
        Binding(get: { state.deleteFailed }, set: { _ in })
    }
}

/// The warning's counts line (AC-13). A zero is left out: "5 finished games".
struct DeleteAllWarning {
    /// `Int32`, so the `%d` plural keys match (a Swift `Int` would look up `%lld`).
    let activeCount: Int32
    let finishedCount: Int32

    var message: String {
        let active = String(localized: "delete_all_active_count \(activeCount)")
        let finished = String(localized: "delete_all_finished_count \(finishedCount)")
        let what = switch (activeCount > 0, finishedCount > 0) {
        case (true, true): String(localized: "game_delete_counts_both \(active) \(finished)")
        case (true, false): active
        case (false, _): finished
        }
        return String(localized: "delete_all_body \(what)")
    }
}

/// A short note at the bottom that fades out, with no dependency.
private struct DoneBanner: View {
    let text: LocalizedStringKey

    var body: some View {
        Text(text)
            .font(.subheadline)
            .padding(.horizontal, 16)
            .padding(.vertical, 12)
            .background(.regularMaterial, in: Capsule())
            .padding(.bottom, 24)
            .transition(.move(edge: .bottom).combined(with: .opacity))
            .task {
                // After the alert closes and VoiceOver has moved focus, or the announcement can be dropped.
                try? await Task.sleep(for: .milliseconds(600))
                UIAccessibility.post(notification: .announcement, argument: String(localized: "delete_all_done"))
            }
    }
}

#Preview("Shown") {
    NavigationStack {
        SettingsContent(state: DeleteAllGamesUiState(isVisible: true, activeCount: 2, finishedCount: 5, isWarningShown: false, isDeleting: false, deleteFailed: false), onOpenPatterns: {}, onEvent: { _ in })
    }
}

#Preview("Hidden") {
    NavigationStack {
        SettingsContent(state: DeleteAllGamesUiState(isVisible: false, activeCount: 1, finishedCount: 0, isWarningShown: false, isDeleting: false, deleteFailed: false), onOpenPatterns: {}, onEvent: { _ in })
    }
}
