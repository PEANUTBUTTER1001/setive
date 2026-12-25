import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** 화면 모듈. 계산 규칙과 디자인 부품만 쓰고 다른 화면, 저장소, 타이머 구현은 알지 못함 */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("setive.android.library")
        pluginManager.apply("setive.android.compose")
        dependencies {
            add("implementation", project(":core:domain"))
            add("implementation", project(":core:designsystem"))
        }
    }
}
