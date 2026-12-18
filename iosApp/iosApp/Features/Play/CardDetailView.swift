import SwiftUI
import Shared

/// Card detail (spec 013 AC-9 to AC-16), pushed over Play while `state.cardDetail` is set: the Card at full width with
/// its marks and glowing won Cells, its wins, then "Edit" and "Delete". Back closes it (AC-11). Play keeps owning the
/// Bingo! cover, which shows over this screen (AC-13), and the Card editor (`onEdit`).
struct CardDetailView: View {
    let detail: CardDetailUi
    let send: (PlayEvent) -> Void
    let onEdit: (_ cardId: String) -> Void

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    /// The Card's letter header and its gap, which sit above the square of Cells.
    @ScaledMetric(relativeTo: .headline) private var headerAllowance: CGFloat = 32

    var body: some View {
        GeometryReader { geometry in
            if geometry.size.width > geometry.size.height && geometry.size.width >= 560 {
                // Landscape: the Card as tall as the screen allows (its letter header included), the rest beside it.
                HStack(alignment: .top, spacing: 24) {
                    PlayCardGridView(card: detail.card)
                        .frame(width: max(0, min(geometry.size.height - headerAllowance, geometry.size.width / 2, 480)))
                    ScrollView { info }
                }
            } else {
                ScrollView {
                    VStack(spacing: 24) {
                        // Full width on a phone; capped on an iPad.
                        PlayCardGridView(card: detail.card).frame(maxWidth: 480)
                        info
                    }
                }
            }
        }
        // Outside the reader, so its size is what is left for the content.
        .padding()
        .navigationTitle(Text(verbatim: PlayText.cardTitle(detail.card)))
        .navigationBarTitleDisplayMode(.inline)
        // Nothing else happens while it deletes.
        .navigationBarBackButtonHidden(detail.isDeleting)
        // AC-14: asks to confirm; no undo.
        .alert(
            "editor_delete_title",
            isPresented: Binding(get: { detail.deletePromptOpen && !detail.isDeleting }, set: { _ in })
        ) {
            Button("action_delete", role: .destructive) { send(PlayEventConfirmDeleteCard.shared) }
            Button("action_cancel", role: .cancel) { send(PlayEventCancelDeleteCard.shared) }
        } message: {
            Text("editor_delete_body")
        }
    }

    /// The wins, then "Edit" and "Delete".
    private var info: some View {
        VStack(alignment: .leading, spacing: 24) {
            if !detail.wins.isEmpty {
                VStack(alignment: .leading, spacing: 8) {
                    Text("card_detail_wins").font(.headline).accessibilityAddTraits(.isHeader)
                    // "Single line · B-7", in the order they were won (AC-10).
                    ForEach(detail.wins, id: \.self) { win in
                        Text("card_detail_win \(BingleText.patternName(win.patternName, lucky: win.isLucky)) \(PlayText.call(win.call))")
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            // Side by side, or stacked at the accessibility text sizes so neither label wraps word by word.
            let layout = dynamicTypeSize.isAccessibilitySize ? AnyLayout(VStackLayout(spacing: 16)) : AnyLayout(HStackLayout(spacing: 16))
            layout {
                Button { onEdit(detail.card.id) } label: {
                    Text("card_detail_edit").frame(maxWidth: .infinity, minHeight: 44)
                }
                Button(role: .destructive) { send(PlayEventOpenDeleteCard.shared) } label: {
                    Text("card_detail_delete").frame(maxWidth: .infinity, minHeight: 44)
                }
            }
            .buttonStyle(.bordered)
            .controlSize(.large)
            .disabled(detail.isDeleting)
        }
    }
}

#Preview("Card detail") {
    NavigationStack {
        CardDetailView(detail: PlayPreviews.cardDetail, send: { _ in }, onEdit: { _ in })
    }
}

#Preview("Card detail landscape", traits: .landscapeLeft) {
    NavigationStack {
        CardDetailView(detail: PlayPreviews.cardDetail, send: { _ in }, onEdit: { _ in })
    }
}
