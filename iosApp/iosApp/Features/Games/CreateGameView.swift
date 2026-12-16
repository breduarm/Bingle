import SwiftUI
import Shared

/// Setup step 1 for a new Game (spec 012 AC-1 to AC-4): pushed, like steps 2 and 3, so the steps read as one
/// sequence (plan R2). "Next" saves the Game and goes on to step 2.
struct CreateGameView: View {
    @State private var model = CreateGameModel()
    let onCreated: (String) -> Void
    let onClose: () -> Void

    var body: some View {
        CreateGameContent(state: model.state, send: model.send, mode: .setupNew)
            .task { await model.observeState() }
            .task { await model.observeEffects(onCreated: onCreated, onClose: onClose) }
    }
}

/// Setup step 1 for a Game already saved (spec 012 AC-9): back from step 2, or a resumed Game. "Next" keeps
/// any change and goes on to step 2; back leaves for Home with the Game kept.
struct SetupGameView: View {
    @State private var model: EditGameModel
    let onNext: () -> Void
    let onClose: () -> Void

    init(gameId: String, onNext: @escaping () -> Void, onClose: @escaping () -> Void) {
        _model = State(initialValue: EditGameModel(gameId: gameId))
        self.onNext = onNext
        self.onClose = onClose
    }

    var body: some View {
        CreateGameContent(state: model.state, send: model.send, mode: .setupSaved)
            .task { await model.observeState() }
            .task { await model.observeEffects(onConfirmed: onNext, onClose: onClose) }
    }
}

enum GameFormMode {
    /// Step 1 of a new Game: pushed, with "Next" and the keyboard up (Principle 1).
    case setupNew
    /// Step 1 of a saved Game: pushed, with "Next" and no keyboard on open.
    case setupSaved
    /// "Edit game" (spec 008): a sheet with Cancel and Save, and no keyboard on open.
    case edit

    var isSetup: Bool { self != .edit }
}

/// Stateless and previewable.
struct CreateGameContent: View {
    let state: CreateGameUiState
    let send: (CreateGameEvent) -> Void
    var mode: GameFormMode = .setupNew
    @FocusState private var nicknameFocused: Bool

    var body: some View {
        Form {
            if mode.isSetup {
                Section {
                    SetupStepIndicator(step: .game)
                }
                .listRowBackground(Color.clear)
            }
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
        // In setup, step 1 is "New game" whether or not it was saved yet (spec 012 AC-1, AC-9).
        .navigationTitle(mode.isSetup ? "create_title" : "edit_game_title")
        .navigationBarTitleDisplayMode(.inline)
        // Edit game is a sheet: swiping down cancels, except while saving (AC-14).
        .interactiveDismissDisabled(state.isSaving)
        // Setup is pushed: the system back leaves (for Home, the Game kept), except while saving. Hiding the back
        // button also stops the swipe back.
        .navigationBarBackButtonHidden(mode.isSetup && state.isSaving)
        .toolbar {
            if !mode.isSetup {
                ToolbarItem(placement: .cancellationAction) {
                    Button("action_cancel") { send(CreateGameEventCancel.shared) }
                        .disabled(state.isSaving)
                }
            }
            ToolbarItem(placement: .confirmationAction) {
                // Spec 012 AC-3, AC-9: "Next" in setup; "Save" in Edit game.
                Button(mode.isSetup ? "action_next" : "action_save") { send(CreateGameEventConfirm.shared) }
                    .disabled(state.isSaving || state.isLoading)
            }
        }
        .defaultFocus($nicknameFocused, mode == .setupNew) // Create game: open, type, confirm (Principle 1)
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
            mode: .edit
        )
    }
}

#Preview("Setup, saved") {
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
            mode: .setupSaved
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
