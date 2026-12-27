package app.limiar

enum class Foco(val nome: String) { LUCIDO("Sonho lúcido"), PROJECAO("Viagem astral") }
data class Lugar(val id: String, val nome: String, val frase: String, val ver: List<String>, val entrada: List<String>, val andar: List<String>) {
    companion object {
        val todos by lazy { recurso("lugares.tsv").trim().lines().map { l -> l.split('\t').let { Lugar(it[0], it[1], it[2], it[3].split('|'), it[4].split('|'), it[5].split('|')) } } }
    }
}

/** Um momento do treino. Sem [texto], toca o sinal. [grava] é por quantos segundos o app grava a voz depois da frase. */
data class Momento(val t: Int, val texto: String?, val volume: Double, val grava: Int = 0)

/** O que a pessoa escreveu e escolheu para o treino. [repete] 0 deixa o app decidir. */
data class Pessoal(val frase: String = "", val avisos: List<String> = listOf(), val repete: Int = 0, val pausas: Double = 1.0) {
    val falas get() = avisos.map { "Quando aparecer $it, vou lembrar que estou sonhando." } + listOf(frase).filter { it.isNotBlank() }
}

/** Treino falado, todo de olhos fechados. Os intervalos do fim são os do estudo de Konkoly e colegas (2024). */
object Roteiro {
    private val INTERVALOS = listOf(45, 70, 55, 65, 70, 80, 65, 60, 75, 75, 90, 120)
    private val MENTE = mapOf(
        Foco.LUCIDO to listOf(
            "Ao ouvir este som, você desperta por dentro.",
            "Repare onde está a sua atenção. O que é diferente do normal agora?",
            "Sinta o corpo, a respiração, as imagens. Pergunte: isto é um sonho?",
            "Fique lúcido e curioso, até o próximo som."),
        Foco.PROJECAO to listOf(
            "Ao ouvir este som, o corpo dorme e a mente desperta.",
            "Sinta um balanço leve, como na água.",
            "Sem mexer o corpo, imagine que você rola para o lado e sai da cama.",
            "Fique atento e calmo, até o próximo som."))

    fun montar(foco: Foco, lugar: Lugar?, completo: Boolean, meu: Pessoal = Pessoal()): List<Momento> {
        val r = ArrayList<Momento>(); var t = 4
        fun diz(s: String, pausa: Int) { r += Momento(t, s, 0.0); t += 2 + s.length / 12 + (pausa * meu.pausas).toInt() }
        fun som(depois: Int) { r += Momento(t, null, 0.0); t += depois }
        diz("Feche os olhos. Daqui em diante, você só escuta.", 5)
        diz("O celular fica ao lado do travesseiro. O relógio, no pulso.", 5)
        diz("Solte a testa. Solte a mandíbula.", 9)
        diz("Os ombros descem. Os braços ficam pesados.", 9)
        diz("Solte a barriga, as pernas e os pés.", 9)
        diz("Respire sem esforço. Cada saída de ar afunda mais o corpo.", 16)
        if (lugar != null) {
            lugar.ver.forEach { diz(it, 7) }
            lugar.entrada.forEach { diz(it, 9) }
            lugar.andar.forEach { diz(it, 18) }
        }
        diz("Agora, o seu sinal. Ele vai voltar durante os seus sonhos.", 3)
        val mente = MENTE.getValue(foco)
        repeat(if (meu.repete > 0) meu.repete else if (completo) 4 else 1) { som(6); mente.forEach { diz(it, 7) } }
        lugar?.let { diz(it.frase, 6) }
        meu.falas.forEach { diz(it, 7) }
        diz("O som volta mais algumas vezes, sem instruções. Desperte por dentro a cada som e deixe o sono vir.", 8)
        INTERVALOS.forEach { som(it) }
        // Voz e sinal só diminuem ao longo do treino.
        return r.map { it.copy(volume = 1 - .6 * it.t / t) }
    }
    private val VOLTA = mapOf(
        Foco.LUCIDO to listOf(
            "Volte a esse sonho na imaginação, um pouco antes do que era estranho.",
            "O estranho aparece. Desta vez, você percebe: isto é um sonho.",
            "Olhe suas mãos no sonho. Escolha o que fazer agora.",
            "Repita por dentro: quando eu sonhar de novo, vou lembrar que estou sonhando."),
        Foco.PROJECAO to listOf(
            "Deixe o corpo pesado e imóvel. Só a atenção fica acordada.",
            "Sinta um balanço leve, da cabeça aos pés.",
            "Sem mexer o corpo, imagine que você rola para o lado e flutua acima da cama.",
            "Repita por dentro: meu corpo dorme, e eu continuo desperto."))
    /** Tempo acordado de madrugada, em minutos. */
    val VIGILIAS = listOf(5, 10, 30)

    /** Treino da madrugada: lembrar o sonho, achar o que era estranho, voltar a ele e dormir de novo. */
    fun madrugada(foco: Foco, lugar: Lugar?, minutos: Int, grava: Boolean, meu: Pessoal = Pessoal()): List<Momento> {
        val r = ArrayList<Momento>(); var t = 2; val fim = minutos * 60
        fun diz(s: String, pausa: Int, g: Int = 0) { r += Momento(t, s, 0.0, g); t += 2 + s.length / 12 + pausa }
        fun som(depois: Int) { r += Momento(t, null, 0.0); t += depois }
        diz("Você acordou de propósito. Fique parado, de olhos fechados.", 6)
        diz("O que você estava sonhando? Procure uma imagem, um lugar ou uma sensação.", 20)
        if (grava) { val s = if (minutos <= 5) 45 else 75; diz("Conte em voz alta, no presente. Estou gravando.", s + 4, s) } else diz("Conte para si, por dentro, do fim para o começo.", 40)
        diz("Se não lembrou de nada, tudo bem. Use um sonho antigo.", 6)
        diz("O que havia de estranho nesse sonho? Esse é o seu aviso.", 15)
        if (minutos >= 30) {
            diz("Agora, sente-se na cama por alguns minutos, com a luz apagada. Isso ajuda a mente a despertar.", 200)
            lugar?.let { l -> l.ver.forEach { diz(it, 12) }; l.andar.forEach { diz(it, 30) } }
            diz("Deite de novo e solte o corpo.", 20)
        }
        val volta = VOLTA.getValue(foco); val pausa = if (minutos <= 5) 5 else 12
        meu.falas.forEach { diz(it, 7) }
        do { volta.forEach { diz(it, pausa) }; som(12) } while (t < fim - if (minutos <= 5) 90 else 150)
        diz("Pronto. Deixe o sono vir. O sinal volta mais tarde, bem baixo.", 5)
        som(30); som(30)
        return r.map { it.copy(volume = 1 - .6 * it.t / t) }
    }
    fun duracao(r: List<Momento>) = r.last().t + 120
}
