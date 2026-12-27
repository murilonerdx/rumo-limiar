package app.limiar

import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sqrt

enum class Fase(private val n: Nome) { ACORDADO(Nome("Acordado", "Awake")), LEVE(Nome("Leve", "Light")), PROFUNDO(Nome("Profundo", "Deep")), REM(Nome("REM", "REM")); val nome get() = n.v }
/** Trecho contínuo de uma fase, em épocas de 30 s. [fim] não entra. */
data class Trecho(val ini: Int, val fim: Int, val fase: Fase) { val minutos get() = (fim - ini) / 2.0 }

/** Fases da noite inteira, calculadas de manhã. Mesmas contas de detector/fases.py. */
object Fases {
    private class No(val f: Int, val lim: Double, val esq: Int, val dir: Int, val v: Double)
    private val linhas by lazy { recurso("modelo_fases.txt").trim().lines() }
    private val base by lazy { linhas[0].split(' ').map { it.toDouble() } }
    private val arvores by lazy { linhas.drop(1).map { l -> l.split(' ').map { n -> if (n[0] == '=') No(-1, 0.0, 0, 0, n.drop(1).toDouble()) else n.split(',').let { No(it[0].toInt(), it[1].toDouble(), it[2].toInt(), it[3].toInt(), 0.0) } } } }

    /** Probabilidade de cada fase por época, ou null se faltou batimento na maior parte da noite. */
    fun probabilidades(at: List<Double>, fc: List<Double?>): List<DoubleArray>? {
        val n = at.size
        if (n < 20 || fc.count { it != null } < n / 2) return null
        val primeiro = fc.first { it != null }!!; var u = primeiro
        val f = DoubleArray(n) { j -> fc[j]?.let { u = it }; u }
        // A mediana ignora o começo sem leitura, como no treino.
        val med = mediana(f.drop(fc.indexOfFirst { it != null }))
        val a = at.toDoubleArray()
        fun media(x: DoubleArray, j: Int, q: Int): Double { var s = 0.0; val i0 = maxOf(0, j - q); val i1 = min(n, j + q + 1); for (i in i0 until i1) s += x[i]; return s / (i1 - i0) }
        fun dp(x: DoubleArray, j: Int, q: Int): Double { val m = media(x, j, q); var s = 0.0; val i0 = maxOf(0, j - q); val i1 = min(n, j + q + 1); for (i in i0 until i1) s += (x[i] - m) * (x[i] - m); return sqrt(s / (i1 - i0)) }
        fun c(x: Double) = x.coerceIn(-3.0, 3.0)
        val bruto = List(n) { j ->
            val m2 = media(f, j, 2)
            val x = doubleArrayOf(a[j], sqrt(media(a, j, 1)), sqrt(media(a, j, 5)), sqrt(media(a, j, 15)), sqrt(media(a, j, 40)), (maxOf(0, j - 2)..min(n - 1, j + 2)).maxOf { a[it] },
                c((m2 - med) / 5), c((media(f, j, 10) - med) / 5), c((m2 - media(f, j, 30)) / 5), c(dp(f, j, 5) / 3), c(dp(f, j, 15) / 3), c(dp(f, j, 40) / 3), (j + 1) / 480.0, min(n - j, 240) / 240.0)
            for (i in x.indices) x[i] = floor(x[i] * 1e5 + .5) / 1e5
            val s = base.toDoubleArray()
            arvores.forEachIndexed { k, t -> var no = t[0]; while (no.f >= 0) no = t[if (x[no.f] <= no.lim) no.esq else no.dir]; s[k % 4] += no.v }
            val e = s.map { exp(it) }; val z = e.sum(); DoubleArray(4) { e[it] / z }
        }
        return List(n) { j -> val w = bruto.subList(maxOf(0, j - 3), min(n, j + 4)); DoubleArray(4) { k -> w.sumOf { it[k] } / w.size } }
    }
    fun trechos(at: List<Double>, fc: List<Double?>): List<Trecho>? {
        val f = probabilidades(at, fc)?.map { p -> Fase.entries[p.indices.maxByOrNull { p[it] }!!] } ?: return null
        val r = ArrayList<Trecho>()
        f.forEachIndexed { i, x -> val u = r.lastOrNull(); if (u != null && u.fase == x) r[r.size - 1] = u.copy(fim = i + 1) else r += Trecho(i, i + 1, x) }
        return r
    }
}

/** Resumo de uma noite. Épocas contadas desde o fim do treino. */
class Resumo(val trechos: List<Trecho>, sinais: List<Int>) {
    fun minutos(f: Fase) = trechos.filter { it.fase == f }.sumOf { it.minutos }
    val adormeceu = trechos.firstOrNull { it.fase != Fase.ACORDADO }?.ini
    val ultimaDormindo = trechos.lastOrNull { it.fase != Fase.ACORDADO }?.fim
    val dormindo = Fase.entries.drop(1).sumOf { minutos(it) }
    /** Despertares prováveis no meio da noite, de 1 min ou mais. */
    val despertares = trechos.filter { it.fase == Fase.ACORDADO && it.minutos >= 1 && adormeceu != null && it.ini > adormeceu && it.fim <= ultimaDormindo!! }
    val periodosRem = trechos.filter { it.fase == Fase.REM && it.minutos >= 3 }
    val sinaisEmRem = sinais.count { s -> trechos.any { it.fase == Fase.REM && s >= it.ini && s < it.fim } }
}

/** Uma noite já contada, para comparar o que funciona para a pessoa. */
data class NoiteContada(val foco: String, val lugar: String, val saida: String, val relogio: Boolean, val sinais: Int, val lucido: Boolean, val saiu: Boolean, val modo: String = "")
object Padroes {
    data class Linha(val grupo: String, val noites: Int, val lucido: Int, val saiu: Int)
    /** Só compara grupos com 3 noites ou mais; abaixo disso o número engana. */
    fun comparar(n: List<NoiteContada>): Map<String, List<Linha>> = linkedMapOf(
        tr("Jeito", "Mode") to { x: NoiteContada -> x.modo }, tr("Treino", "Training") to { x -> mostra(x.foco) }, tr("Som", "Sound") to { x -> x.saida }, tr("Lugar", "Place") to { x -> mostra(x.lugar).ifEmpty { tr("Sem lugar", "No place") } },
        tr("Relógio", "Watch") to { x -> if (x.relogio) tr("Com relógio", "With watch") else tr("Sem relógio", "Without watch") }, tr("Sinais", "Cues") to { x -> if (x.sinais == 0) tr("Nenhum sinal", "No cues") else if (x.sinais < 40) tr("Menos de 40", "Fewer than 40") else tr("40 ou mais", "40 or more") }
    ).mapValues { (_, f) -> n.groupBy(f).filterValues { it.size >= 3 }.map { (g, l) -> Linha(g, l.size, l.count { it.lucido }, l.count { it.saiu }) }.sortedByDescending { it.noites } }.filterValues { it.size >= 2 }
}
