// Espelho público do Maven Central mantido pelo Google, com o original como reserva.
pluginManagement { repositories { google(); maven("https://maven-central.storage-download.googleapis.com/maven2/"); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { google(); maven("https://maven-central.storage-download.googleapis.com/maven2/"); mavenCentral() } }
rootProject.name = "rumo"
include(":nucleo", ":celular", ":relogio", ":mostrador", ":ponteiros", ":mapa")
