@file:Suppress("UNCHECKED_CAST")
plugins { id("com.android.application"); kotlin("android") }
android {
    namespace = "app.rumo"
    compileSdk = 35
    defaultConfig { applicationId = "app.rumo"; minSdk = 30; targetSdk = 35 }
    // Celular e relógio precisam da mesma chave para conversar.
    val segredo = rootProject.extra["segredo"] as (String) -> String
    if (segredo("LIMIAR_KEYSTORE_PASSWORD").isNotEmpty()) signingConfigs { create("dono") { storeFile = rootProject.file("limiar.keystore"); storePassword = segredo("LIMIAR_KEYSTORE_PASSWORD"); keyAlias = "limiar"; keyPassword = segredo("LIMIAR_KEYSTORE_PASSWORD") } }
    buildTypes { all { signingConfig = signingConfigs.findByName("dono") ?: signingConfigs["debug"] } }

    buildFeatures { buildConfig = true }
    flavorDimensions += "edicao"
    productFlavors {
        create("completo") { versionCode = 1012; versionName = "3.5.1"; buildConfigField("String", "NUVEM_URL", "\"${segredo("LIMIAR_SUPABASE_URL")}\""); buildConfigField("String", "NUVEM_CHAVE", "\"${segredo("LIMIAR_SUPABASE_KEY")}\""); resValue("string", "app", "Rumo") }
        create("astral") { applicationId = "app.rumo.astral"; versionCode = 1009; versionName = "1.6.1"; buildConfigField("String", "NUVEM_URL", "\"\""); buildConfigField("String", "NUVEM_CHAVE", "\"\""); resValue("string", "app", "Rumo Astral") }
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
    implementation("androidx.wear.tiles:tiles:1.4.1")
    implementation("androidx.wear.protolayout:protolayout:1.2.1")
    implementation("androidx.wear.watchface:watchface-complications-data-source:1.2.1")
    implementation("androidx.concurrent:concurrent-futures:1.2.0")

    debugImplementation("androidx.wear.tiles:tiles-renderer:1.4.1")
    debugImplementation("com.google.guava:guava:33.3.1-android")
    testImplementation("androidx.wear.tiles:tiles-renderer:1.4.1")
    testImplementation(kotlin("test-junit"))
    testImplementation("org.robolectric:robolectric:4.14.1")
}
