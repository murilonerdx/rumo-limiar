@file:Suppress("UNCHECKED_CAST")
plugins { id("com.android.application") }
// Analog watch face with the live sky chart behind it. Resources only; the chart, the Moon and the planetary hour come from the Rumo app on the watch. Wear OS 4 or newer.
android {
    namespace = "app.rumo.mapa"
    compileSdk = 35
    defaultConfig { applicationId = "app.rumo.mapa"; minSdk = 33; targetSdk = 35; versionCode = 1; versionName = "1.0" }
    val segredo = rootProject.extra["segredo"] as (String) -> String
    if (segredo("LIMIAR_KEYSTORE_PASSWORD").isNotEmpty()) signingConfigs { create("dono") { storeFile = rootProject.file("limiar.keystore"); storePassword = segredo("LIMIAR_KEYSTORE_PASSWORD"); keyAlias = "limiar"; keyPassword = segredo("LIMIAR_KEYSTORE_PASSWORD") } }
    buildTypes { all { signingConfig = signingConfigs.findByName("dono") ?: signingConfigs["debug"] }; release { isMinifyEnabled = true; proguardFiles("vazio.pro") } }
    lint { checkReleaseBuilds = false }
}
