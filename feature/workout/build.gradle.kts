plugins {
    id("setive.android.feature")
    id("setive.android.hilt")
}

android { namespace = "com.setive.feature.workout" }

dependencies {
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel)
}
