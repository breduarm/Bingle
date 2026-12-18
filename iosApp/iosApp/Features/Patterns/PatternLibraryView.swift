import SwiftUI
import Shared

struct PatternLibraryView: View {
    @State private var model = PatternLibraryModel()
    let onNewPattern: () -> Void
    let onOpenPattern: (String) -> Void
    let onNewLuckyPattern: () -> Void

    var body: some View {
        PatternLibraryContent(state: model.state, onNewPattern: onNewPattern, onOpenPattern: onOpenPattern, onNewLuckyPattern: onNewLuckyPattern)
            .task { await model.observe() }
    }
}

/// Built-ins first, then the user's own by name, or an empty state (spec 005 AC-3 to AC-7). Then the "Lucky numbers"
/// section: the lucky built-ins, the user's lucky Patterns and "New lucky pattern" (spec 014 AC-30). Stateless and previewable.
struct PatternLibraryContent: View {
    let state: PatternLibraryUiState
    let onNewPattern: () -> Void
    let onOpenPattern: (String) -> Void
    let onNewLuckyPattern: () -> Void

    var body: some View {
        content
            .navigationTitle("patterns_title")
            .toolbar {
                // Always offered once the screen has settled, after a read error too (AC-5).
                if !isLoading {
                    ToolbarItem(placement: .primaryAction) {
                        Button("patterns_new", action: onNewPattern)
                    }
                }
            }
    }

    private var isLoading: Bool {
        if case .loading = onEnum(of: state) { true } else { false }
    }

    @ViewBuilder
    private var content: some View {
        switch onEnum(of: state) {
        case .loading:
            Color.clear // Local reads are near-instant: no spinner to flash.
        case .error:
            ContentUnavailableView("patterns_error", systemImage: "exclamationmark.triangle")
        case .content(let content):
            List {
                Section("patterns_section_builtin") {
                    ForEach(content.builtIns, id: \.id) { row in PatternRow(row: row) }
                }
                Section("patterns_section_custom") {
                    if content.custom.isEmpty {
                        emptyCustom
                    } else {
                        ForEach(content.custom, id: \.id) { row in
                            Button { onOpenPattern(row.id) } label: { PatternRow(row: row) }
                                .foregroundStyle(.primary)
                        }
                    }
                }
                Section("card_tag_lucky") {
                    ForEach(content.luckyBuiltIns, id: \.id) { row in PatternRow(row: row) }
                    ForEach(content.lucky, id: \.id) { row in
                        Button { onOpenPattern(row.id) } label: { PatternRow(row: row) }
                            .foregroundStyle(.primary)
                    }
                    Button("action_new_lucky_pattern", systemImage: "plus", action: onNewLuckyPattern)
                        .frame(minHeight: 48)
                }
            }
        }
    }

    /// Explains what a custom Pattern is for, with the "New pattern" action (AC-4).
    private var emptyCustom: some View {
        VStack(spacing: 8) {
            Text("patterns_empty_title").font(.headline)
            Text("patterns_empty_body").font(.subheadline).foregroundStyle(.secondary)
            Button("patterns_new", action: onNewPattern).buttonStyle(.bordered).padding(.top, 4)
        }
        .multilineTextAlignment(.center)
        .frame(maxWidth: .infinity)
        .padding(.vertical, 16)
    }
}

/// A built-in is tagged and not tappable: it can't be edited or deleted (AC-6).
private struct PatternRow: View {
    let row: PatternRowUi

    var body: some View {
        let name = BingleText.patternName(row.name)
        HStack(spacing: 16) {
            // The name follows, so VoiceOver reads "Letter T, 9 cells" once, as in the picker.
            PatternPreview(cells: Set(row.cells.map { $0.int32Value }))
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                Text(verbatim: name).font(.headline).lineLimit(1)
                Text("pattern_cell_count \(row.cellCount)").font(.subheadline).foregroundStyle(.secondary)
            }
            Spacer()
            if row.isBuiltIn {
                BingleTag(text: "patterns_tag_builtin")
            }
        }
        .frame(minHeight: 48)
        .contentShape(Rectangle())
        .accessibilityElement(children: .combine)
    }
}

// Previews. The states are built by hand: the rules that produce them live in the shared ViewModel.

private func previewRow(_ id: String, _ name: PatternName, _ cells: [Int32], builtIn: Bool, lucky: Bool = false) -> PatternRowUi {
    PatternRowUi(id: id, name: name, cells: cells.map { KotlinInt(int: $0) }, cellCount: Int32(cells.count), isBuiltIn: builtIn, isLucky: lucky)
}

private let previewBuiltIns = [
    previewRow("single_line", PatternNameBuiltIn(pattern: .singleLine), [0, 1, 2, 3, 4], builtIn: true),
    previewRow("four_corners", PatternNameBuiltIn(pattern: .fourCorners), [0, 4, 20, 24], builtIn: true),
    previewRow("x", PatternNameBuiltIn(pattern: .x), [0, 4, 6, 8, 12, 16, 18, 20, 24], builtIn: true),
    previewRow("blackout", PatternNameBuiltIn(pattern: .blackout), Array(0..<25), builtIn: true),
]

#Preview("Content") {
    NavigationStack {
        PatternLibraryContent(
            state: PatternLibraryUiStateContent(
                builtIns: previewBuiltIns,
                custom: [
                    previewRow("t", PatternNameCustom(text: "Letter T"), [0, 1, 2, 3, 4, 7, 12, 17, 22], builtIn: false),
                    previewRow("p", PatternNameCustom(text: "Postage stamp, top left and a long name"), [0, 1, 5, 6], builtIn: false),
                ],
                luckyBuiltIns: [
                    previewRow("lucky_plus", PatternNameCustom(text: "+"), [2, 7, 10, 11, 13, 14, 17, 22], builtIn: true, lucky: true),
                ],
                lucky: [
                    previewRow("l", PatternNameCustom(text: "Corners and center"), [0, 4, 12, 20, 24], builtIn: false, lucky: true),
                ]
            ),
            onNewPattern: {},
            onOpenPattern: { _ in },
            onNewLuckyPattern: {}
        )
    }
}

#Preview("Empty") {
    NavigationStack {
        PatternLibraryContent(
            state: PatternLibraryUiStateContent(builtIns: previewBuiltIns, custom: [], luckyBuiltIns: [], lucky: []),
            onNewPattern: {},
            onOpenPattern: { _ in },
            onNewLuckyPattern: {}
        )
    }
}

#Preview("Error") {
    NavigationStack {
        PatternLibraryContent(state: PatternLibraryUiStateError.shared, onNewPattern: {}, onOpenPattern: { _ in }, onNewLuckyPattern: {})
    }
}
