plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.leoy.moncoach"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.leoy.moncoach"
        minSdk = 26
        targetSdk = 35
        versionCode = 17
        versionName = "5.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    // v4.2.1 — Banc de captures d'écran JVM (Robolectric, mode graphique
    // NATIVE) : les tests de capture (src/test/.../CapturesEcransTest.kt)
    // rendent les écrans en PNG sans appareil. Robolectric a besoin des
    // ressources fusionnées (polices, assets GIF).
    // v4.3.1 — Plus de chemins en dur hors du dépôt : le mode hors-ligne de
    // Robolectric (android-all pré-téléchargé) n'est activé que si le dossier
    // ../tools/robolectric-deps existe (poste d'origine) ; ailleurs (CI, autre
    // contributeur) Robolectric télécharge normalement. Les captures vont dans
    // ../your_files/moncoach/captures si ce dossier existe, sinon dans app/build/captures.
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                val depsRobolectric = File(rootProject.projectDir, "../tools/robolectric-deps")
                if (depsRobolectric.isDirectory) {
                    it.systemProperty("robolectric.offline", "true")
                    it.systemProperty("robolectric.dependency.dir", depsRobolectric.absolutePath)
                }
                val dossierOrigine = File(rootProject.projectDir, "../your_files/moncoach")
                val dossierCaptures =
                    if (dossierOrigine.isDirectory) File(dossierOrigine, "captures")
                    else File(layout.buildDirectory.get().asFile, "captures")
                it.systemProperty("moncoach.captures.dir", dossierCaptures.absolutePath)
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    // Banc de captures (v4.2.1) — voir testOptions plus haut.
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.ext.junit)
    // Déclare ComponentActivity dans le manifeste debug : requis pour que
    // Robolectric + createAndroidComposeRule puissent lancer l'activité
    // hôte des captures (sinon « Unable to resolve activity »).
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
