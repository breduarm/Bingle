import Shared
import SwiftUI

/// One import, as a full-screen cover so no swipe can skip the discard prompt (AC-33): reading, then the review,
/// "Confirm import", with each Card's editor over it (spec 006 AC-9 to AC-40).
struct ImportFlowView: View {
    /// Made once, when the import opens: its ViewModel starts reading as it is made, so a view update must not make another.
    let model: ImportModel
    /// The Card being reviewed in the editor, if any.
    @State private var editing: ImportEditTarget?
    let onClose: () -> Void
    let onDone: (ImportResult) -> Void

    var body: some View {
        NavigationStack {
            ImportContent(
                state: model.state,
                region: model.region,
                send: model.send,
                onOpenCard: { key in
                    // Ignore a second tap while the editor is already opening.
                    guard editing == nil else { return }
                    editing = ImportEditTarget(key: key, editor: CardEditorModel(gameId: model.gameId, session: model.session, key: key))
                }
            )
        }
        .task { await model.observeState() }
        .task { await model.observeEffects(onClose: onClose, onDone: onDone) }
        .fullScreenCover(item: $editing) { target in
            CardEditorView(model: target.editor, region: model.region(target.key)) {
                editing = nil
            }
        }
    }
}

private struct ImportEditTarget: Identifiable {
    let key: Int32
    /// Made once per opening, like the import's model.
    let editor: CardEditorModel
    var id: Int32 { key }
}

/// Stateless and previewable.
struct ImportContent: View {
    let state: ImportUiState
    var region: (Int32) -> UIImage? = { _ in nil }
    let send: (ImportEvent) -> Void
    var onOpenCard: (Int32) -> Void = { _ in }

    var body: some View {
        switch onEnum(of: state) {
        case .processing(let processing):
            ImportProcessingView(state: processing, send: send)
        case .cantRead:
            message(title: "import_cant_read_title", body: "import_cant_read_body", systemImage: "doc.badge.exclamationmark")
        case .noCards:
            message(title: "import_no_cards_title", body: "import_no_cards_body", systemImage: "rectangle.dashed")
        case .review(let review):
            ImportReviewView(state: review, region: region, send: send, onOpenCard: onOpenCard)
        }
    }

    /// AC-9, AC-13: nothing was imported; "Try again" returns to where the import started, to choose again.
    private func message(title: LocalizedStringKey, body: LocalizedStringKey, systemImage: String) -> some View {
        ContentUnavailableView {
            Label(title, systemImage: systemImage)
        } description: {
            Text(body)
        } actions: {
            Button("action_try_again") { send(ImportEventLeave.shared) }
                .buttonStyle(.borderedProminent)
        }
        .toolbar {
            ToolbarItem(placement: .cancellationAction) {
                Button("action_close") { send(ImportEventLeave.shared) }
            }
        }
    }
}

/// AC-10, AC-11: "Page 2 of 5", the Cards found so far, and "Cancel".
private struct ImportProcessingView: View {
    let state: ImportUiStateProcessing
    let send: (ImportEvent) -> Void

    var body: some View {
        VStack(spacing: 16) {
            Text("import_processing_title").font(.title3.bold())
            if state.pageCount > 0 {
                ProgressView(value: Double(state.page), total: Double(state.pageCount))
                Text("import_processing_page \(max(state.page, 1)) \(state.pageCount)")
                    .foregroundStyle(.secondary)
            } else {
                ProgressView()
            }
            Text("import_processing_cards_found \(state.cardsFound)")
        }
        .padding(32)
        .accessibilityElement(children: .combine)
        // AC-46: VoiceOver hears each page as it is read (Android uses a live region).
        .onChange(of: state.page) { _, page in
            guard page > 0 else { return }
            let text = [
                String(localized: "import_processing_page \(page) \(state.pageCount)"),
                String(localized: "import_processing_cards_found \(state.cardsFound)"),
            ].joined(separator: ", ")
            AccessibilityNotification.Announcement(text).post()
        }
        .toolbar {
            ToolbarItem(placement: .cancellationAction) {
                Button("action_cancel") { send(ImportEventCancel.shared) }
            }
        }
    }
}

/// "Confirm import" (AC-25 to AC-40).
private struct ImportReviewView: View {
    let state: ImportUiStateReview
    let region: (Int32) -> UIImage?
    let send: (ImportEvent) -> Void
    let onOpenCard: (Int32) -> Void

    var body: some View {
        List {
            Section {
                Text(verbatim: summary).font(.headline)
                // AC-34.
                if !state.canSaveAll {
                    Text("import_nothing_to_save").foregroundStyle(.secondary)
                }
            }
            section("detail_cards_title", cards: state.regular, lucky: false)
            section("card_tag_lucky", cards: state.lucky, lucky: true)
        }
        .navigationTitle("import_review_title")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            // Asks before discarding (AC-33).
            ToolbarItem(placement: .cancellationAction) {
                Button("action_close") { send(ImportEventLeave.shared) }
                    .disabled(state.isSaving)
            }
        }
        .safeAreaInset(edge: .bottom) {
            Button { send(ImportEventSaveAll.shared) } label: {
                Text("import_save_all \(Int32(state.regular.count + state.lucky.count))")
                    .frame(maxWidth: .infinity, minHeight: 48)
            }
            .buttonStyle(.borderedProminent)
            .controlSize(.large)
            .disabled(!state.canSaveAll || state.isSaving)
            .padding()
            .background(.bar)
        }
        .disabled(state.isSaving)
        .modifier(ImportDialogs(state: state, send: send))
    }

    /// "30 cards, 2 lucky cards, 5 to check" (AC-25).
    private var summary: String {
        var parts = [
            String(localized: "import_summary_regular \(state.summary.regular)"),
            String(localized: "import_summary_lucky \(state.summary.lucky)"),
        ]
        if state.summary.toCheck > 0 {
            parts.append(String(localized: "import_summary_to_check \(state.summary.toCheck)"))
        }
        return parts.joined(separator: ", ")
    }

    @ViewBuilder
    private func section(_ title: LocalizedStringKey, cards: [ImportCardUi], lucky: Bool) -> some View {
        if !cards.isEmpty {
            Section {
                ForEach(cards, id: \.key) { card in
                    ImportCardRow(card: card, lucky: lucky, region: region(card.key), send: send) {
                        onOpenCard(card.key)
                    }
                }
            } header: {
                Text(title)
            }
        }
    }
}

/// The review's prompts. Each alert closes only through its buttons, and each one sends its own event.
private struct ImportDialogs: ViewModifier {
    let state: ImportUiStateReview
    let send: (ImportEvent) -> Void

    private var dialog: ImportDialog? { state.dialog }

    private var discard: ImportDialogConfirmDiscard? {
        guard let dialog, case .confirmDiscard(let it) = onEnum(of: dialog) else { return nil }
        return it
    }

    private var duplicates: ImportDialogDuplicates? {
        guard let dialog, case .duplicates(let it) = onEnum(of: dialog) else { return nil }
        return it
    }

    private var fixUnreadable: ImportDialogFixUnreadable? {
        guard let dialog, case .fixUnreadable(let it) = onEnum(of: dialog) else { return nil }
        return it
    }

    private var namePrompt: ImportDialogNameLuckyPattern? {
        guard let dialog, case .nameLuckyPattern(let it) = onEnum(of: dialog) else { return nil }
        return it
    }

    private func shown(_ isShown: Bool) -> Binding<Bool> {
        Binding(get: { isShown }, set: { _ in })
    }

    func body(content: Content) -> some View {
        content
            // AC-33.
            .alert(Text("import_discard_title \(discard?.count ?? 0)"), isPresented: shown(discard != nil)) {
                Button("action_discard", role: .destructive) { send(ImportEventDiscard.shared) }
                Button("action_keep_reviewing", role: .cancel) { send(ImportEventKeepReviewing.shared) }
            } message: {
                Text("import_discard_body")
            }
            // AC-38.
            .alert("import_duplicates_title", isPresented: shown(duplicates != nil)) {
                Button("action_save_anyway") { send(ImportEventSaveAnyway.shared) }
                Button("action_skip_duplicates") { send(ImportEventSkipDuplicates.shared) }
                Button("action_keep_reviewing", role: .cancel) { send(ImportEventKeepReviewing.shared) }
            } message: {
                Text("import_duplicates_body \(duplicates?.count ?? 0)")
            }
            // AC-31: a Cell that couldn't be read is typed first.
            .alert("import_fix_unreadable_title", isPresented: shown(fixUnreadable != nil)) {
                Button("action_ok", role: .cancel) { send(ImportEventKeepReviewing.shared) }
            } message: {
                Text("import_fix_unreadable_body \(fixUnreadable?.count ?? 0)")
            }
            // AC-40: nothing was saved; the review stays.
            .alert("import_save_failed_title", isPresented: shown(state.saveFailed && dialog == nil)) {
                Button("action_ok", role: .cancel) { send(ImportEventErrorShown.shared) }
            } message: {
                Text("import_save_failed_body")
            }
            // AC-31, spec 014 AC-12: a swipe down is "Keep reviewing".
            .sheet(isPresented: Binding(get: { namePrompt != nil }, set: { if !$0, namePrompt != nil { send(ImportEventKeepReviewing.shared) } })) {
                if let namePrompt {
                    NameLuckyPatternSheet(
                        name: namePrompt.name,
                        problem: namePrompt.problem,
                        isSaving: false,
                        onNameChange: { send(ImportEventPatternNameChanged(name: $0)) },
                        onConfirm: { send(ImportEventConfirmPatternName.shared) },
                        onDismiss: { send(ImportEventKeepReviewing.shared) },
                        dismissLabel: "action_keep_reviewing"
                    )
                }
            }
    }
}

// Previews. The states are built by hand: the rules that produce them live in the shared ViewModel.

#Preview("Reading") {
    NavigationStack { ImportContent(state: ImportUiStateProcessing(page: 2, pageCount: 8, cardsFound: 9), send: { _ in }) }
}

#Preview("No cards") {
    NavigationStack { ImportContent(state: ImportUiStateNoCards.shared, send: { _ in }) }
}

#Preview("Can't read") {
    NavigationStack { ImportContent(state: ImportUiStateCantRead.shared, send: { _ in }) }
}

#Preview("Review") {
    NavigationStack { ImportContent(state: previewReview(), send: { _ in }) }
}

#Preview("Discard prompt") {
    NavigationStack { ImportContent(state: previewReview(dialog: ImportDialogConfirmDiscard(count: 3)), send: { _ in }) }
}
