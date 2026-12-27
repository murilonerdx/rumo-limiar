package app.limiar

import kotlin.math.min

/** O que chegou na última época. [rem] é null quando o relógio não está informando. */
data class Leitura(val atividade: Double, val rem: Double?)

enum class Rigor(private val n: Nome, val cedo: Double, val tarde: Double) {
    MAIS(Nome("Mais sinais", "More cues"), .28, .18), EQUILIBRIO(Nome("Equilíbrio", "Balanced"), .40, .25), MIRA(Nome("Só quando o REM parece forte", "Only when REM looks strong"), .55, .45);
    val nome get() = n.v
    val id get() = n.pt
}

/** Escolhas finas: [cada] quantas épocas de 30 s, [maximo] de sinais, [subida] do volume e [limiar] pessoal de REM. */
data class Estilo(val cada: Int = 1, val maximo: Int = Int.MAX_VALUE, val subida: Double = .06, val limiar: Double? = null)

/**
 * Decide, a cada 30 s, se o sinal toca e com que força (1 = volume escolhido pela pessoa).
 * Com relógio: a partir de [inicioH], se a chance de REM for alta. Depois de 6 h, exige menos.
 * Sem relógio: a partir de 6 h, como no estudo de Konkoly e colegas (2024).
 */
class Maestro(private val inicioH: Double = 4.0, private val rigor: Rigor = Rigor.EQUILIBRIO, tetoInicial: Double = 4.0,
              private val semRelogioH: Double = 6.0, private val tardeH: Double = 6.0,
              private val estilo: Estilo = Estilo()) {
    private val cedo = estilo.limiar ?: rigor.cedo
    private val tarde = estilo.limiar?.let { it * .63 } ?: rigor.tarde
    private var espera = 0
    var teto = tetoInicial; private set
    var toques = 0; private set
    var despertares = 0; private set
    private var forca = 1.0
    private var pausa = 0
    private var tocouAntes = false
    private val rem = ArrayDeque<Double>()
    private var vozes = 0
    private var ultimaVoz = -1.0

    fun passo(horas: Double, l: Leitura): Double? {
        val mexeu = l.atividade > .10
        if (mexeu) {
            if (tocouAntes) { despertares++; teto = maxOf(1.0, min(teto, forca * .85)); forca = 1.0; pausa = maxOf(pausa, 20) }
            else pausa = maxOf(pausa, 4)
        } else if (pausa > 0) pausa--
        tocouAntes = false
        rem.addLast(l.rem ?: 0.0); if (rem.size > 10) rem.removeFirst()
        if (espera > 0) espera--
        if (horas > 10 || pausa > 0 || espera > 0 || toques >= estilo.maximo) return null
        val pode = when {
            l.rem == null -> horas >= semRelogioH
            horas >= maxOf(tardeH, inicioH) -> l.rem > tarde
            horas >= inicioH -> l.rem > cedo
            else -> false
        }
        if (!pode) return null
        toques++; tocouAntes = true; espera = estilo.cada
        val v = forca
        forca = min(teto, forca * (1 + estilo.subida))
        return v
    }
    /** A pessoa avisou que acordou: silêncio por [minutos]. */
    fun silenciar(minutos: Int) { pausa = maxOf(pausa, minutos * 2); forca = 1.0 }

    /** Mexeu logo depois de um REM provável: momento de uma frase curta para voltar ao sonho. No máximo 3 por noite. */
    fun acordouDoSonho(horas: Double, l: Leitura): Boolean {
        if (l.atividade <= .10 || l.atividade > .6 || horas < 4 || horas > 10 || vozes >= 3 || (ultimaVoz >= 0 && horas - ultimaVoz < .66)) return false
        if (rem.count { it > .5 } < 5) return false
        vozes++; ultimaVoz = horas; return true
    }
}

/**
 * Escolhe a hora de acordar a pessoa: quando um REM provável termina, entre [deH] e [ateH].
 * Se nenhum terminar, acorda em [ateH]. Mesma regra de detector/sessoes.py.
 */
class Despertador(private val deH: Double, private val ateH: Double) {
    private val rem = ArrayDeque<Double>()
    fun passo(horas: Double, l: Leitura): Boolean {
        rem.addLast(l.rem ?: 0.0); if (rem.size > 24) rem.removeFirst()
        if (horas < deH) return false
        if (horas >= ateH) return true
        return rem.count { it > .40 } >= 10 && (l.atividade > .10 || rem.takeLast(2).all { it < .40 })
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
