plugins {
    id("setive.android.library")
    id("setive.android.hilt")
}

android {
    namespace = "com.setive.core.timer"
}

dependencies {
    implementation(project(":core:domain"))
    implementation(libs.androidx.core)
    implementation(libs.kotlinx.coroutines.android)
}
