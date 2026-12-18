import SwiftUI

/// The four setup steps of a new Game (spec 012, spec 014 AC-1).
enum SetupStepUi: Int32, CaseIterable {
    case game = 1
    case cards = 2
    case luckyCards = 3
    case patterns = 4

    var title: LocalizedStringKey {
        switch self {
        case .game: "setup_step_game"
        case .cards: "setup_step_cards"
        case .luckyCards: "setup_step_lucky"
        case .patterns: "setup_step_patterns"
        }
    }

    fileprivate var titleText: String {
        switch self {
        case .game: String(localized: "setup_step_game")
        case .cards: String(localized: "setup_step_cards")
        case .luckyCards: String(localized: "setup_step_lucky")
        case .patterns: String(localized: "setup_step_patterns")
        }
    }
}

/// "Step 2 of 4 · Cards" with one bar per step (spec 012 AC-5). VoiceOver reads it as one heading,
/// "Step 2 of 4, Cards".
struct SetupStepIndicator: View {
    let step: SetupStepUi
    private let count = Int32(SetupStepUi.allCases.count)

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 8) {
                ForEach(SetupStepUi.allCases, id: \.self) { bar in
                    Capsule()
                        .fill(bar.rawValue <= step.rawValue ? Color.accentColor : Color.secondary.opacity(0.25))
                        .frame(height: 6)
                }
            }
            Text("setup_step_progress \(step.rawValue) \(count)")
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(.secondary)
            Text(step.title)
                .font(.title2.bold())
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(Text("setup_step_description \(step.rawValue) \(count) \(step.titleText)"))
        .accessibilityAddTraits(.isHeader)
    }
}

#Preview {
    VStack(spacing: 32) {
        SetupStepIndicator(step: .game)
        SetupStepIndicator(step: .cards)
        SetupStepIndicator(step: .luckyCards)
        SetupStepIndicator(step: .patterns)
    }
    .padding()
}
