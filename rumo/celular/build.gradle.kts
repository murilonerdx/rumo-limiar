@file:Suppress("UNCHECKED_CAST")
plugins { id("com.android.application"); kotlin("android") }
android {
    namespace = "app.rumo"
    compileSdk = 35
    defaultConfig { applicationId = "app.rumo"; minSdk = 28; targetSdk = 35 }
    // Celular e relógio precisam da mesma chave para conversar.
    val segredo = rootProject.extra["segredo"] as (String) -> String
    if (segredo("LIMIAR_KEYSTORE_PASSWORD").isNotEmpty()) signingConfigs { create("dono") { storeFile = rootProject.file("limiar.keystore"); storePassword = segredo("LIMIAR_KEYSTORE_PASSWORD"); keyAlias = "limiar"; keyPassword = segredo("LIMIAR_KEYSTORE_PASSWORD") } }
    buildTypes { all { signingConfig = signingConfigs.findByName("dono") ?: signingConfigs["debug"] } }
    buildFeatures { buildConfig = true }
    defaultConfig { ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }; buildConfigField("String", "NUVEM_URL", "\"\""); buildConfigField("String", "NUVEM_CHAVE", "\"\"") }
    flavorDimensions += "edicao"
    productFlavors {
        create("completo") { versionCode = 7; versionName = "1.5.1"; buildConfigField("String", "NUVEM_URL", "\"${segredo("LIMIAR_SUPABASE_URL")}\""); buildConfigField("String", "NUVEM_CHAVE", "\"${segredo("LIMIAR_SUPABASE_KEY")}\""); resValue("string", "app", "Rumo") }
        create("astral") { applicationId = "app.rumo.astral"; versionCode = 5; versionName = "1.3.1"; resValue("string", "app", "Rumo Astral") }
    }
    for (e in listOf("completo", "astral")) { sourceSets[e].java.srcDir("../edicao/$e/kotlin"); sourceSets[e].res.srcDir("../edicao/$e/res") }
    sourceSets["main"].res.srcDir("../comum/res"); sourceSets["main"].assets.srcDir("../comum/assets")
    sourceSets["main"].java.srcDir("../comum/kotlin")
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    testOptions { unitTests { isIncludeAndroidResources = true; all { t -> t.systemProperty("rumo.idioma", "pt"); t.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2"); t.systemProperty("user.timezone", "America/Sao_Paulo"); t.maxHeapSize = "2g"; t.testLogging.showStandardStreams = true } } }
    lint { checkReleaseBuilds = false }
}
dependencies {
    implementation(project(":nucleo"))
    implementation("com.google.android.gms:play-services-wearable:19.0.0")
    "completoImplementation"("org.maplibre.gl:android-sdk:11.13.5")
    testImplementation(kotlin("test-junit"))
    testImplementation("org.robolectric:robolectric:4.14.1")
}
