import Observation
import Shared
import UIKit

/// Owns the shared `ImportViewModel` of one import, mirrors its state, and forwards events (spec 006).
@MainActor
@Observable
final class ImportModel {
    private(set) var state: ImportUiState
    let gameId: String

    @ObservationIgnored private let store = CardsViewModelStore()
    @ObservationIgnored private let viewModel: ImportViewModel
    /// Each Card's printed region, made once, not on each appearance of its row (AC-25a). Memory only (AC-41).
    @ObservationIgnored private var regions: [Int32: UIImage] = [:]

    /// Reading starts at once (AC-10).
    init(gameId: String, pages: ImportPages) {
        self.gameId = gameId
        viewModel = store.importer(gameId: gameId, pages: pages, regularPatternNames: BingleText.builtInPatternNames)
        state = viewModel.uiState.value
    }

    /// Shared with the editor of one of its Cards, whose "Done" writes into it (AC-28).
    var session: ImportSession { viewModel.session }

    func region(_ key: Int32) -> UIImage? {
        if let made = regions[key] { return made }
        guard let image = viewModel.regionImage(key: key) else { return nil }
        let made = IosImportPages.shared.uiImage(image: image)
        regions[key] = made
        return made
    }

    func observeState() async {
        for await state in viewModel.uiState {
            self.state = state
        }
    }

    func observeEffects(onClose: () -> Void, onDone: (ImportResult) -> Void) async {
        for await effect in viewModel.effects {
            switch onEnum(of: effect) {
            case .close:
                onClose()
            case .done(let done):
                onDone(ImportResult(regular: done.regular, lucky: done.lucky, incomplete: done.incomplete))
            }
        }
    }

    func send(_ event: ImportEvent) {
        viewModel.onEvent(event: event)
    }

    deinit {
        store.clear()
    }
}
