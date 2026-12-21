import SwiftUI

/// Where an import's pages come from (spec 006 AC-4 to AC-6).
enum ImportSource {
    case camera, photos, pdf
}

/// "Add card" and "Add lucky card": one menu with "Enter manually", "Camera", "Photos" and "PDF file" (spec 006 AC-1).
/// "Enter manually" opens the editor of the section's kind; an import finds each Card's kind itself.
struct AddCardMenu<Label: View>: View {
    let onManual: () -> Void
    let onImport: (ImportSource) -> Void
    @ViewBuilder let label: () -> Label

    var body: some View {
        Menu {
            Button("add_card_manual", systemImage: "keyboard", action: onManual)
            Button("add_card_camera", systemImage: "camera") { onImport(.camera) }
            Button("add_card_photos", systemImage: "photo.on.rectangle") { onImport(.photos) }
            Button("add_card_pdf", systemImage: "doc") { onImport(.pdf) }
        } label: {
            label()
        }
    }
}

#Preview {
    NavigationStack {
        Text(verbatim: "")
            .toolbar {
                ToolbarItem(placement: .primaryAction) {
                    AddCardMenu(onManual: {}, onImport: { _ in }) { Text("action_add_card") }
                }
            }
    }
}
