plugins {
    `kotlin-dsl`
}

group = "com.beam.bingle.buildlogic"

dependencies {
    compileOnly(libs.gradlePlugin.kotlin)
    compileOnly(libs.gradlePlugin.android)
    compileOnly(libs.gradlePlugin.compose)
    compileOnly(libs.gradlePlugin.composeCompiler)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "bingle.kmp.library"
            implementationClass = "KmpLibraryConventionPlugin"
        }
        register("kmpFeature") {
            id = "bingle.kmp.feature"
            implementationClass = "KmpFeatureConventionPlugin"
        }
        register("composeLibrary") {
            id = "bingle.compose.library"
            implementationClass = "ComposeLibraryConventionPlugin"
        }
    }
}
