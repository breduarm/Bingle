import SwiftUI

/// A small tag for text that is not a catalog key (a Call, a won Pattern). The text carries the meaning.
struct BingleTextTag: View {
    let text: String
    var emphasized = false

    var body: some View {
        Text(verbatim: text)
            .font(.caption.weight(.medium))
            .padding(.horizontal, 8)
            .padding(.vertical, 2)
            .background(emphasized ? BingleColors.wonTagBackground : BingleColors.tagBackground, in: RoundedRectangle(cornerRadius: 6))
    }
}
