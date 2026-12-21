import SwiftUI
import VisionKit

/// The system document camera (spec 006 AC-4): it takes several pages, each straightened, with "Retake" and "Save".
/// Its pages stay in memory and are never added to the photo library (AC-41).
struct DocumentCamera: UIViewControllerRepresentable {
    let onDone: ([UIImage]) -> Void
    let onCancel: () -> Void
    /// The camera stopped with an error: say it can't be used.
    let onFail: () -> Void

    func makeUIViewController(context: Context) -> VNDocumentCameraViewController {
        let camera = VNDocumentCameraViewController()
        camera.delegate = context.coordinator
        return camera
    }

    func updateUIViewController(_ camera: VNDocumentCameraViewController, context: Context) {}

    func makeCoordinator() -> Coordinator {
        Coordinator(onDone: onDone, onCancel: onCancel, onFail: onFail)
    }

    final class Coordinator: NSObject, VNDocumentCameraViewControllerDelegate {
        private let onDone: ([UIImage]) -> Void
        private let onCancel: () -> Void
        private let onFail: () -> Void

        init(onDone: @escaping ([UIImage]) -> Void, onCancel: @escaping () -> Void, onFail: @escaping () -> Void) {
            self.onDone = onDone
            self.onCancel = onCancel
            self.onFail = onFail
        }

        func documentCameraViewController(_ controller: VNDocumentCameraViewController, didFinishWith scan: VNDocumentCameraScan) {
            // In the order taken (AC-4).
            onDone((0..<scan.pageCount).map { scan.imageOfPage(at: $0) })
        }

        func documentCameraViewControllerDidCancel(_ controller: VNDocumentCameraViewController) {
            onCancel()
        }

        func documentCameraViewController(_ controller: VNDocumentCameraViewController, didFailWithError error: Error) {
            onFail()
        }
    }
}
