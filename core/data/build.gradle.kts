plugins {
    id("setive.android.library")
    id("setive.android.hilt")
}

android {
    namespace = "com.setive.core.data"

    testOptions.unitTests {
        isIncludeAndroidResources = true
        all {
            // 프로토타입의 계산 결과. prototype/test/rules.mjs로 만듦
            it.systemProperty("setive.rules", rootDir.resolve("prototype/baseline/rules/rules.json").path)
            it.inputs.dir(rootDir.resolve("prototype/baseline/rules"))
        }
    }
    // 프로토타입 자료를 읽는 시험 도구. 앱 화면 비교에서도 함께 씀
    sourceSets { named("test") { kotlin.directories.add("src/prototype/kotlin") } }
}

// 저장 형식이 언제 어떻게 바뀌었는지 파일로 남김
ksp { arg("room.schemaLocation", "$projectDir/schemas") }

dependencies {
    implementation(project(":core:domain"))
    implementation(libs.androidx.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.room.runtime)
    implementation(libs.androidx.health.connect)
    ksp(libs.room.compiler)

    testImplementation(libs.test.junit)
    testImplementation(libs.test.robolectric)
}
