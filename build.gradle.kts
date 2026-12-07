plugins {
    alias(libs.plugins.android.application) apply false
    // Jamais appliqué : AGP 9 compile le Kotlin lui-même. Le déclarer ici fixe seulement la
    // version du Kotlin Gradle Plugin qu'AGP utilise (sinon celle embarquée par AGP).
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
}
