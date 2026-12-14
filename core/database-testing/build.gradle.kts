plugins {
    id("bingle.kmp.library")
}

// Test fakes of core/database's DAOs, shared by every module's commonTest (tech debt #9).
// Only test source sets may depend on this module.
kotlin {
    explicitApi()
    sourceSets {
        commonMain.dependencies {
            api(project(":core:database"))
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}
