@file:Suppress("UNCHECKED_CAST")
plugins { id("com.android.application") }
// Analog watch face in Watch Face Format: resources only, no code and no permissions. Works without the Rumo app. Wear OS 4 or newer.
android {
    namespace = "app.rumo.ponteiros"
    compileSdk = 35
    defaultConfig { applicationId = "app.rumo.ponteiros"; minSdk = 33; targetSdk = 35; versionCode = 2; versionName = "1.1" }
    val segredo = rootProject.extra["segredo"] as (String) -> String
    if (segredo("LIMIAR_KEYSTORE_PASSWORD").isNotEmpty()) signingConfigs { create("dono") { storeFile = rootProject.file("limiar.keystore"); storePassword = segredo("LIMIAR_KEYSTORE_PASSWORD"); keyAlias = "limiar"; keyPassword = segredo("LIMIAR_KEYSTORE_PASSWORD") } }
    buildTypes { all { signingConfig = signingConfigs.findByName("dono") ?: signingConfigs["debug"] }; release { isMinifyEnabled = true; proguardFiles("vazio.pro") } }
    lint { checkReleaseBuilds = false }
}
