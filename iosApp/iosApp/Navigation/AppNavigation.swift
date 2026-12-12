import SwiftUI

/// App-level navigation. Features expose views; only this layer navigates between them.
struct AppNavigation: View {
    var body: some View {
        NavigationStack {
            // Placeholder until spec 001 adds the Home view.
            Text("app_name")
                .font(.largeTitle)
        }
    }
}

#Preview {
    AppNavigation()
}
