import SwiftUI

/// Settings (spec 005 AC-2): one "Patterns" entry for now. UI only, with no model. Back returns to Home.
struct SettingsView: View {
    let onOpenPatterns: () -> Void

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
        }
        .navigationTitle("settings_title")
    }
}

#Preview {
    NavigationStack { SettingsView(onOpenPatterns: {}) }
}
