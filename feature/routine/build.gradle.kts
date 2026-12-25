plugins {
    id("setive.android.feature")
}

android { namespace = "com.setive.feature.routine" }

dependencies {
    implementation(libs.androidx.activity.compose)
}
