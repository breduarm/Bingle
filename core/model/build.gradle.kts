plugins {
    id("bingle.kmp.library")
}

// Pure domain types. Only the Kotlin stdlib and kotlinx-datetime (architecture rules).
kotlin {
    explicitApi()
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.datetime)
        }
    }
}
