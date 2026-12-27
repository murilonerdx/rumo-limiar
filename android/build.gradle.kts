import java.util.Properties

plugins {
    id("com.android.application") version "8.13.2" apply false
    kotlin("android") version "2.1.21" apply false
    kotlin("jvm") version "2.1.21" apply false
}

// Segredos: variáveis de ambiente ou o arquivo secrets.properties, que nunca vai para o repositório.
val locais = Properties().apply { rootProject.file("secrets.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) } }
extra["segredo"] = { nome: String -> System.getenv(nome)?.takeIf { it.isNotBlank() } ?: locais.getProperty(nome, "") }
