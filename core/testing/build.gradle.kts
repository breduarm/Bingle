plugins {
    id("bingle.kmp.library")
}

kotlin {
    explicitApi()
    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            api(libs.kotlinx.coroutines.test)
        }
    }
}
