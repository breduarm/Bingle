# iosApp — Agent Notes

The SwiftUI app. It is a thin native UI over the shared Kotlin ViewModels. The full rules are in [docs/standards/swift.md](../docs/standards/swift.md).

- The Kotlin code arrives as the static `Shared` umbrella framework (`import Shared`), with SKIE interop ([ADR-0005](../docs/adr/0005-skie-for-swift-interop.md)). It is built by the Xcode run-script phase `./gradlew :sharedLogic:embedAndSignAppleFrameworkForXcode`. Never remove that phase.
- Koin is started in `iOSApp.init` with `BingleKoin.shared.start()`.
- The `iosApp` group is file-system-synchronized: Swift files added under `iosApp/iosApp/` join the target without editing `project.pbxproj`.
- After changing Kotlin code, rebuild the iOS app so the framework is regenerated. Swift sees Kotlin API changes only after a rebuild.
- No business logic in Swift. If you find yourself writing a rule (validation, marking, parsing), move it into Kotlin `commonMain`.
- **Stop and ask** before editing `iosApp.xcodeproj/project.pbxproj`, signing or team settings, `Info.plist` permissions (camera, photos), or `Configuration/Config.xcconfig`.
- New screens go in `iosApp/iosApp/Features/<Feature>/<Screen>View.swift`.
- Build: `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -destination 'platform=iOS Simulator,name=<device>' build` (run it from the repo root).
