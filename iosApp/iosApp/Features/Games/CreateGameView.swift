import SwiftUI
import Shared

struct CreateGameView: View {
    @State private var model = CreateGameModel()
    let onCreated: (String) -> Void
    let onClose: () -> Void

    var body: some View {
        CreateGameContent(state: model.state, send: model.send)
            .task { await model.observeState() }
            .task { await model.observeEffects(onCreated: onCreated, onClose: onClose) }
    }
}

/// Stateless and previewable.
struct CreateGameContent: View {
    let state: CreateGameUiState
    let send: (CreateGameEvent) -> Void
    /// "Edit game" (spec 008): another title and confirm label, and no keyboard on open.
    var isEditing: Bool = false
    @FocusState private var nicknameFocused: Bool

    var body: some View {
        Form {
            Section {
                TextField("create_nickname_placeholder", text: nickname)
                    .accessibilityLabel(Text("create_nickname_label"))
                    .focused($nicknameFocused)
                    .textInputAutocapitalization(.sentences)
                    .submitLabel(.done)
                    .onSubmit { send(CreateGameEventConfirm.shared) }
            } header: {
                Text("create_nickname_label")
            } footer: {
                nicknameFooter
            }

            Section {
                // No range limit: past and future Games are both allowed (AC-9).
                DatePicker("create_date_label", selection: date, displayedComponents: .date)
            }

            if let error = state.error, case .saveFailed = onEnum(of: error) {
                Section {
                    Text("create_error_save_failed")
                        .foregroundStyle(BingleColors.error)
                }
            }
        }
        .disabled(state.isSaving || state.isLoading)
        .navigationTitle(isEditing ? "edit_game_title" : "create_title")
        .navigationBarTitleDisplayMode(.inline)
        // Shown as a sheet: swiping down cancels, except while saving (AC-14).
        .interactiveDismissDisabled(state.isSaving)
        .toolbar {
            ToolbarItem(placement: .cancellationAction) {
                Button("action_cancel") { send(CreateGameEventCancel.shared) }
                    .disabled(state.isSaving)
            }
            ToolbarItem(placement: .confirmationAction) {
                Button(isEditing ? "action_save" : "action_confirm_create") { send(CreateGameEventConfirm.shared) }
                    .disabled(state.isSaving || state.isLoading)
            }
        }
        .defaultFocus($nicknameFocused, !isEditing) // Create game: open, type, confirm (Principle 1)
    }

    private var nickname: Binding<String> {
        Binding(get: { state.nickname }, set: { send(CreateGameEventNicknameChanged(nickname: $0)) })
    }

    private var date: Binding<Date> {
        Binding(
            get: { state.date.localMidnight },
            set: { send(CreateGameEventDateChanged(date: Kotlinx_datetimeLocalDate.from($0))) }
        )
    }

    @ViewBuilder
    private var nicknameFooter: some View {
        if let error = state.error {
            switch onEnum(of: error) {
            case .nicknameRequired:
                Text("create_error_nickname_required").foregroundStyle(BingleColors.error)
            case .nicknameTooLong:
                Text("create_error_nickname_too_long \(state.maxNicknameLength)").foregroundStyle(BingleColors.error)
            case .saveFailed:
                counter
            }
        } else {
            counter
        }
    }

    private var counter: some View {
        Text("create_nickname_counter \(state.nicknameLength) \(state.maxNicknameLength)")
            .foregroundStyle(state.isNicknameOverLimit ? BingleColors.error : .secondary)
            .accessibilityLabel(Text("create_nickname_counter_description \(state.nicknameLength) \(state.maxNicknameLength)"))
    }
}

#Preview("Typing") {
    NavigationStack {
        CreateGameContent(
            state: CreateGameUiState(
                date: Kotlinx_datetimeLocalDate(year: 2026, month: 12, day: 12),
                nickname: "Friday",
                nicknameLength: 6,
                maxNicknameLength: 40,
                error: nil,
                isSaving: false,
                isLoading: false
            ),
            send: { _ in }
        )
    }
}

#Preview("Edit game") {
    NavigationStack {
        CreateGameContent(
            state: CreateGameUiState(
                date: Kotlinx_datetimeLocalDate(year: 2026, month: 12, day: 5),
                nickname: "Bingo night",
                nicknameLength: 11,
                maxNicknameLength: 40,
                error: nil,
                isSaving: false,
                isLoading: false
            ),
            send: { _ in },
            isEditing: true
        )
    }
}

#Preview("Nickname required") {
    NavigationStack {
        CreateGameContent(
            state: CreateGameUiState(
                date: previewTonight,
                nickname: "",
                nicknameLength: 0,
                maxNicknameLength: 40,
                error: CreateGameErrorNicknameRequired.shared,
                isSaving: false,
                isLoading: false
            ),
            send: { _ in }
        )
    }
}

private let previewTonight = Kotlinx_datetimeLocalDate(year: 2026, month: 12, day: 12)
