import org.gradle.api.Plugin
import org.gradle.api.Project

/** Applies Compose Multiplatform and the Compose compiler. The module configures its own Kotlin targets. */
class ComposeLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.compose")
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
    }
}
