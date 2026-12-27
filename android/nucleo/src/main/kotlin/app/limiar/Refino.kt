package app.limiar

enum class Modo(private val n: Nome, private val x: Nome) {
    SINAIS(Nome("Sinais no REM", "Cues in REM"), Nome("Você dorme a noite toda. O sinal toca baixo quando o REM é provável.", "You sleep all night. The cue plays softly when REM is likely.")),
    MADRUGADA(Nome("Madrugada", "Wake back to bed"), Nome("O relógio acorda você quando um sonho provavelmente acabou. Você treina alguns minutos e volta a dormir. Até 2 noites por semana.", "The watch wakes you when a dream has probably ended. You train for a few minutes and go back to sleep. Up to 2 nights per week.")),
    COCHILO(Nome("Cochilo", "Nap"), Nome("Um treino curto e cerca de 90 minutos de sono. Funciona melhor de manhã, algumas horas depois de acordar.", "Short training and about 90 minutes of sleep. It works best in the morning, a few hours after waking up."));
    val nome get() = n.v
    val explica get() = x.v
}

/** Tudo o que o app pode mudar sozinho. */
data class Ajuste(val inicioH: Int = 4, val rigor: Rigor = Rigor.EQUILIBRIO, val vigilia: Int = 10, val janelaH: Double = 5.5, val aviso: Int = 1)

/** O que a pessoa contou de uma sessão. [certo]: 2 deu certo, 1 em parte, 0 não deu, -1 sem resposta. */
data class Sessao(val modo: Modo, val foco: Foco, val certo: Int, val marcas: Set<String>, val sinais: Int) {
    val pontos get() = when { certo >= 0 -> certo / 2.0; "lucido" in marcas || "saida" in marcas -> 1.0; else -> 0.0 }
    val ruim get() = marcas.any { it == "mal" || it == "medo" || it == "irreal" }
}

/**
 * Regras simples e visíveis, não aprendizado de máquina: poucas noites não bastam para isso.
 * Muda no máximo um ajuste por sessão, para dar para saber o que fez diferença.
 */
object Refino {
    const val MADRUGADAS_SEMANA = 2
    const val MINIMO = 3
    data class Mudanca(val ajuste: Ajuste, val texto: String)

    /**
     * [todas]: da mais nova para a mais velha. [desde]: quantas dessas já usaram os ajustes atuais.
     * Devolve null quando é melhor não mexer.
     */
    fun proximo(a: Ajuste, todas: List<Sessao>, desde: Int = todas.size): Mudanca? {
        val s = todas.firstOrNull() ?: return null
        if (s.certo == 2) return null
        val novas = todas.take(maxOf(1, desde))
        if (s.modo == Modo.MADRUGADA) {
            val m = novas.filter { it.modo == Modo.MADRUGADA }; val v = Roteiro.VIGILIAS
            if ("semDormir" in s.marcas) return if (a.vigilia > v.first()) v.last { it < a.vigilia }.let { Mudanca(a.copy(vigilia = it), tr("Você demorou a dormir de novo. O treino da madrugada passou de ${a.vigilia} para $it minutos.", "You took a long time to fall back asleep. Wake-back-to-bed training went from ${a.vigilia} to $it minutes.")) } else null
            if ("naoAcordei" in s.marcas) return if (a.aviso < 3) Mudanca(a.copy(aviso = a.aviso + 1), tr("Você não acordou com o aviso. A vibração do relógio ficou mais forte.", "You did not wake up with the alert. The watch vibration is now stronger.")) else null
            if (s.ruim) return null
            if (m.take(2).count { "semSonho" in it.marcas } == 2 && a.janelaH < 6) return Mudanca(a.copy(janelaH = a.janelaH + .5), tr("Duas vezes sem sonho ao acordar. O aviso agora vem meia hora mais tarde, quando há mais REM.", "Twice without a dream when you woke up. The alert now comes half an hour later, when there is more REM."))
            if (m.size >= 2 && m.take(2).all { it.certo == 0 } && todas.none { "semDormir" in it.marcas } && a.vigilia < v.last()) return v.first { it > a.vigilia }.let { Mudanca(a.copy(vigilia = it), tr("Duas madrugadas sem resultado, mas você dormiu bem depois. O treino passou de ${a.vigilia} para $it minutos.", "Two wake-back-to-bed nights without results, but you slept well afterwards. Training went from ${a.vigilia} to $it minutes.")) }
            return null
        }
        val c = novas.filter { it.modo != Modo.MADRUGADA && it.sinais > 0 }.take(3)
        if ("acordou" in s.marcas && c.count { "acordou" in it.marcas } >= 2) return when {
            a.rigor != Rigor.MIRA -> Rigor.entries[a.rigor.ordinal + 1].let { Mudanca(a.copy(rigor = it), tr("O sinal acordou você mais de uma vez. Agora ele toca menos: \"${it.nome}\".", "The cue woke you more than once. It now plays less often: \"${it.nome}\".")) }
            a.inicioH < 6 -> Mudanca(a.copy(inicioH = a.inicioH + 1), tr("O sinal ainda acorda você. À noite, ele agora começa após ${a.inicioH + 1} horas.", "The cue still wakes you. At night, it now starts after ${a.inicioH + 1} hours."))
            else -> null
        }
        if (s.ruim) return null
        if (c.size == 3 && c.all { it.certo == 0 && "acordou" !in it.marcas && "ouvi" !in it.marcas }) return when {
            a.rigor != Rigor.MAIS -> Rigor.entries[a.rigor.ordinal - 1].let { Mudanca(a.copy(rigor = it), tr("Três vezes sem ouvir o sinal no sonho. Agora ele toca mais: \"${it.nome}\".", "Three times without hearing the cue in a dream. It now plays more often: \"${it.nome}\".")) }
            a.inicioH > 4 -> Mudanca(a.copy(inicioH = a.inicioH - 1), tr("Três vezes sem ouvir o sinal no sonho. À noite, ele agora começa após ${a.inicioH - 1} horas.", "Three times without hearing the cue in a dream. At night, it now starts after ${a.inicioH - 1} hours."))
            else -> null
        }
        return null
    }

    data class Sugestao(val modo: Modo?, val motivo: String)
    /** O que fazer hoje à noite. Testa os dois jeitos antes de escolher e nunca passa do limite de madrugadas. */
    fun sugerir(foco: Foco, todas: List<Sessao>, noites7: Int, madrugadas7: Int): Sugestao {
        if (noites7 >= 4) return Sugestao(null, tr("Descanse hoje. Você já fez $noites7 noites em 7 dias.", "Rest tonight. You have already done $noites7 nights in 7 days."))
        val s = todas.filter { it.foco == foco }.let { l -> mapOf(Modo.SINAIS to l.filter { it.modo == Modo.SINAIS }, Modo.MADRUGADA to l.filter { it.modo == Modo.MADRUGADA }) }
        val a = s.getValue(Modo.SINAIS); val b = s.getValue(Modo.MADRUGADA)
        if (madrugadas7 >= MADRUGADAS_SEMANA) return Sugestao(Modo.SINAIS, tr("Você já fez $madrugadas7 madrugadas em 7 dias.", "You have already done $madrugadas7 wake-back-to-bed nights in 7 days."))
        if (a.isEmpty()) return Sugestao(Modo.SINAIS, tr("É o jeito mais leve de começar.", "It is the gentlest way to start."))
        if (a.size < MINIMO || b.size < MINIMO) return (if (b.size < a.size) Modo.MADRUGADA else Modo.SINAIS).let { Sugestao(it, tr("Ainda estou comparando: ${a.size} com sinais, ${b.size} de madrugada.", "Still comparing: ${a.size} with cues, ${b.size} with wake back to bed.")) }
        fun nota(l: List<Sessao>) = (l.sumOf { it.pontos } + 1) / (l.size + 2)
        val x = nota(a); val y = nota(b)
        if (kotlin.math.abs(x - y) < .10) return (if (b.size < a.size) Modo.MADRUGADA else Modo.SINAIS).let { Sugestao(it, tr("Os dois jeitos estão parecidos para você. Vou alternando.", "Both modes look similar for you. I will alternate them.")) }
        val melhor = if (y > x) Modo.MADRUGADA else Modo.SINAIS; val l = s.getValue(melhor)
        return Sugestao(melhor, tr("Está indo melhor para você: deu certo em ${l.count { it.pontos == 1.0 }} de ${l.size}.", "It is working better for you: it worked in ${l.count { it.pontos == 1.0 }} of ${l.size}."))
    }
}
