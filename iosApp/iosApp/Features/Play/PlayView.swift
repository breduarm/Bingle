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
    /// The picker sheet is on screen until its `onDismiss`, even after `state.picker` is cleared, so a win that arrives
    /// while it closes waits for it instead of being presented over a sheet that is going away (spec 013 AC-4).
    @State private var isPickerShown = false
    @ScaledMetric(relativeTo: .title) private var latestCallSize: CGFloat = 28

    private var isReady: Bool { !state.isLoading && !state.loadFailed }
    private var hasSheet: Bool { state.picker != nil || isPickerShown || state.allCalls != nil }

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
                        Button("play_patterns") { send(PlayEventOpenPicker.shared) }
                            .disabled(state.bingo != nil)
                    }
                    // Away from the board, so it can't be hit between Calls (spec 004 AC-1, AC-2).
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
            .sheet(
                isPresented: Binding(get: { state.picker != nil }, set: { if !$0 { send(PlayEventDismissPicker.shared) } }),
                onDismiss: {
                    isPickerShown = false
                    syncBingo()
                }
            ) {
                if let picker = state.picker {
                    // A win a tap makes shows over the sheet (spec 013 AC-4); `hasSheet` keeps Play from showing it too.
                    PatternPickerView(
                        picker: picker,
                        actions: .play(send),
                        onDismiss: { send(PlayEventDismissPicker.shared) },
                        bingo: state.bingo,
                        onDismissBingo: { send(PlayEventDismissBingo.shared) }
                    )
                    .onAppear { isPickerShown = true }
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
                    BingoView(bingo: bingo, onDismiss: { send(PlayEventDismissBingo.shared) })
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
            // Spec 010. Portrait: the Pattern chips, the board (which scrolls), the strip, and the Cards row,
            // which stays in place under it (AC-2, AC-12, AC-13). Wider than tall (AC-19): the board on the
            // leading side, the rest on the other. Everything lives in the ViewModel, so turning loses nothing.
            GeometryReader { geometry in
                if geometry.size.width > geometry.size.height {
                    HStack(spacing: 0) {
                        board.frame(maxWidth: .infinity)
                        Divider()
                        ScrollView {
                            VStack(alignment: .leading, spacing: 0) {
                                patterns
                                CallStrip(state: state, latestCallSize: latestCallSize, send: send)
                                CardsRow(state: state)
                            }
                        }
                        .frame(maxWidth: .infinity)
                    }
                } else {
                    VStack(spacing: 0) {
                        patterns
                        board
                        Divider()
                        CallStrip(state: state, latestCallSize: latestCallSize, send: send)
                        CardsRow(state: state)
                    }
                }
            }
        }
    }

    private var patterns: some View {
        PatternsHeader(state: state, send: send)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.horizontal)
            .padding(.vertical, 8)
    }

    private var board: some View {
        CallBoardView(board: state.board, isEnabled: state.isBoardEnabled, send: send)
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

/// Between the board and the Cards: the latest Call with how many Cards it marked, the count and All calls
/// (spec 010 AC-12), then any message about the last tap. No Undo (Q9).
private struct CallStrip: View {
    let state: PlayUiState
    let latestCallSize: CGFloat
    let send: (PlayEvent) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            if let latest = state.latestCall {
                // One row when it fits; at the largest text sizes All calls moves under the counts, so nothing is cut
                // short (spec 011 AC-16a).
                ViewThatFits(in: .horizontal) {
                    HStack(spacing: 16) {
                        latestCall(latest)
                        counts(latest)
                        Spacer(minLength: 0)
                        allCallsButton
                    }
                    VStack(alignment: .leading, spacing: 4) {
                        HStack(spacing: 16) {
                            latestCall(latest)
                            counts(latest).fixedSize(horizontal: false, vertical: true)
                        }
                        allCallsButton
                    }
                }
            } else {
                HStack {
                    Text("play_no_calls").font(.headline)
                    Spacer(minLength: 0)
                }
            }
            StatusLine(state: state, send: send)
        }
        .padding(.horizontal)
        .padding(.vertical, 8)
        // Capped at the largest standard size: at the accessibility sizes the strip would take the board's space
        // (spec 011 AC-17); it stays readable in full at this size (spec 011 AC-16a).
        .dynamicTypeSize(...DynamicTypeSize.xxxLarge)
    }

    private func latestCall(_ latest: LatestCallUi) -> some View {
        Text(verbatim: PlayText.call(latest.call))
            .font(.system(size: latestCallSize, weight: .bold).monospacedDigit())
            .accessibilityLabel(Text("play_latest_call_description \(latest.call.letter) \(latest.call.number)"))
    }

    private func counts(_ latest: LatestCallUi) -> some View {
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

    private var allCallsButton: some View {
        Button { send(PlayEventShowAllCalls.shared) } label: {
            Text("play_all_calls").frame(minHeight: 48).contentShape(Rectangle())
        }
    }
}

/// "B-7 removed", or a failed save with OK.
private struct StatusLine: View {
    let state: PlayUiState
    let send: (PlayEvent) -> Void

    private var message: String? {
        if state.saveFailed { return String(localized: "play_error_save") }
        guard let message = state.message else { return nil }
        switch onEnum(of: message) {
        case .removed(let m): return String(localized: "play_message_removed \(m.call.letter) \(m.call.number)")
        }
    }

    var body: some View {
        HStack {
            // Always laid out, so the board does not jump when a message comes and goes.
            Text(verbatim: message ?? " ")
                .font(.subheadline)
                .foregroundStyle(state.saveFailed ? BingleColors.error : Color.primary)
                .frame(maxWidth: .infinity, alignment: .leading)
                .accessibilityHidden(message == nil)
            if state.saveFailed {
                Button { send(PlayEventDismissMessage.shared) } label: {
                    Text("action_ok").frame(minWidth: 48, minHeight: 48).contentShape(Rectangle())
                }
            }
        }
        // VoiceOver hears each message (Android uses a live region).
        .onChange(of: message) { _, message in
            if let message { AccessibilityNotification.Announcement(message).post() }
        }
    }
}

/// The valid Cards in one row, in Game detail's order, each `cardWidth` wide on every device (spec 010
/// AC-13 to AC-15): 4 fit across a 440pt-wide phone with the padding and gaps; a part of the next one
/// shows when there are more.
private struct CardsRow: View {
    let state: PlayUiState

    private let cardWidth: CGFloat = 96

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            if state.incompleteCards > 0 {
                Text("play_incomplete_cards \(state.incompleteCards)")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .padding(.horizontal)
            }
            ScrollView(.horizontal) {
                LazyHStack(alignment: .top, spacing: 8) {
                    ForEach(state.cards, id: \.id) { card in
                        VStack(alignment: .leading, spacing: 2) {
                            Text(verbatim: PlayText.cardTitle(card))
                                .font(.caption2)
                                .lineLimit(1)
                                .accessibilityHidden(true)
                            PlayCardGridView(card: card, compact: true)
                        }
                        .frame(width: cardWidth)
                    }
                }
                .padding(.horizontal, 8)
            }
            .fixedSize(horizontal: false, vertical: true)
        }
        .padding(.bottom, 8)
    }
}

#Preview("Playing") {
    NavigationStack {
        PlayContent(state: PlayPreviews.playing, title: "Friday at St. Mary's", send: { _ in })
    }
}

#Preview("Landscape", traits: .landscapeLeft) {
    NavigationStack {
        PlayContent(state: PlayPreviews.playing, title: "Friday at St. Mary's", send: { _ in })
    }
}

#Preview("Save failed") {
    NavigationStack {
        PlayContent(state: PlayPreviews.saveFailed, title: "Friday at St. Mary's", send: { _ in })
    }
}

#Preview("All called") {
    NavigationStack {
        PlayContent(state: PlayPreviews.allCalled, title: "Friday at St. Mary's", send: { _ in })
    }
}

#Preview("First open") {
    NavigationStack {
        PlayContent(state: PlayPreviews.firstOpen, title: "Friday at St. Mary's", send: { _ in })
    }
}

#Preview("Bingo") {
    BingoView(bingo: PlayPreviews.bingo, onDismiss: {})
}

#Preview("Load error") {
    NavigationStack {
        PlayContent(state: PlayPreviews.loadFailed, title: nil, send: { _ in })
    }
}
