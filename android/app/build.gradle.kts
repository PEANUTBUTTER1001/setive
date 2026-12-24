plugins {
    id("setive.android.application")
    id("setive.android.compose")
    id("setive.android.hilt")
}

android {
    namespace = "com.setive.app"

    defaultConfig {
        applicationId = "com.setive.app"
        versionCode = 1
        versionName = "1.0.0"
    }

    testOptions.unitTests {
        isIncludeAndroidResources = true
        all {
            // 기준 그림은 prototype/test/ref.mjs로 만듦. 결과 그림은 build/screens에 저장
            it.systemProperty("setive.reference", rootDir.resolve("../prototype/baseline/screens").path)
            it.systemProperty("setive.screens", layout.buildDirectory.dir("screens").get().asFile.path)
            it.systemProperty("roborazzi.test.record", "true")
            it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
            it.inputs.dir(rootDir.resolve("../prototype/baseline/screens"))
            it.maxHeapSize = "3g"
            it.maxParallelForks = 5
        }
    }
    // 화면 비교와 프로토타입 자료 읽기는 다른 모듈의 시험 도구를 함께 씀
    sourceSets {
        named("test") {
            kotlin.directories.add(rootDir.resolve("core/designsystem/src/screentest/java").path)
            kotlin.directories.add(rootDir.resolve("core/data/src/prototype/kotlin").path)
        }
    }
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:data"))
    implementation(project(":core:timer"))
    implementation(project(":core:designsystem"))
    implementation(project(":feature:workout"))
    implementation(project(":feature:routine"))
    implementation(project(":feature:exercise"))
    implementation(project(":feature:history"))
    implementation(project(":feature:settings"))
    implementation(libs.androidx.core)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.bundles.screen.test)
}
