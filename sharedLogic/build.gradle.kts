plugins {
    id("bingle.kmp.library")
    alias(libs.plugins.skie)
}

// iOS umbrella (ADR-0002): depends on every core/* and feature/* module, exports them into
// Shared.framework, and starts Koin. iOS links only this framework.
kotlin {
    targets.withType<org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget>().configureEach {
        binaries.framework {
            baseName = "Shared"
            isStatic = true
            binaryOption("bundleId", "com.beam.bingle.shared")
            export(project(":core:common"))
            export(project(":core:model"))
            export(project(":feature:games"))
        }
    }
    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            api(project(":core:model"))
            implementation(project(":core:database"))
            api(project(":feature:games"))
            api(libs.koin.core)
            implementation(libs.androidx.lifecycle.viewmodel)
        }
        commonTest.dependencies {
            implementation(libs.koin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
