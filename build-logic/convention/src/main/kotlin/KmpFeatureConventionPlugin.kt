import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * A feature module: a KMP library with the shared ViewModel, coroutines and Koin, and the
 * core modules every feature uses. Features never depend on other features.
 */
class KmpFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("bingle.kmp.library")

        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.getByName("commonMain").dependencies {
                implementation(project(":core:common"))
                implementation(project(":core:model"))
                implementation(libs.lib("kotlinx-coroutines-core"))
                implementation(libs.lib("androidx-lifecycle-viewmodel"))
                implementation(libs.lib("koin-core"))
            }
            sourceSets.getByName("commonTest").dependencies {
                implementation(project(":core:testing"))
                implementation(libs.lib("kotlinx-coroutines-test"))
                implementation(libs.lib("turbine"))
                implementation(libs.lib("koin-test"))
            }
        }
    }
}
