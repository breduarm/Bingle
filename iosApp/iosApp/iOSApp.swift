import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        BingleKoin.shared.start()
    }

    var body: some Scene {
        WindowGroup {
            AppNavigation()
        }
    }
}
