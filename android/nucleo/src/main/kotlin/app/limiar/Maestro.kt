package app.limiar

import kotlin.math.min

/** O que chegou na última época. [rem] é null quando o relógio não está informando. */
data class Leitura(val atividade: Double, val rem: Double?)

/**
 * Decide, a cada 30 s, se o sinal toca e com que volume.
 * Com relógio: a partir de 4 h, se a chance de REM for alta. Depois de 6 h, exige menos.
 * Sem relógio: a partir de 6 h, como no estudo de Konkoly e colegas (2024).
 */
class Maestro(private val volumeInicial: Double, tetoInicial: Double) {
    var teto = tetoInicial; private set
    var toques = 0; private set
    var despertares = 0; private set
    private var volume = volumeInicial
    private var pausa = 0
    private var tocouAntes = false

    /** Devolve o volume do sinal (0 a 1) ou null para silêncio. */
    fun passo(horas: Double, l: Leitura): Double? {
        val mexeu = l.atividade > .10
        if (mexeu) {
            if (tocouAntes) { despertares++; teto = maxOf(volumeInicial, min(teto, volume * .85)); volume = volumeInicial; pausa = maxOf(pausa, 20) }
            else pausa = maxOf(pausa, 4)
        } else if (pausa > 0) pausa--
        tocouAntes = false
        if (horas > 10 || pausa > 0) return null
        val pode = when {
            l.rem == null -> horas >= 6
            horas >= 6 -> l.rem > .25
            horas >= 4 -> l.rem > .40
            else -> false
        }
        if (!pode) return null
        toques++; tocouAntes = true
        val v = volume
        volume = min(teto, volume * 1.06)
        return v
    }
}

/** Regras de cuidado entre as noites. */
object Cuidado {
    const val PAUSA_DIAS = 14
    /** Noites recentes, da mais nova para a mais velha. Devolve true se for hora de pausar. */
    fun pausar(irrealidade: Boolean, ruins: List<Boolean>) = irrealidade || ruins.take(4).count { it } >= 3
    /** Ajusta o volume inicial com o que a pessoa contou de manhã. */
    fun ajustar(volume: Double, acordouComSom: Boolean, ouviu: Boolean) =
        (if (acordouComSom) volume * .8 else if (!ouviu) volume * 1.12 else volume).coerceIn(.002, .5)
}
