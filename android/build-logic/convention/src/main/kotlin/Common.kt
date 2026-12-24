import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.KotlinBaseExtension

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.int(name: String): Int =
    findVersion(name).get().requiredVersion.toInt()

/** 앱과 라이브러리 모듈이 함께 쓰는 SDK·Java 설정 */
internal fun Project.configureAndroid(extension: CommonExtension) {
    val java = JavaVersion.toVersion(libs.int("java"))
    extension.compileSdk = libs.int("compileSdk")
    extension.defaultConfig.minSdk = libs.int("minSdk")
    extension.compileOptions.sourceCompatibility = java
    extension.compileOptions.targetCompatibility = java
    configureKotlin()
}

internal fun Project.configureKotlin() {
    extensions.configure<KotlinBaseExtension> { jvmToolchain(libs.int("java")) }
}
