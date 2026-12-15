import SwiftUI
import Shared

/// Play for one Game (spec 003). The title is the Game's nickname, from `feature/games`, composed here so
/// the features never depend on each other. Back needs no prompt: nothing in Play is ever unsaved (AC-33).
struct PlayView: View {
    let gameId: String
    /// The Game was finished: the app shows History (spec 004 AC-4).
    let onFinished: () -> Void
    /// Created once, on appear. `PlayViewModel` reconciles wins as it starts, so a throwaway instance
    /// from a re-evaluated `init` must never exist (unlike the read-only models elsewhere).
    @State private var models: (play: PlayModel, game: GameDetailModel)?

    var body: some View {
        Group {
            if let models {
                PlayLoadedView(model: models.play, game: models.game, onFinished: onFinished)
            } else {
                Color.clear
            }
        }
        .onAppear {
            if models == nil {
                models = (PlayModel(gameId: gameId), GameDetailModel(gameId: gameId))
            }
        }
    }
}

private struct PlayLoadedView: View {
    let model: PlayModel
    let game: GameDetailModel
    let onFinished: () -> Void

    /// Kept once the Game is finished, while Play leaves (spec 004 AC-4).
    @State private var title: String?

    var body: some View {
        PlayContent(state: model.state, title: title, send: model.send)
            .task { await model.observe() }
            .task { await game.observe() }
            .task { await model.observeEffects(onFinished: onFinished) }
            .onChange(of: nickname, initial: true) { _, nickname in
                if let nickname { title = nickname }
            }
    }

    private var nickname: String? {
        if case .content(let content) = onEnum(of: game.state) { content.nickname } else { nil }
    }
}

struct PlayContent: View {
    let state: PlayUiState
    let title: String?
    let send: (PlayEvent) -> Void

    /// Shown only once no sheet is up: SwiftUI can drop a cover presented in the same update that
    /// dismisses a sheet, as when confirming the picker completes a Pattern (AC-29).
    @State private var isBingoPresented = false
    @ScaledMetric(relativeTo: .largeTitle) private var latestCallSize: CGFloat = 48

    private var isReady: Bool { !state.isLoading && !state.loadFailed }
    private var hasSheet: Bool { state.picker != nil || state.allCalls != nil }

    private func syncBingo() {
        if state.bingo == nil {
            isBingoPresented = false
        } else if !hasSheet {
            isBingoPresented = true
        }
    }

    var body: some View {
        content
            .navigationTitle(title.map { Text(verbatim: $0) } ?? Text("play_title"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                if isReady {
                    ToolbarItem(placement: .primaryAction) {
                        Button("play_all_calls") { send(PlayEventShowAllCalls.shared) }
                    }
                    ToolbarItem(placement: .primaryAction) {
                        Button("play_patterns") { send(PlayEventOpenPicker.shared) }
                            .disabled(state.bingo != nil)
                    }
                    // Away from the keypad, Call and Undo, so it can't be hit between Calls (spec 004 AC-1, AC-2).
                    if state.callCount > 0 {
                        ToolbarItem(placement: .primaryAction) {
                            Menu {
                                Button("finish_action") { send(PlayEventOpenFinish.shared) }
                                    .disabled(!state.canFinish)
                            } label: {
                                Label("play_more", systemImage: "ellipsis.circle")
                            }
                        }
                    }
                }
            }
            // Pinned, so the user never scrolls to reach it while the Cards scroll (UX notes).
            .safeAreaInset(edge: .bottom) {
                if isReady {
                    VStack(spacing: 8) {
                        EntryLine(state: state, send: send)
                        CallKeypadView(
                            isEnabled: state.isEntryEnabled,
                            canCall: !state.entry.isEmpty,
                            canUndo: state.canUndo,
                            send: send
                        )
                    }
                    .padding(8)
                    .background(.bar)
                }
            }
            .sheet(
                isPresented: Binding(get: { state.picker != nil }, set: { if !$0 { send(PlayEventDismissPicker.shared) } }),
                onDismiss: syncBingo
            ) {
                if let picker = state.picker {
                    PatternPickerView(picker: picker, send: send)
                }
            }
            .sheet(
                isPresented: Binding(get: { state.allCalls != nil }, set: { if !$0 { send(PlayEventHideAllCalls.shared) } }),
                onDismiss: syncBingo
            ) {
                AllCallsView(calls: state.allCalls ?? [], onClose: { send(PlayEventHideAllCalls.shared) })
                    .presentationDetents([.medium, .large])
            }
            // "Finish this game? 20 calls, 2 bingos. …" (spec 004 AC-3). Confirm is disabled while it saves (AC-5).
            .alert(
                "finish_title",
                // The buttons send their own events; an alert closes on any tap, so hide it while the finish saves.
                isPresented: Binding(get: { state.finishPrompt != nil && !state.isFinishing }, set: { _ in }),
                presenting: state.finishPrompt
            ) { _ in
                Button("finish_confirm") { send(PlayEventConfirmFinish.shared) }
                Button("finish_cancel", role: .cancel) { send(PlayEventCancelFinish.shared) }
            } message: { prompt in
                Text(PlayText.finishBody(prompt))
            }
            .fullScreenCover(isPresented: $isBingoPresented) {
                if let bingo = state.bingo {
                    BingoView(bingo: bingo, send: send)
                }
            }
            .onChange(of: state.bingo != nil) { syncBingo() }
            .onAppear(perform: syncBingo)
            // VoiceOver hears each Call as it is recorded (Android uses a live region).
            .onChange(of: state.latestCall?.call.number) { _, number in
                guard let latest = state.latestCall, number != nil else { return }
                AccessibilityNotification.Announcement(
                    String(localized: "play_latest_call_description \(latest.call.letter) \(latest.call.number)")
                ).post()
            }
    }

    @ViewBuilder
    private var content: some View {
        if state.loadFailed {
            ContentUnavailableView("play_error_load", systemImage: "exclamationmark.triangle")
        } else if state.isLoading {
            Color.clear
        } else {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    PatternsHeader(state: state, send: send)
                    CallsHeader(state: state, latestCallSize: latestCallSize)
                    if state.incompleteCards > 0 {
                        Text("play_incomplete_cards \(state.incompleteCards)")
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                    }
                    LazyVStack(alignment: .leading, spacing: 16) {
                        ForEach(state.cards, id: \.id) { card in
                            VStack(alignment: .leading, spacing: 8) {
                                Text(verbatim: PlayText.cardTitle(card)).font(.headline).lineLimit(1)
                                PlayCardGridView(card: card)
                            }
                        }
                    }
                }
                .padding()
            }
        }
    }
}

private struct PatternsHeader: View {
    let state: PlayUiState
    let send: (PlayEvent) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(state.activePatterns, id: \.id) { chip in
                        let name = BingleText.patternName(chip.name)
                        let status = String(localized: chip.isWon ? "play_pattern_won" : "play_pattern_open")
                        // Won is said in words, never by color alone.
                        BingleTextTag(text: chip.isWon ? String(localized: "play_pattern_chip_won \(name) \(status)") : name, emphasized: chip.isWon)
                            .accessibilityLabel(Text("play_pattern_chip_description \(name) \(status)"))
                    }
                }
            }
            if state.needsPatterns {
                Text("play_choose_patterns")
                Button("play_patterns") { send(PlayEventOpenPicker.shared) }
                    .buttonStyle(.bordered)
                    .controlSize(.large)
            }
            if state.allPatternsWon { Text("play_all_patterns_won") }
            if state.allNumbersCalled { Text("play_all_numbers_called") }
        }
    }
}

/// The latest Call large, with how many Cards it marked, then the few before it and the count (AC-17, AC-21).
private struct CallsHeader: View {
    let state: PlayUiState
    let latestCallSize: CGFloat

    var body: some View {
        if let latest = state.latestCall {
            VStack(alignment: .leading, spacing: 8) {
                HStack(spacing: 16) {
                    Text(verbatim: PlayText.call(latest.call))
                        .font(.system(size: latestCallSize, weight: .bold).monospacedDigit())
                        .accessibilityLabel(Text("play_latest_call_description \(latest.call.letter) \(latest.call.number)"))
                    VStack(alignment: .leading) {
                        if latest.markedCards == 0 {
                            Text("play_not_on_any_card")
                        } else {
                            Text("play_marked_cards \(latest.markedCards)")
                        }
                        Text("play_call_count \(state.callCount)")
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                    }
                }
                if !state.recentCalls.isEmpty {
                    let recent = state.recentCalls.map(PlayText.call)
                    HStack(spacing: 8) {
                        ForEach(recent, id: \.self) { BingleTextTag(text: $0) }
                    }
                    .accessibilityElement(children: .ignore)
                    .accessibilityLabel(Text("play_recent_calls_description \(recent.joined(separator: ", "))"))
                }
            }
        } else {
            Text("play_no_calls").font(.headline)
        }
    }
}

/// The number being typed, and any message about the last action.
private struct EntryLine: View {
    let state: PlayUiState
    let send: (PlayEvent) -> Void

    private var message: String? {
        if state.saveFailed { return String(localized: "play_error_save") }
        guard let message = state.message else { return nil }
        switch onEnum(of: message) {
        case .outOfRange: return String(localized: "play_message_out_of_range")
        case .alreadyCalled(let m): return String(localized: "play_message_already_called \(m.call.letter) \(m.call.number)")
        case .undid(let m): return String(localized: "play_message_undid \(m.call.letter) \(m.call.number)")
        case .removed(let m): return String(localized: "play_message_removed \(m.call.letter) \(m.call.number)")
        }
    }

    private var isError: Bool {
        if state.saveFailed { return true }
        if let message = state.message {
            switch onEnum(of: message) {
            case .undid, .removed: return false
            case .outOfRange, .alreadyCalled: break
            }
        }
        return state.message != nil
    }

    var body: some View {
        HStack(spacing: 12) {
            Group {
                if state.entry.isEmpty {
                    Text("play_entry_placeholder").font(.headline).foregroundStyle(.secondary)
                } else {
                    Text(verbatim: state.entry).font(.title.bold().monospacedDigit())
                }
            }
            .frame(maxWidth: .infinity)
            .accessibilityLabel(state.entry.isEmpty ? Text("play_entry_placeholder") : Text("play_entry_description \(state.entry)"))
            if let message {
                Text(verbatim: message)
                    .font(.subheadline)
                    .foregroundStyle(isError ? BingleColors.error : Color.primary)
                    .frame(maxWidth: .infinity, alignment: .leading)
                if state.saveFailed {
                    Button("action_ok") { send(PlayEventDismissMessage.shared) }
                }
            }
        }
        .frame(minHeight: 44)
        // VoiceOver hears each message (Android uses a live region).
        .onChange(of: message) { _, message in
            if let message { AccessibilityNotification.Announcement(message).post() }
        }
    }
}

#Preview("Playing") {
    NavigationStack {
        PlayContent(state: PlayPreviews.playing, title: "Friday at St. Mary's", send: { _ in })
    }
}

#Preview("First open") {
    NavigationStack {
        PlayContent(state: PlayPreviews.firstOpen, title: "Friday at St. Mary's", send: { _ in })
    }
}

#Preview("Bingo") {
    BingoView(bingo: PlayPreviews.bingo, send: { _ in })
}

#Preview("Load error") {
    NavigationStack {
        PlayContent(state: PlayPreviews.loadFailed, title: nil, send: { _ in })
    }
}
