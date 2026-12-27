plugins { id("com.android.application"); kotlin("android") }
android {
    namespace = "app.limiar"
    compileSdk = 35
    defaultConfig { applicationId = "app.limiar"; minSdk = 28; targetSdk = 35; versionCode = 11; versionName = "6.5" }
    // Chave só para instalação pessoal. Celular e relógio precisam da mesma para conversar.
    signingConfigs { create("pessoal") { storeFile = rootProject.file("limiar.keystore"); storePassword = "limiar"; keyAlias = "limiar"; keyPassword = "limiar" } }
    buildTypes { all { signingConfig = signingConfigs["pessoal"] } }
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
