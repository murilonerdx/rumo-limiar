plugins { kotlin("jvm") }
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
// O Android já traz org.json; aqui ele só entra para compilar e testar.
dependencies { compileOnly("org.json:json:20240303"); testImplementation("org.json:json:20240303"); testImplementation(kotlin("test-junit")) }
tasks.test { systemProperty("rumo.idioma", "pt"); testLogging { events("failed"); showStandardStreams = true } }
