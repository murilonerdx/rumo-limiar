@file:Suppress("UNCHECKED_CAST")
plugins { id("com.android.application"); kotlin("android") }
android {
    namespace = "app.limiar"
    compileSdk = 35
    defaultConfig { applicationId = "app.limiar"; minSdk = 28; targetSdk = 35; versionCode = 12; versionName = "6.6" }
    // Celular e relógio precisam da mesma chave para conversar. Sem os segredos, vale a chave de testes do computador.
    val segredo = rootProject.extra["segredo"] as (String) -> String
    if (segredo("LIMIAR_KEYSTORE_PASSWORD").isNotEmpty()) signingConfigs { create("dono") { storeFile = rootProject.file("limiar.keystore"); storePassword = segredo("LIMIAR_KEYSTORE_PASSWORD"); keyAlias = "limiar"; keyPassword = segredo("LIMIAR_KEYSTORE_PASSWORD") } }
    buildTypes { all { signingConfig = signingConfigs.findByName("dono") ?: signingConfigs["debug"] } }
    buildFeatures { buildConfig = true }
    defaultConfig { buildConfigField("String", "NUVEM_URL", "\"${segredo("LIMIAR_SUPABASE_URL")}\""); buildConfigField("String", "NUVEM_CHAVE", "\"${segredo("LIMIAR_SUPABASE_KEY")}\"") }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    testOptions { unitTests { isIncludeAndroidResources = true; all { t -> t.systemProperty("limiar.idioma", "pt"); t.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2"); t.maxHeapSize = "2g"; t.testLogging.showStandardStreams = true } } }
    lint { checkReleaseBuilds = false }
}
dependencies {
    implementation(project(":nucleo"))
    implementation("com.google.android.gms:play-services-wearable:19.0.0")
    implementation("androidx.wear:wear-remote-interactions:1.1.0")
    testImplementation(kotlin("test-junit"))
    testImplementation("org.robolectric:robolectric:4.14.1")
}
