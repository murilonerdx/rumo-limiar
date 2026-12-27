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
}
