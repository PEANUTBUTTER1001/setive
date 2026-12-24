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
        versionName = "0.1.0"
    }
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:timer"))
    implementation(project(":core:designsystem"))
    implementation(libs.androidx.core)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
}
