plugins {
    id("setive.android.library")
    id("setive.android.compose")
}

android {
    namespace = "com.setive.core.designsystem"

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
            it.maxParallelForks = 3
        }
    }
    // 견본 화면은 자동 비교와 실기기 확인에만 쓰고 앱에는 들어가지 않음
    sourceSets {
        named("test") { kotlin.directories.addAll(listOf("src/sample/java", "src/screentest/java")) }
        named("androidTest") { kotlin.directories.add("src/sample/java") }
    }
}

dependencies {
    implementation(project(":core:domain"))

    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.bundles.screen.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.activity.compose)
}
