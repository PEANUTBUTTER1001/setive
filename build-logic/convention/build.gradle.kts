plugins {
    `kotlin-dsl`
}

group = "com.setive.buildlogic"

dependencies {
    compileOnly(libs.gradle.android)
    compileOnly(libs.gradle.kotlin)
}

gradlePlugin {
    plugins {
        fun convention(id: String, className: String) = register(className) {
            this.id = id
            implementationClass = className
        }
        convention("setive.kotlin.library", "KotlinLibraryConventionPlugin")
        convention("setive.android.application", "AndroidApplicationConventionPlugin")
        convention("setive.android.library", "AndroidLibraryConventionPlugin")
        convention("setive.android.feature", "AndroidFeatureConventionPlugin")
        convention("setive.android.compose", "AndroidComposeConventionPlugin")
        convention("setive.android.hilt", "AndroidHiltConventionPlugin")
    }
}
