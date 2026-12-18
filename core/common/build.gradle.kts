plugins {
    id("bingle.kmp.library")
}

kotlin {
    explicitApi()
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
            // PatternNameRules (spec 014 plan): core/* may depend on core/model.
            implementation(project(":core:model"))
        }
    }
}
