plugins {
    id("bingle.kmp.library")
}

kotlin {
    explicitApi()
    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            api(libs.kotlinx.coroutines.test)
            api(libs.kotlin.test) // MainDispatcherTest uses @BeforeTest and @AfterTest
        }
        androidMain.dependencies {
            // The JUnit actuals of those annotations on Android (approved 2026-12-13, test-only).
            api(libs.kotlin.testJunit)
        }
    }
}
