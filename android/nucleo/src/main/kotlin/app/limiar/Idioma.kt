package app.limiar

import java.util.Locale

/** App language. Every text on screen or spoken is written as tr(Portuguese, English), side by side. */
object Idioma {
    /** 0 follows the phone, 1 is Portuguese, 2 is English. */
    @Volatile var escolha = 0
    /** Tests fix the language with the system property "limiar.idioma". */
    val en: Boolean get() = when (escolha) { 1 -> false; 2 -> true; else -> (System.getProperty("limiar.idioma") ?: Locale.getDefault().language) != "pt" }
    val local: Locale get() = if (en) Locale.US else Locale("pt", "BR")
    val nomes get() = listOf(tr("Igual ao celular", "Same as the phone"), "Português", "English")
}
fun tr(pt: String, en: String) = if (Idioma.en) en else pt

/** A name with a fixed identity: [pt] is what gets saved, [v] is what the person sees. */
class Nome(val pt: String, private val en: String) { val v get() = tr(pt, en) }

/** Saved nights always keep Portuguese names, so changing the language never breaks old data. */
fun mostra(salvo: String): String = if (!Idioma.en) salvo else FIXOS[salvo] ?: Foco.entries.firstOrNull { it.id == salvo }?.nome ?: Lugar.todos.firstOrNull { it.chave == salvo }?.nome ?: salvo
private val FIXOS = mapOf("Celular" to "Phone", "Fone" to "Earbuds", "Sonho" to "Dream", "Meditação" to "Meditation", "Manhã sem o app" to "Morning without the app")
