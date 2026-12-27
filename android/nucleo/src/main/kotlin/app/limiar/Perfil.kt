package app.limiar

import kotlin.math.abs
import kotlin.math.min

/** O REM de uma noite, em minutos desde que a pessoa adormeceu. [peso]: 1 para fases do Samsung Health, 0,5 para as do app, que erram mais. */
data class NoiteRem(val inicios: List<Double>, val peso: Double)

/**
 * Aprende com as noites de cada pessoa. Duas partes:
 * o corte do detector, que muda quando o som toca, e a previsão dos horários, que é só informação.
 * Números de partida e pesos medidos em detector/exigencia.py e detector/pessoal.py.
 */
object Perfil {
    const val PRIMEIRO = 67.0
    const val CICLO = 102.0
    private val FRACAO = mapOf(Rigor.MAIS to .43, Rigor.EQUILIBRIO to .31, Rigor.MIRA to .19)

    /**
     * Corte pessoal. [noites]: chances de REM depois de 4 h, uma lista por noite, da mais nova para a mais velha.
     * Chega a meio a meio com a média das outras pessoas em 3 noites. Sozinho, o corte pessoal acertou menos.
     */
    fun corte(noites: List<List<Double>>, rigor: Rigor): Double? {
        val n = noites.filter { it.size >= 120 }.take(14); if (n.isEmpty()) return null
        val s = n.flatten().sorted(); val meu = s[((1 - FRACAO.getValue(rigor)) * (s.size - 1)).toInt()]; val w = .5 * min(1.0, n.size / 3.0)
        return (w * meu + (1 - w) * rigor.cedo).coerceIn(.15, .70)
    }

    /** Começos de períodos de REM: trechos a menos de 20 min um do outro contam como um só. [rem]: por época, desde que adormeceu. */
    fun inicios(rem: List<Boolean>): List<Double> {
        val g = ArrayList<IntArray>() // início, última época, total
        rem.forEachIndexed { i, r -> if (r) { val u = g.lastOrNull(); if (u != null && i - u[1] <= 40) { u[1] = i; u[2]++ } else g += intArrayOf(i, i, 1) } }
        return g.filter { it[2] >= 6 }.map { it[0] / 2.0 }
    }

    data class Padrao(val primeiro: Double, val ciclo: Double, val noites: Int) {
        /** Começos prováveis, em minutos depois de adormecer, até [ate]. */
        fun previsao(ate: Double = 480.0): List<Double> = generateSequence(primeiro) { it + ciclo }.takeWhile { it < ate }.toList()
    }
    fun padrao(noites: List<NoiteRem>): Padrao {
        val v = noites.filter { it.inicios.isNotEmpty() }; var a = PRIMEIRO; var pa = 1.0; var c = CICLO * 3; var pc = 3.0
        for (n in v) { a += n.peso * n.inicios.first().coerceAtMost(200.0); pa += n.peso; n.inicios.zipWithNext { x, y -> y - x }.filter { it in 50.0..170.0 }.forEach { c += n.peso * it; pc += n.peso } }
        return Padrao(a / pa, c / pc, v.size)
    }
    /** Erro mediano, em minutos, ao prever cada noite só com as anteriores: (padrão comum, padrão da pessoa). [noites] da mais velha para a mais nova. */
    fun erro(noites: List<NoiteRem>): Pair<Double, Double>? {
        val v = noites.filter { it.inicios.isNotEmpty() }; if (v.size < 5) return null
        val base = padrao(listOf()); fun e(p: Padrao, n: NoiteRem) = listOf(abs(n.inicios.first() - p.primeiro)) + n.inicios.zipWithNext { x, y -> abs(y - x - p.ciclo) }
        return mediana(v.drop(2).flatMap { e(base, it) }) to mediana(v.indices.drop(2).flatMap { e(padrao(v.take(it)), v[it]) })
    }
}
