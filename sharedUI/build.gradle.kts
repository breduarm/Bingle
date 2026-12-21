import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    id("bingle.compose.library")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
       namespace = "com.beam.bingle.sharedUI"
       compileSdk = libs.versions.android.compileSdk.get().toInt()
       minSdk = libs.versions.android.minSdk.get().toInt()
       compilerOptions {
           jvmTarget = JvmTarget.JVM_11
       }
       androidResources {
           enable = true
       }
       withHostTest {
           isIncludeAndroidResources = true
       }
       withDeviceTestBuilder {
           sourceSetTreeName = "test"
       }.configure {
           instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
       }
    }
    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.uiTooling)
            // Spec 006 AC-4: the import camera; pages stay in memory (ADR-0006).
            implementation(libs.androidx.camera.core)
            implementation(libs.androidx.camera.camera2)
            implementation(libs.androidx.camera.lifecycle)
            implementation(libs.androidx.camera.view)
        }
        commonMain.dependencies {
            api(project(":sharedLogic"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.androidx.navigation.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.androidx.activity.compose)
            implementation(libs.kotlinx.serialization.json)
        }
        // Spec 011: TranslationCompletenessTest reads the string files on the JVM.
        getByName("androidHostTest").dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlin.testJunit)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(libs.androidx.testRunner)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}

// Spec 011: TranslationCompletenessTest reads the iOS catalogs too. Declared as inputs, so a change made only in Xcode
// runs the test again instead of leaving it up to date.
tasks.matching { it.name == "testAndroidHostTest" }.configureEach {
    inputs.files(
        rootProject.file("iosApp/iosApp/Localizable.xcstrings"),
        rootProject.file("iosApp/iosApp/InfoPlist.xcstrings"),
        rootProject.file("androidApp/src/main/res/values/strings.xml"),
        rootProject.file("androidApp/src/main/res/values-es/strings.xml"),
    ).withPropertyName("translationFiles").optional()
}
