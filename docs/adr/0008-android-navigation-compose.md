# ADR-0008: Use Compose Navigation with type-safe routes on Android

- **Status:** Accepted (2026-12-12)
- **Date:** 2026-12-12
- **Deciders:** Bryan Armijos

## Context
Spec 001 brings the first multi-screen flow: Home → Create game → Game detail, with back handling and a result (the new Game's ID) that decides the next screen. Later specs add Cards, Play, History and Settings. The [architecture rules](../standards/architecture-rules.md) say features expose screens and only the app layer navigates between them. iOS navigates natively with `NavigationStack` ([ADR-0001](0001-native-swiftui-shared-logic.md)), so this decision covers Android (`sharedUI`) only.

## Options considered
1. **JetBrains Compose Navigation (`navigation-compose`) with `@Serializable` route types.** The multiplatform port of AndroidX Navigation. Type-safe arguments, back stack and system back built in, and well known to agents. Needs the kotlinx-serialization plugin.
2. **Navigation 3.** Back stack as plain state that the app owns. Newer, with less multiplatform maturity and fewer examples so far.
3. **Hand-rolled state-based navigation.** No dependency, but back gestures, saved state and deep links would all be ours to build.

## Decision
Option 1. Routes are `@Serializable` types declared in the app layer (`sharedUI/ui/navigation`), and `BingleNavHost` wires feature screens together.

## Consequences
- Type-safe arguments (e.g. `GameDetail(id)`) and the platform back gesture come for free.
- Adds `navigation-compose`, `kotlinx-serialization-json` and the serialization compiler plugin to `sharedUI`.
- Navigation stays out of shared ViewModels: they emit effects (e.g. "navigate to detail of Game X"), and each platform's navigation layer acts on them.
- Revisit if Navigation 3 becomes the standard multiplatform choice.
