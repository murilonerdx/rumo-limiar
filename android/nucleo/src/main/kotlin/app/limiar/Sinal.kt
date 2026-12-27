package app.limiar

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/** Três notas suaves subindo. O mesmo som no treino e durante o sono. */
object Sinal {
    const val TAXA = 44100
    val segundos = 3.2
    val pcm: ShortArray by lazy {
        val n = (segundos * TAXA).toInt()
        val a = DoubleArray(n)
        listOf(392.0, 523.25, 659.25).forEachIndexed { i, f ->
            val ini = (i * .62 * TAXA).toInt()
            for (k in ini until n) {
                val t = (k - ini) / TAXA.toDouble()
                val env = min(1.0, t / .06) * exp(-t * 2.1)
                a[k] += env * (sin(2 * PI * f * t) + .28 * sin(4 * PI * f * t) * exp(-t * 3) + .10 * sin(6 * PI * f * t) * exp(-t * 6))
            }
        }
        val fim = (.5 * TAXA).toInt()
        val pico = a.maxOf { kotlin.math.abs(it) }
        ShortArray(n) { k -> (a[k] / pico * .9 * min(1.0, (n - 1 - k) / fim.toDouble()) * 32767).toInt().toShort() }
    }

    /** Para fone: 1 s de quase silêncio, que acorda o Bluetooth, e as notas indo da esquerda para a direita. */
    val fone: ShortArray by lazy {
        val pre = TAXA; val p = pcm; val r = ShortArray((pre + p.size) * 2)
        for (k in 0 until pre) { val s: Short = if (k % 200 < 100) 2 else -2; r[2 * k] = s; r[2 * k + 1] = s }
        for (k in p.indices) {
            val x = (k / (1.9 * TAXA)).coerceIn(0.0, 1.0) * .7 + .15 // nunca só de um lado
            r[2 * (pre + k)] = (p[k] * kotlin.math.cos(x * PI / 2)).toInt().toShort(); r[2 * (pre + k) + 1] = (p[k] * sin(x * PI / 2)).toInt().toShort()
        }
        r
    }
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
