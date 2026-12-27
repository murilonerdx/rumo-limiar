package app.limiar

enum class Modo(val nome: String, val explica: String) {
    SINAIS("Sinais no REM", "Você dorme a noite toda. O sinal toca baixo quando o REM é provável."),
    MADRUGADA("Madrugada", "O relógio acorda você quando um sonho provavelmente acabou. Você treina alguns minutos e volta a dormir. Até 2 noites por semana."),
    COCHILO("Cochilo", "Um treino curto e cerca de 90 minutos de sono. Funciona melhor de manhã, algumas horas depois de acordar.")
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
            if ("semDormir" in s.marcas) return if (a.vigilia > v.first()) v.last { it < a.vigilia }.let { Mudanca(a.copy(vigilia = it), "Você demorou a dormir de novo. O treino da madrugada passou de ${a.vigilia} para $it minutos.") } else null
            if ("naoAcordei" in s.marcas) return if (a.aviso < 3) Mudanca(a.copy(aviso = a.aviso + 1), "Você não acordou com o aviso. A vibração do relógio ficou mais forte.") else null
            if (s.ruim) return null
            if (m.take(2).count { "semSonho" in it.marcas } == 2 && a.janelaH < 6) return Mudanca(a.copy(janelaH = a.janelaH + .5), "Duas vezes sem sonho ao acordar. O aviso agora vem meia hora mais tarde, quando há mais REM.")
            if (m.size >= 2 && m.take(2).all { it.certo == 0 } && todas.none { "semDormir" in it.marcas } && a.vigilia < v.last()) return v.first { it > a.vigilia }.let { Mudanca(a.copy(vigilia = it), "Duas madrugadas sem resultado, mas você dormiu bem depois. O treino passou de ${a.vigilia} para $it minutos.") }
            return null
        }
        val c = novas.filter { it.modo != Modo.MADRUGADA && it.sinais > 0 }.take(3)
        if ("acordou" in s.marcas && c.count { "acordou" in it.marcas } >= 2) return when {
            a.rigor != Rigor.MIRA -> Rigor.entries[a.rigor.ordinal + 1].let { Mudanca(a.copy(rigor = it), "O sinal acordou você mais de uma vez. Agora ele toca menos: \"${it.nome}\".") }
            a.inicioH < 6 -> Mudanca(a.copy(inicioH = a.inicioH + 1), "O sinal ainda acorda você. À noite, ele agora começa após ${a.inicioH + 1} horas.")
            else -> null
        }
        if (s.ruim) return null
        if (c.size == 3 && c.all { it.certo == 0 && "acordou" !in it.marcas && "ouvi" !in it.marcas }) return when {
            a.rigor != Rigor.MAIS -> Rigor.entries[a.rigor.ordinal - 1].let { Mudanca(a.copy(rigor = it), "Três vezes sem ouvir o sinal no sonho. Agora ele toca mais: \"${it.nome}\".") }
            a.inicioH > 4 -> Mudanca(a.copy(inicioH = a.inicioH - 1), "Três vezes sem ouvir o sinal no sonho. À noite, ele agora começa após ${a.inicioH - 1} horas.")
            else -> null
        }
        return null
    }

    data class Sugestao(val modo: Modo?, val motivo: String)
    /** O que fazer hoje à noite. Testa os dois jeitos antes de escolher e nunca passa do limite de madrugadas. */
    fun sugerir(foco: Foco, todas: List<Sessao>, noites7: Int, madrugadas7: Int): Sugestao {
        if (noites7 >= 4) return Sugestao(null, "Descanse hoje. Você já fez $noites7 noites em 7 dias.")
        val s = todas.filter { it.foco == foco }.let { l -> mapOf(Modo.SINAIS to l.filter { it.modo == Modo.SINAIS }, Modo.MADRUGADA to l.filter { it.modo == Modo.MADRUGADA }) }
        val a = s.getValue(Modo.SINAIS); val b = s.getValue(Modo.MADRUGADA)
        if (madrugadas7 >= MADRUGADAS_SEMANA) return Sugestao(Modo.SINAIS, "Você já fez $madrugadas7 madrugadas em 7 dias.")
        if (a.isEmpty()) return Sugestao(Modo.SINAIS, "É o jeito mais leve de começar.")
        if (a.size < MINIMO || b.size < MINIMO) return (if (b.size < a.size) Modo.MADRUGADA else Modo.SINAIS).let { Sugestao(it, "Ainda estou comparando: ${a.size} com sinais, ${b.size} de madrugada.") }
        fun nota(l: List<Sessao>) = (l.sumOf { it.pontos } + 1) / (l.size + 2)
        val x = nota(a); val y = nota(b)
        if (kotlin.math.abs(x - y) < .10) return (if (b.size < a.size) Modo.MADRUGADA else Modo.SINAIS).let { Sugestao(it, "Os dois jeitos estão parecidos para você. Vou alternando.") }
        val melhor = if (y > x) Modo.MADRUGADA else Modo.SINAIS; val l = s.getValue(melhor)
        return Sugestao(melhor, "Está indo melhor para você: deu certo em ${l.count { it.pontos == 1.0 }} de ${l.size}.")
    }
}
