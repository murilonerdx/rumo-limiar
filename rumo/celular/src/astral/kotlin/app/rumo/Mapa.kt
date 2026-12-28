package app.rumo

import android.content.Context
import android.view.View

/** A edição astral não tem mapa de ruas. Mesmo contrato da edição completa, sem a biblioteca de mapas. */
@Suppress("UNUSED_PARAMETER")
class Mapa(c: Context, tocou: (Double, Double) -> Unit, segurou: (Double, Double) -> Unit) {
    val vista = View(c); fun veste(lat: Double, lon: Double, agora: Long, seguirSol: Boolean, p: Boolean) {}; fun vai(lat: Double, lon: Double, zoom: Double, anima: Boolean = true) {}; fun mostraTudo(p: DoubleArray, folga: Int) {}
    fun eu(a: Double, b: Double, cor: Int) {}; fun lugares(l: List<Lugar>) {}; fun linha(fonte: String, p: DoubleArray?) {}; fun raios(a: Double, b: Double, l: List<Pair<Double, Int>>) {}; fun liga() {}; fun pausa() {}; fun fim() {}
    companion object { var falso = false }
}
