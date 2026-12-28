@file:Suppress("UNCHECKED_CAST")
plugins { id("com.android.application") }
// Mostrador em Watch Face Format: só desenho, sem código. Precisa de Wear OS 4 ou mais novo.
android {
    namespace = "app.rumo.mostrador"
    compileSdk = 35
    defaultConfig { applicationId = "app.rumo.mostrador"; minSdk = 33; targetSdk = 35; versionCode = 1; versionName = "1.0" }
    val segredo = rootProject.extra["segredo"] as (String) -> String
    if (segredo("LIMIAR_KEYSTORE_PASSWORD").isNotEmpty()) signingConfigs { create("dono") { storeFile = rootProject.file("limiar.keystore"); storePassword = segredo("LIMIAR_KEYSTORE_PASSWORD"); keyAlias = "limiar"; keyPassword = segredo("LIMIAR_KEYSTORE_PASSWORD") } }
    buildTypes { all { signingConfig = signingConfigs.findByName("dono") ?: signingConfigs["debug"] }; release { isMinifyEnabled = true; proguardFiles("vazio.pro") } }
    flavorDimensions += "edicao"
    productFlavors {
        create("completo") { resValue("string", "app", "Rumo") }
        create("astral") { applicationId = "app.rumo.astral.mostrador"; resValue("string", "app", "Rumo Astral") }
    }
    // O desenho é um só; muda apenas de qual app vêm a hora planetária e a mansão.
    val dono = mapOf("completo" to "app.rumo", "astral" to "app.rumo.astral")
    androidComponents { onVariants { v -> val t = tasks.register<Desenho>("desenho${v.name.replaceFirstChar(Char::uppercase)}") { modelo.set(file("watchface.xml")); app.set(dono.getValue(v.flavorName!!)) }; v.sources.res?.addGeneratedSourceDirectory(t, Desenho::pasta) } }
    lint { checkReleaseBuilds = false }
}
abstract class Desenho : DefaultTask() {
    @get:InputFile abstract val modelo: RegularFileProperty
    @get:Input abstract val app: Property<String>
    @get:OutputDirectory abstract val pasta: DirectoryProperty
    @TaskAction fun faz() { val d = pasta.get().dir("raw").asFile; d.mkdirs(); d.resolve("watchface.xml").writeText(modelo.get().asFile.readText().replace("{APP}", app.get())) }
}
