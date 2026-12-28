package app.rumo

import java.util.Locale
import kotlin.reflect.KProperty

/** App language: Portuguese when the device is in Portuguese, English in any other case. Every text is written as tr(Portuguese, English), side by side. */
object Idioma {
    /** Tests fix the language with the system property "rumo.idioma". */
    val en: Boolean get() = (System.getProperty("rumo.idioma") ?: Locale.getDefault().language) != "pt"
    val local: Locale get() = if (en) Locale.US else Locale("pt", "BR")
    val MESES = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
}
fun tr(pt: String, en: String) = if (Idioma.en) en else pt
/** Day and month: 5/01 in Portuguese, Jan 5 in English. */
fun dm(dia: Int, mes: Int) = tr("$dia/${"%02d".format(mes)}", "${Idioma.MESES[mes - 1]} $dia")
class Nome(private val pt: String, private val en: String) { val v get() = tr(pt, en) }
/** A table built once per language, so it follows a language change without restarting the app. */
class PorIdioma<T>(private val faz: () -> T) { private val pt by lazy(faz); private val en by lazy(faz); operator fun getValue(a: Any?, p: KProperty<*>): T = if (Idioma.en) en else pt }
