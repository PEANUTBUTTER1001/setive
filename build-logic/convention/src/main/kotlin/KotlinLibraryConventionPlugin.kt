import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** Android에 의존하지 않는 순수 Kotlin 모듈 */
class KotlinLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.jvm")
        configureKotlin()
        dependencies { add("testImplementation", libs.findLibrary("test-junit").get()) }
    }
}
