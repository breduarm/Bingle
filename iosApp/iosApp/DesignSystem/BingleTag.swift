import SwiftUI

/// A small text tag, such as "Incomplete" or "Lucky numbers". The text carries the meaning, never the color alone.
struct BingleTag: View {
    let text: LocalizedStringKey
    var emphasized = false

    var body: some View {
        Text(text)
            .font(.caption.weight(.medium))
            .padding(.horizontal, 8)
            .padding(.vertical, 2)
            .background(
                emphasized ? BingleColors.emphasizedTagBackground : BingleColors.tagBackground,
                in: RoundedRectangle(cornerRadius: 6)
            )
    }
}
