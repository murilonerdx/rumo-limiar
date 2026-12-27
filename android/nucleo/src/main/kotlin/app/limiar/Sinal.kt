package app.limiar

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

enum class Som(private val n: Nome, val notas: List<Double>, val passo: Double, val queda: Double) {
    PADRAO(Nome("Três notas", "Three notes"), listOf(392.0, 523.25, 659.25), .62, 2.1),
    SINO(Nome("Sino grave", "Deep bell"), listOf(220.0, 329.63), .05, 1.5),
    GOTAS(Nome("Gotas", "Drops"), listOf(587.33, 493.88, 587.33, 440.0), .42, 4.5),
    VOZ(Nome("Minha voz", "My voice"), listOf(), .0, .0);
    val nome get() = n.v
}

/** Três notas suaves subindo. O mesmo som no treino e durante o sono. */
object Sinal {
    const val TAXA = 44100
    val segundos = 3.2
    val pcm: ShortArray by lazy { notas(Som.PADRAO) }
    private fun notas(som: Som): ShortArray {
        val n = (segundos * TAXA).toInt()
        val a = DoubleArray(n)
        som.notas.forEachIndexed { i, f ->
            val ini = (i * som.passo * TAXA).toInt()
            for (k in ini until n) {
                val t = (k - ini) / TAXA.toDouble()
                val env = min(1.0, t / .06) * exp(-t * som.queda)
                a[k] += env * (sin(2 * PI * f * t) + .28 * sin(4 * PI * f * t) * exp(-t * 3) + .10 * sin(6 * PI * f * t) * exp(-t * 6))
            }
        }
        val fim = (.5 * TAXA).toInt()
        val pico = a.maxOf { kotlin.math.abs(it) }
        return ShortArray(n) { k -> (a[k] / pico * .9 * min(1.0, (n - 1 - k) / fim.toDouble()) * 32767).toInt().toShort() }
    }

    /** Para fone: 1 s de quase silêncio, que acorda o Bluetooth, e as notas indo da esquerda para a direita. */
    val fone: ShortArray by lazy { estereo(pcm, true) }
    /** Sinal escolhido, em um canal. Sem voz gravada, usa o padrão. */
    fun mono(som: Som, voz: ShortArray?): ShortArray = if (som == Som.VOZ) voz ?: pcm else if (som == Som.PADRAO) pcm else notas(som)

    /** Tira o silêncio das pontas, iguala o volume e suaviza começo e fim. Devolve null se não houver voz. */
    fun preparaVoz(bruto: ShortArray): ShortArray? {
        val bloco = TAXA / 50; val nivel = bruto.toList().chunked(bloco).map { b -> kotlin.math.sqrt(b.sumOf { it.toDouble() * it } / b.size) }
        val alto = nivel.maxOrNull() ?: return null; if (alto < 300) return null
        val lim = maxOf(alto * .08, 120.0); val i = maxOf(0, (nivel.indexOfFirst { it > lim } - 5) * bloco); val f = minOf(bruto.size, (nivel.indexOfLast { it > lim } + 10) * bloco, i + 4 * TAXA)
        if (f - i < TAXA / 3) return null
        val r = bruto.copyOfRange(i, f); val pico = r.maxOf { kotlin.math.abs(it.toInt()) }.toDouble(); val sobe = TAXA * .08; val desce = TAXA * .25
        return ShortArray(r.size) { k -> (r[k] / pico * .9 * 32767 * min(1.0, k / sobe) * min(1.0, (r.size - 1 - k) / desce)).toInt().toShort() }
    }
    /** [anda]: passa de um ouvido ao outro. A voz fica no centro. */
    fun estereo(p: ShortArray, anda: Boolean): ShortArray {
        val pre = TAXA; val r = ShortArray((pre + p.size) * 2)
        for (k in 0 until pre) { val s: Short = if (k % 200 < 100) 2 else -2; r[2 * k] = s; r[2 * k + 1] = s }
        for (k in p.indices) {
            val x = (k / (1.9 * TAXA)).coerceIn(0.0, 1.0).let { if (anda) it * .7 + .15 else .5 } // nunca só de um lado
            r[2 * (pre + k)] = (p[k] * kotlin.math.cos(x * PI / 2)).toInt().toShort(); r[2 * (pre + k) + 1] = (p[k] * sin(x * PI / 2)).toInt().toShort()
        }
        return r
    }
}

/** Fundo opcional do treino com fone: 100 Hz num ouvido e 104 Hz no outro, sob o sopro. O efeito é incerto. */
object Binaural {
    val pcm: ShortArray by lazy { ShortArray(Balanco.pcm.size) { i -> (Balanco.pcm[i] * .6 + .3 * 32767 * sin(2 * PI * (if (i % 2 == 0) 100 else 104) * (i / 2) / Balanco.TAXA)).toInt().toShort() } }
}

/** Som de fundo do treino com fone: sopro grave que balança devagar de um ouvido ao outro. Laço de 20 s sem emenda. */
object Balanco {
    const val TAXA = 22050
    val pcm: ShortArray by lazy {
        val n = 20 * TAXA; val m = 2 * TAXA; val a = java.util.Random(7); val b = DoubleArray(n + m); var g1 = 0.0; var g2 = 0.0
        for (k in b.indices) { g1 += .02 * (a.nextGaussian() - g1); g2 += .02 * (g1 - g2); b[k] = g2 }
        for (k in 0 until m) { val x = k / m.toDouble() * PI / 2; b[k] = b[k] * sin(x) + b[n + k] * kotlin.math.cos(x) }
        val pico = (0 until n).maxOf { kotlin.math.abs(b[it]) }
        ShortArray(n * 2) { i -> val k = i / 2; val x = (.5 + .32 * sin(2 * PI * k / (10.0 * TAXA))) * PI / 2; (b[k] / pico * .8 * 32767 * (if (i % 2 == 0) kotlin.math.cos(x) else sin(x))).toInt().toShort() }
    }
}
