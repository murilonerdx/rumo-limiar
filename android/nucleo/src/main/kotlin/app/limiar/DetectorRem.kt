package app.limiar

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Estima, a cada 30 s, a chance de a pessoa estar em sono REM.
 * Mesmas contas de detector/treinar.py. Só usa o que já aconteceu.
 * [inicioH] adianta o relógio interno. No cochilo vale 6, medido em detector/sessoes.py.
 */
class DetectorRem(private val modelo: Modelo = Modelo.padrao, private val inicioH: Double = 0.0) {
    private val at = ArrayList<Double>()
    private val fc = ArrayList<Double>()
    private var parado = 0
    private var ultima = Double.NaN
    private var semFc = 0
    private var suave = Double.NaN

    /** [atividade]: fração de segundos com movimento. [batimento]: mediana de 30 s ou null. Devolve null sem batimento recente. */
    fun epoca(atividade: Double, batimento: Double?): Double? {
        at += atividade
        parado = if (atividade > .03) 0 else parado + 1
        if (batimento != null) { ultima = batimento; semFc = 0 } else semFc++
        fc += ultima
        val p = modelo.prob(atributos())
        suave = if (suave.isNaN()) p else suave + .25 * (p - suave)
        return if (ultima.isNaN() || semFc >= 10) null else suave
    }

    private fun mov(q: Int) = sqrt(at.subList(maxOf(0, at.size - q), at.size).average())
    private fun janela(q: Int) = fc.subList(maxOf(0, fc.size - q), fc.size).filter { !it.isNaN() }
    private fun corta(x: Double) = x.coerceIn(-3.0, 3.0)
    private fun atributos(): DoubleArray {
        val h = inicioH + at.size * 30 / 3600.0
        val a = janela(240)
        val f = if (a.size < 10) doubleArrayOf(0.0, 0.0, 0.0, 0.0) else {
            val m4 = janela(4).average()
            doubleArrayOf((m4 - mediana(a)) / 5, desvio(janela(10)) / 3, desvio(janela(30)) / 3, (m4 - janela(30).average()) / 5)
        }
        return doubleArrayOf(mov(2), mov(10), mov(30), min(parado, 40) / 20.0, corta(f[0]), corta(f[1]), corta(f[2]), corta(f[3]), h / 4).also { v -> for (i in v.indices) v[i] = floor(v[i] * 1e5 + .5) / 1e5 }
    }

    /** Conjunto de árvores exportado do treino. */
    class Modelo(texto: String) {
        private class No(val f: Int, val lim: Double, val esq: Int, val dir: Int, val valor: Double)
        private val base: Double
        private val arvores: List<List<No>>
        init {
            val l = texto.trim().lines()
            base = l[0].toDouble()
            arvores = l.drop(1).map { linha -> linha.split(' ').map { n ->
                if (n[0] == '=') No(-1, 0.0, 0, 0, n.drop(1).toDouble())
                else n.split(',').let { No(it[0].toInt(), it[1].toDouble(), it[2].toInt(), it[3].toInt(), 0.0) }
            } }
        }
        fun prob(x: DoubleArray): Double {
            var s = base
            for (a in arvores) { var n = a[0]; while (n.f >= 0) n = a[if (x[n.f] <= n.lim) n.esq else n.dir]; s += n.valor }
            return 1 / (1 + exp(-s))
        }
        companion object { val padrao by lazy { Modelo(recurso("modelo_rem.txt")) } }
    }
}

/** Junta as amostras dos sensores em épocas de 30 s. Aceleração em g. */
class Coletor(private val limiteDesvio: Double = .02, private val limiteGiro: Double = .10) {
    private var seg = -1L
    private var n = 0; private var x = 0.0; private var y = 0.0; private var z = 0.0; private var m = 0.0; private var mm = 0.0
    private var antes: DoubleArray? = null
    private var mexeu = 0
    private var validos = 0
    private val fc = ArrayList<Double>()

    fun aceleracao(tMs: Long, ax: Double, ay: Double, az: Double) {
        val s = tMs / 1000
        if (s != seg) { fechaSegundo(); seg = s }
        val q = sqrt(ax * ax + ay * ay + az * az)
        n++; x += ax; y += ay; z += az; m += q; mm += q * q
    }
    fun batimento(bpm: Double) { if (bpm in 30.0..220.0) fc += bpm }

    private fun fechaSegundo() {
        if (n == 0) return
        val g = doubleArrayOf(x / n, y / n, z / n)
        val dp = sqrt(maxOf(0.0, mm / n - (m / n) * (m / n)))
        val a = antes
        val giro = if (a == null) 0.0 else sqrt((0..2).sumOf { (g[it] - a[it]) * (g[it] - a[it]) })
        if (dp > limiteDesvio || giro > limiteGiro) mexeu++
        validos++; antes = g; n = 0; x = 0.0; y = 0.0; z = 0.0; m = 0.0; mm = 0.0
    }
    /** Fecha a época: fração de segundos com movimento e mediana do batimento. */
    fun fechar(): Pair<Double, Double?> {
        fechaSegundo()
        val r = (mexeu / 30.0).coerceAtMost(1.0) to (if (fc.isEmpty()) null else mediana(fc))
        mexeu = 0; validos = 0; fc.clear()
        return r
    }
}

internal fun mediana(v: List<Double>): Double { val s = v.sorted(); val k = s.size / 2; return if (s.size % 2 == 1) s[k] else (s[k - 1] + s[k]) / 2 }
internal fun desvio(v: List<Double>): Double { if (v.isEmpty()) return 0.0; val m = v.average(); return sqrt(v.sumOf { abs(it - m) * abs(it - m) } / v.size) }
internal fun recurso(nome: String) = DetectorRem::class.java.getResourceAsStream("/$nome")!!.bufferedReader().use { it.readText() }
