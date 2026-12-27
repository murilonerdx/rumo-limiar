package app.limiar

enum class Foco(private val n: Nome) { LUCIDO(Nome("Sonho lúcido", "Lucid dream")), PROJECAO(Nome("Viagem astral", "Out-of-body experience")); val nome get() = n.v; val id get() = n.pt }
/** [chave] é o nome salvo nas noites, igual nos dois idiomas. */
data class Lugar(val id: String, val chave: String, val nome: String, val frase: String, val ver: List<String>, val entrada: List<String>, val andar: List<String>) {
    companion object {
        private fun ler(f: String) = recurso(f).trim().lines().map { it.split('\t') }
        private val pt by lazy { ler("lugares.tsv").map { faz(it, it[1]) } }
        private val en by lazy { ler("lugares_en.tsv").mapIndexed { i, l -> faz(l, pt[i].chave) } }
        private fun faz(l: List<String>, chave: String) = Lugar(l[0], chave, l[1], l[2], l[3].split('|'), l[4].split('|'), l[5].split('|'))
        val todos get() = if (Idioma.en) en else pt
    }
}

/** Um momento do treino. Sem [texto], toca o sinal. [grava] é por quantos segundos o app grava a voz depois da frase. */
data class Momento(val t: Int, val texto: String?, val volume: Double, val grava: Int = 0)

/** O que a pessoa escreveu e escolheu para o treino. [repete] 0 deixa o app decidir. */
data class Pessoal(val frase: String = "", val avisos: List<String> = listOf(), val repete: Int = 0, val pausas: Double = 1.0) {
    val falas get() = avisos.map { tr("Quando aparecer $it, vou lembrar que estou sonhando.", "When I see $it, I will remember that I am dreaming.") } + listOf(frase).filter { it.isNotBlank() }
}

/** Treino falado, todo de olhos fechados. Os intervalos do fim são os do estudo de Konkoly e colegas (2024). */
object Roteiro {
    private val INTERVALOS = listOf(45, 70, 55, 65, 70, 80, 65, 60, 75, 75, 90, 120)
    private val MENTE get() = mapOf(
        Foco.LUCIDO to listOf(
            tr("Ao ouvir este som, você desperta por dentro.", "When you hear this sound, you wake up inside."),
            tr("Repare onde está a sua atenção. O que é diferente do normal agora?", "Notice where your attention is. What is different from normal right now?"),
            tr("Sinta o corpo, a respiração, as imagens. Pergunte: isto é um sonho?", "Feel your body, your breathing, the images. Ask: is this a dream?"),
            tr("Fique lúcido e curioso, até o próximo som.", "Stay lucid and curious until the next sound.")),
        Foco.PROJECAO to listOf(
            tr("Ao ouvir este som, o corpo dorme e a mente desperta.", "When you hear this sound, the body sleeps and the mind wakes up."),
            tr("Sinta um balanço leve, como na água.", "Feel a gentle rocking, as if on water."),
            tr("Sem mexer o corpo, imagine que você rola para o lado e sai da cama.", "Without moving your body, imagine rolling to the side and out of bed."),
            tr("Fique atento e calmo, até o próximo som.", "Stay alert and calm until the next sound.")))

    fun montar(foco: Foco, lugar: Lugar?, completo: Boolean, meu: Pessoal = Pessoal()): List<Momento> {
        val r = ArrayList<Momento>(); var t = 4
        fun diz(s: String, pausa: Int) { r += Momento(t, s, 0.0); t += 2 + s.length / 12 + (pausa * meu.pausas).toInt() }
        fun som(depois: Int) { r += Momento(t, null, 0.0); t += depois }
        diz(tr("Feche os olhos. Daqui em diante, você só escuta.", "Close your eyes. From here on, you only listen."), 5)
        diz(tr("O celular fica ao lado do travesseiro. O relógio, no pulso.", "The phone stays beside your pillow. The watch, on your wrist."), 5)
        diz(tr("Solte a testa. Solte a mandíbula.", "Relax your forehead. Relax your jaw."), 9)
        diz(tr("Os ombros descem. Os braços ficam pesados.", "Your shoulders drop. Your arms grow heavy."), 9)
        diz(tr("Solte a barriga, as pernas e os pés.", "Relax your belly, your legs and your feet."), 9)
        diz(tr("Respire sem esforço. Cada saída de ar afunda mais o corpo.", "Breathe without effort. Each breath out sinks your body a little deeper."), 16)
        if (lugar != null) {
            lugar.ver.forEach { diz(it, 7) }
            lugar.entrada.forEach { diz(it, 9) }
            lugar.andar.forEach { diz(it, 18) }
        }
        diz(tr("Agora, o seu sinal. Ele vai voltar durante os seus sonhos.", "Now, your cue. It will come back during your dreams."), 3)
        val mente = MENTE.getValue(foco)
        repeat(if (meu.repete > 0) meu.repete else if (completo) 4 else 1) { som(6); mente.forEach { diz(it, 7) } }
        lugar?.let { diz(it.frase, 6) }
        meu.falas.forEach { diz(it, 7) }
        diz(tr("O som volta mais algumas vezes, sem instruções. Desperte por dentro a cada som e deixe o sono vir.", "The sound returns a few more times, without instructions. Wake up inside at each sound and let sleep come."), 8)
        INTERVALOS.forEach { som(it) }
        // Voz e sinal só diminuem ao longo do treino.
        return r.map { it.copy(volume = 1 - .6 * it.t / t) }
    }
    private val VOLTA get() = mapOf(
        Foco.LUCIDO to listOf(
            tr("Volte a esse sonho na imaginação, um pouco antes do que era estranho.", "Go back to that dream in your imagination, a little before the strange part."),
            tr("O estranho aparece. Desta vez, você percebe: isto é um sonho.", "The strange thing appears. This time, you notice: this is a dream."),
            tr("Olhe suas mãos no sonho. Escolha o que fazer agora.", "Look at your hands in the dream. Choose what to do now."),
            tr("Repita por dentro: quando eu sonhar de novo, vou lembrar que estou sonhando.", "Repeat inside: when I dream again, I will remember that I am dreaming.")),
        Foco.PROJECAO to listOf(
            tr("Deixe o corpo pesado e imóvel. Só a atenção fica acordada.", "Let your body be heavy and still. Only your attention stays awake."),
            tr("Sinta um balanço leve, da cabeça aos pés.", "Feel a gentle rocking, from head to toe."),
            tr("Sem mexer o corpo, imagine que você rola para o lado e flutua acima da cama.", "Without moving your body, imagine rolling to the side and floating above the bed."),
            tr("Repita por dentro: meu corpo dorme, e eu continuo desperto.", "Repeat inside: my body sleeps, and I stay awake.")))
    /** Tempo acordado de madrugada, em minutos. */
    val VIGILIAS = listOf(5, 10, 30)

    /** Treino da madrugada: lembrar o sonho, achar o que era estranho, voltar a ele e dormir de novo. */
    fun madrugada(foco: Foco, lugar: Lugar?, minutos: Int, grava: Boolean, meu: Pessoal = Pessoal()): List<Momento> {
        val r = ArrayList<Momento>(); var t = 2; val fim = minutos * 60
        fun diz(s: String, pausa: Int, g: Int = 0) { r += Momento(t, s, 0.0, g); t += 2 + s.length / 12 + pausa }
        fun som(depois: Int) { r += Momento(t, null, 0.0); t += depois }
        diz(tr("Você acordou de propósito. Fique parado, de olhos fechados.", "You woke up on purpose. Stay still, with your eyes closed."), 6)
        diz(tr("O que você estava sonhando? Procure uma imagem, um lugar ou uma sensação.", "What were you dreaming? Look for an image, a place or a feeling."), 20)
        if (grava) { val s = if (minutos <= 5) 45 else 75; diz(tr("Conte em voz alta, no presente. Estou gravando.", "Tell it out loud, in the present tense. I am recording."), s + 4, s) } else diz(tr("Conte para si, por dentro, do fim para o começo.", "Tell it to yourself, inside, from the end to the beginning."), 40)
        diz(tr("Se não lembrou de nada, tudo bem. Use um sonho antigo.", "If you remember nothing, that is fine. Use an old dream."), 6)
        diz(tr("O que havia de estranho nesse sonho? Esse é o seu aviso.", "What was strange in that dream? That is your dream sign."), 15)
        if (minutos >= 30) {
            diz(tr("Agora, sente-se na cama por alguns minutos, com a luz apagada. Isso ajuda a mente a despertar.", "Now sit up in bed for a few minutes, with the light off. This helps the mind wake up."), 200)
            lugar?.let { l -> l.ver.forEach { diz(it, 12) }; l.andar.forEach { diz(it, 30) } }
            diz(tr("Deite de novo e solte o corpo.", "Lie down again and relax your body."), 20)
        }
        val volta = VOLTA.getValue(foco); val pausa = if (minutos <= 5) 5 else 12
        meu.falas.forEach { diz(it, 7) }
        do { volta.forEach { diz(it, pausa) }; som(12) } while (t < fim - if (minutos <= 5) 90 else 150)
        diz(tr("Pronto. Deixe o sono vir. O sinal volta mais tarde, bem baixo.", "Done. Let sleep come. The cue returns later, very softly."), 5)
        som(30); som(30)
        return r.map { it.copy(volume = 1 - .6 * it.t / t) }
    }
    fun duracao(r: List<Momento>) = r.last().t + 120
}
