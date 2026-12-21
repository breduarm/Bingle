import AVFoundation
import PhotosUI
import Shared
import SwiftUI
import UniformTypeIdentifiers
import VisionKit

/// Runs an import for a Game (spec 006): the source's picker or camera, the camera permission, the import itself as a
/// full-screen cover, and the message on return (AC-39). Set `source` to start one; it is set back to nil at once.
struct CardImport: ViewModifier {
    let gameId: String
    @Binding var source: ImportSource?

    @State private var isPickingPhotos = false
    @State private var photoItems: [PhotosPickerItem] = []
    @State private var isPickingPDF = false
    @State private var isCameraShown = false
    /// The camera's pages, handed to the import once the camera's cover is gone.
    @State private var cameraPages: [UIImage]?
    /// The camera failed while open: said once its cover is gone.
    @State private var cameraFailed = false
    /// The picked photos are being loaded: shown, and no other import starts meanwhile.
    @State private var photoLoading: Task<Void, Never>?
    @State private var isExplainingCamera = false
    @State private var isCameraUnavailable = false
    @State private var running: ImportRun?
    /// The PDF's security-scoped access, held until the import ends.
    @State private var scopedURL: URL?
    /// Shown on return, once the import's cover is gone.
    @State private var result: ImportResult?
    @State private var message: ImportMessage?

    func body(content: Content) -> some View {
        content
            .onChange(of: source) { _, source in
                guard let source else { return }
                self.source = nil
                start(source)
            }
            .photosPicker(isPresented: $isPickingPhotos, selection: $photoItems, maxSelectionCount: nil, selectionBehavior: .ordered, matching: .images)
            .onChange(of: photoItems) { _, items in
                guard !items.isEmpty else { return }
                photoItems = []
                photoLoading = Task { await openPhotos(items) }
            }
            .fileImporter(isPresented: $isPickingPDF, allowedContentTypes: [.pdf]) { picked in
                guard case .success(let url) = picked, running == nil else { return }
                // Read in place: nothing is copied (AC-41). Access ends when the import does.
                let scoped = url.startAccessingSecurityScopedResource()
                scopedURL = scoped ? url : nil
                open(IosImportPages.shared.pdf(url: url))
            }
            .fullScreenCover(isPresented: $isCameraShown, onDismiss: {
                if cameraFailed {
                    cameraFailed = false
                    isCameraUnavailable = true
                }
                guard let pages = cameraPages else { return }
                cameraPages = nil
                open(IosImportPages.shared.images(images: pages))
            }) {
                DocumentCamera(
                    onDone: { pages in
                        cameraPages = pages
                        isCameraShown = false
                    },
                    onCancel: { isCameraShown = false },
                    onFail: {
                        cameraFailed = true
                        isCameraShown = false
                    }
                )
                .ignoresSafeArea()
            }
            .fullScreenCover(item: $running, onDismiss: finish) { run in
                ImportFlowView(
                    model: run.model,
                    onClose: { running = nil },
                    onDone: { done in
                        result = done
                        running = nil
                    }
                )
            }
            // AC-8: why the camera is needed and how to allow it; Photos and PDF file stay in the menu.
            .alert("import_camera_permission_title", isPresented: $isExplainingCamera) {
                Button("action_open_settings") {
                    if let url = URL(string: UIApplication.openSettingsURLString) { UIApplication.shared.open(url) }
                }
                Button("action_not_now", role: .cancel) {}
            } message: {
                Text("import_camera_permission_body")
            }
            .alert("add_card_camera", isPresented: $isCameraUnavailable) {
                Button("action_ok", role: .cancel) {}
            } message: {
                Text("import_camera_unavailable")
            }
            .overlay(alignment: .top) { banner }
            .overlay {
                if photoLoading != nil {
                    ProgressView().controlSize(.large).padding(24).background(.regularMaterial, in: RoundedRectangle(cornerRadius: 12))
                }
            }
            // Left with photos still loading: stop, and let them go.
            .onDisappear {
                photoLoading?.cancel()
                photoLoading = nil
            }
    }

    private func start(_ source: ImportSource) {
        // One import at a time.
        guard running == nil, photoLoading == nil else { return }
        switch source {
        case .photos:
            isPickingPhotos = true
        case .pdf:
            isPickingPDF = true
        case .camera:
            openCamera()
        }
    }

    private func openCamera() {
        guard VNDocumentCameraViewController.isSupported else {
            isCameraUnavailable = true
            return
        }
        switch AVCaptureDevice.authorizationStatus(for: .video) {
        case .authorized:
            isCameraShown = true
        case .notDetermined:
            AVCaptureDevice.requestAccess(for: .video) { granted in
                Task { @MainActor in
                    if granted { isCameraShown = true } else { isExplainingCamera = true }
                }
            }
        default:
            isExplainingCamera = true
        }
    }

    /// The photos, in the order chosen (AC-5), loaded into memory only (AC-41).
    private func openPhotos(_ items: [PhotosPickerItem]) async {
        defer { photoLoading = nil }
        var images: [UIImage] = []
        for item in items {
            if Task.isCancelled { return }
            if let data = try? await item.loadTransferable(type: Data.self), let image = UIImage(data: data) {
                images.append(image)
            }
        }
        if Task.isCancelled { return }
        // None could be loaded: the import says it can't read them (AC-9).
        open(images.isEmpty ? ImportPages.companion.Unavailable : IosImportPages.shared.images(images: images))
    }

    private func open(_ pages: ImportPages) {
        guard running == nil else { return }
        running = ImportRun(model: ImportModel(gameId: gameId, pages: pages))
    }

    /// The import is gone: its pages are let go (AC-41), and the result is said (AC-39).
    private func finish() {
        scopedURL?.stopAccessingSecurityScopedResource()
        scopedURL = nil
        guard let result else { return }
        self.result = nil
        let shown = ImportMessage(text: Self.message(result))
        message = shown
        Task { @MainActor in
            // After VoiceOver has moved back to this screen, or it drops the announcement.
            try? await Task.sleep(for: .milliseconds(600))
            AccessibilityNotification.Announcement(shown.text).post()
            try? await Task.sleep(for: .seconds(4))
            if message?.id == shown.id { message = nil }
        }
    }

    @ViewBuilder
    private var banner: some View {
        if let message {
            Text(verbatim: message.text)
                .font(.subheadline.weight(.medium))
                .padding(.horizontal, 16)
                .padding(.vertical, 12)
                .background(.regularMaterial, in: Capsule())
                .padding(.top, 8)
                .onTapGesture { self.message = nil }
                .transition(.move(edge: .top).combined(with: .opacity))
        }
    }

    /// "3 cards and 1 lucky card added, 1 incomplete" (AC-39).
    static func message(_ result: ImportResult) -> String {
        let cards = String(localized: "import_done_cards \(result.regular)")
        let lucky = String(localized: "import_done_lucky \(result.lucky)")
        let what: String = if result.lucky == 0 {
            cards
        } else if result.regular == 0 {
            lucky
        } else {
            String(localized: "import_done_and \(cards) \(lucky)")
        }
        let added = String(localized: "import_done \(result.regular + result.lucky) \(what)")
        return result.incomplete == 0 ? added : added + String(localized: "import_done_incomplete \(result.incomplete)")
    }
}

/// What a finished import saved (AC-39).
struct ImportResult: Equatable {
    let regular: Int32
    let lucky: Int32
    let incomplete: Int32
}

private struct ImportRun: Identifiable {
    let id = UUID()
    /// Made once, when the import opens (it starts reading at once).
    let model: ImportModel
}

/// The banner's message; its own id, so a later message is never hidden by an earlier one's timer.
private struct ImportMessage: Equatable {
    let id = UUID()
    let text: String
}

extension View {
    /// Imports into Game `gameId` whenever `source` is set (spec 006).
    func cardImport(gameId: String, source: Binding<ImportSource?>) -> some View {
        modifier(CardImport(gameId: gameId, source: source))
    }
}
