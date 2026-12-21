import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeTest

plugins {
    id("bingle.kmp.feature")
}

kotlin {
    // Records the ML Kit fixtures of the sample tests, on a device or emulator, by hand (plan 006, approval item 7):
    // ./gradlew :feature:cards:connectedAndroidDeviceTest. Not part of /verify.
    (this as ExtensionAware).extensions.getByType<KotlinMultiplatformAndroidLibraryTarget>().withDeviceTest {
        instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:database"))
        }
        androidMain.dependencies {
            // On-device OCR, Latin model bundled (ADR-0006).
            implementation(libs.mlkit.textRecognition)
        }
        getByName("androidDeviceTest") {
            // The samples themselves, read in place as test resources.
            resources.srcDir(rootDir.resolve("docs/references/bingo-cards"))
            dependencies {
                implementation(libs.androidx.testRunner)
                implementation(libs.androidx.testExt.junit)
                implementation(libs.kotlinx.coroutines.test)
            }
        }
        commonTest.dependencies {
            implementation(project(":core:database-testing"))
            // Tests only: reads the samples' expected.json and the OCR fixtures (plan 006, approval item 4).
            implementation(libs.kotlinx.serialization.json)
        }
    }
}

/**
 * Spec 006 AC-44: the sample tests read `docs/references/bingo-cards/` (each sample's `expected.json`) and the recorded
 * OCR fixtures in place, so the samples stay the single source of truth. The tests get the repository's root here; the
 * iOS simulator can read the host's files, and SIMCTL_CHILD_ passes a variable into it.
 */
tasks.withType<Test>().configureEach { systemProperty("bingle.repoRoot", rootDir.absolutePath) }
tasks.withType<KotlinNativeTest>().configureEach { environment("SIMCTL_CHILD_BINGLE_REPO_ROOT", rootDir.absolutePath) }
