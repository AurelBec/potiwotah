import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

// Clé de signature release (docs/adr/0002-apk-signe-par-la-ci.md) : variables d'environnement
// en CI, ~/.gradle/gradle.properties en local (scripts/setup-signing.sh écrit les deux).
fun signingValue(name: String): String? =
    providers.environmentVariable(name).orElse(providers.gradleProperty(name)).orNull

val releaseKeystore = signingValue("POTIWOTAH_KEYSTORE_FILE")

android {
    namespace = "io.github.aurelbec.potiwotah"
    // Compose (BOM 2026.12) exige une API mineure 37.1+ à la compilation ; sans effet sur les
    // téléphones visés, fixés par minSdk/targetSdk.
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "io.github.aurelbec.potiwotah"
        minSdk = 26
        targetSdk = 36
        // La CI injecte son numéro de run : chaque APK publié a un versionCode plus grand que
        // le précédent, condition pour qu'Android accepte la mise à jour.
        versionCode = providers.environmentVariable("VERSION_CODE").map(String::toInt).getOrElse(1)
        versionName = providers.environmentVariable("VERSION_NAME").getOrElse("0.1.0-dev")
    }

    signingConfigs {
        // Clé debug fixe et commitée, sans valeur secrète : chaque build debug (CI ou local)
        // s'installe par-dessus le précédent en gardant les données de test.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = signingValue("POTIWOTAH_KEYSTORE_PASSWORD")
                keyAlias = signingValue("POTIWOTAH_KEY_ALIAS")
                keyPassword = signingValue("POTIWOTAH_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            // S'installe à côté de la vraie app sans toucher à ses données.
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = false
            // Sans clé configurée, l'APK release reste installable (clé debug) mais ne pourra pas
            // être mis à jour par l'APK signé avec la vraie clé : à ne pas donner à la vraie utilisatrice.
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true // BuildConfig.DEBUG affiche le menu debug
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

room {
    // Schémas versionnés dans git : base des migrations, pour ne jamais perdre l'historique.
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.glance.appwidget)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)

    testImplementation(libs.junit)
}
