package app.limiar

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.*
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.ln
import kotlin.math.pow

class Tela : Activity() {
    private val d by lazy { Diario(this) }
    private val mao = Handler(Looper.getMainLooper())
    private lateinit var col: LinearLayout
    private var gravador: MediaRecorder? = null
    private var tocador: MediaPlayer? = null
    private var fase = Noite.Momento.NADA
    private var etapa = Noite.Etapa.DORMINDO
    private var aba = 0
    /** Tela aberta por cima da aba; o botão voltar do sistema fecha. */
    private var dentro = false
    private var estado: TextView? = null
    private val dp by lazy { resources.displayMetrics.density }

    override fun onCreate(s: Bundle?) { super.onCreate(s); aba = s?.getInt("aba") ?: 0; inicio() }
    override fun onSaveInstanceState(o: Bundle) { super.onSaveInstanceState(o); o.putInt("aba", aba) }
    override fun onResume() { super.onResume(); if (Noite.fase != fase || Noite.fase != Noite.Momento.NADA) inicio(); laco(); copiar() }
    override fun onPause() { mao.removeCallbacksAndMessages(null); super.onPause() }
    override fun onStop() { pararAudio(); copiar(); super.onStop() }
    /** Atualiza a cópia ao abrir e ao sair, se ela estiver ligada. */
    private fun copiar() { val n = Nuvem(applicationContext); if (d.doando) Nuvem.fazer(n::doar); if (n.ligada) Nuvem.fazer(n::sincronizar) }
    @Deprecated("Basta para esta tela") override fun onBackPressed() { if (dentro) { pararAudio(); inicio() } else @Suppress("DEPRECATION") super.onBackPressed() }
    private fun laco() {
        if (Noite.fase != fase || Noite.etapa != etapa) inicio()
        estado?.text = if (Noite.fase == Noite.Momento.TESTE) conferir().first else situacao()
        mao.postDelayed(::laco, 1500)
    }

    // ---- peças ----
    private fun nova(abas: Boolean = false) {
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(px(22), px(24), px(22), px(40)) }
        estado = null; fase = Noite.fase; etapa = Noite.etapa; dentro = !abas
        val rola = ScrollView(this).apply { isFillViewport = true; val larga = resources.configuration.screenWidthDp > 640
            addView(FrameLayout(context).apply { addView(col, FrameLayout.LayoutParams(if (larga) px(600) else -1, -1, Gravity.CENTER_HORIZONTAL)) }) }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.BLACK); fitsSystemWindows = true
            addView(rola, LinearLayout.LayoutParams(-1, 0, 1f))
            if (abas) addView(LinearLayout(context).apply {
                isBaselineAligned = false
                setBackgroundColor(Color.rgb(16, 12, 10))
                ABAS.forEach { (i, n) -> addView(Button(context).apply { text = n; isAllCaps = false; maxLines = 1; setAutoSizeTextTypeUniformWithConfiguration(10, (14 * resources.configuration.fontScale).toInt().coerceIn(14, 20), 1, android.util.TypedValue.COMPLEX_UNIT_DIP); stateListAnimator = null; background = null; isSelected = i == aba; setTextColor(if (i == aba) OURO else FRACO); setPadding(0, 0, 0, 0); setOnClickListener { aba = i; inicio() } }, LinearLayout.LayoutParams(0, px(56), 1f)) }
            })
        })
    }
    private fun px(v: Int) = (v * dp).toInt()
    private fun titulo(s: String) = texto(s, 28f, OURO, 0)
    private fun secao(s: String) = texto(s, 21f, OURO, 30)
    private fun nota(s: String) = texto(s, 14f, FRACO, 4)
    private fun texto(s: String, tam: Float = 17f, cor: Int = CLARO, topo: Int = 10) = TextView(this).apply { text = s; textSize = tam; setTextColor(cor); setLineSpacing(0f, 1.15f) }.also { põe(it, topo) }
    private fun põe(v: View, topo: Int = 10, alt: Int = -2) { col.addView(v, LinearLayout.LayoutParams(-1, alt).apply { topMargin = px(topo) }) }
    private fun par(a: String, b: String, topo: Int = 6) = põe(LinearLayout(this).apply {
        addView(TextView(context).apply { text = a; textSize = 16f; setTextColor(FRACO) }, LinearLayout.LayoutParams(0, -2, 1f)); addView(TextView(context).apply { text = b; textSize = 16f; setTextColor(CLARO); gravity = Gravity.END }, LinearLayout.LayoutParams(0, -2, 1.3f))
    }, topo)
    private fun botao(s: String, forte: Boolean = true, topo: Int = 14, f: () -> Unit) = Button(this).apply {
        text = s; isAllCaps = false; textSize = 17f; stateListAnimator = null; minHeight = px(54); setPadding(px(14), px(8), px(14), px(8)); setTextColor(if (forte) Color.BLACK else CLARO)
        background = GradientDrawable().apply { cornerRadius = 14 * dp; if (forte) setColor(OURO) else { setColor(Color.rgb(16, 12, 10)); setStroke(px(1), Color.rgb(80, 60, 40)) } }
        setOnClickListener { f() }
    }.also { põe(it, topo) }
    private fun escolha(rotulo: String, itens: List<String>, atual: Int, f: (Int) -> Unit) {
        lateinit var b: Button; var sel = atual
        b = botao("$rotulo: ${itens[atual]}", false, 10) { caixa().setTitle(rotulo).setSingleChoiceItems(itens.toTypedArray(), sel) { j, i -> sel = i; f(i); b.text = "$rotulo: ${itens[i]}"; j.dismiss() }.show() }
    }
    private fun chave(s: String, v: Boolean, f: (Boolean) -> Unit) = põe(Switch(this).apply { text = s; textSize = 17f; setTextColor(CLARO); isChecked = v; minHeight = px(48); setOnCheckedChangeListener { _, x -> f(x) } })
    private fun caixa() = AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
    private fun avisa(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
    private fun campo(s: String, dica: String) = EditText(this).apply { hint = dica; setHintTextColor(FRACO); setTextColor(CLARO); textSize = 17f; minLines = 3; gravity = Gravity.TOP; setText(s) }.also { põe(it, 14) }

    // ---- telas ----
    fun inicio() {
        if (Noite.fase == Noite.Momento.NADA && d.ativa > 0) d.ativa = 0 // noite que o sistema encerrou: já está no diário
        when {
            !d.aceito -> cuidado()
            Noite.fase == Noite.Momento.TESTE -> teste()
            Noite.fase != Noite.Momento.NADA -> andamento()
            else -> { nova(true); when (aba) { 0 -> casa(); 1 -> noites(); 2 -> diario(); 4 -> testes(); else -> ajustes() } }
        }
    }
    fun abrir(i: Int) { aba = i; inicio() }
    private fun cuidado() {
        nova(); titulo("Antes de usar")
        texto("Este app toca sons enquanto você dorme. Isso pode deixar o sono mais agitado.")
        texto("Não use sem orientação profissional se você tem epilepsia, psicose, mania ou dissociação.")
        texto("Não dirija logo após uma sessão ou uma noite ruim.")
        texto("Nunca faça algo perigoso para testar se é um sonho.")
        texto("Se houver sensação de irrealidade, medo frequente ou noites ruins seguidas, o app faz uma pausa de 14 dias.")
        texto("Sono, voz e relatos ficam só neste celular. O app só usa a internet se você ligar a cópia na nuvem ou o envio de noites.")
        botao("Entendi e posso usar") { d.aceito = true; pedir(); inicio() }
    }

    // ---- aba Noite ----
    private fun casa() {
        titulo("Limiar")
        val ultima = d.noites().firstOrNull()?.takeIf { System.currentTimeMillis() - it < 36 * 3600_000L }; val j = ultima?.let { d.ler(it) }
        if (ultima != null && j != null && !j.has("relato")) botao("Contar como foi a noite") { relato(ultima) }
        if (d.pausaAte > System.currentTimeMillis()) { texto("Pausa até ${d.data(d.pausaAte)}", 21f); texto("Pelo que você contou, é melhor descansar. Se o mal-estar continuar, procure um profissional de saúde."); return }
        val s = Saida.atual(this)
        põe(Ciclos(this), 6, px(if (d.noites().isEmpty()) 118 else 84)); if (d.noites().isEmpty()) nota("Uma noite: o som toca baixo nos trechos dourados, quando os sonhos são mais longos.")
        texto("Deite, toque em começar e feche os olhos. O resto é por voz e som."); if (d.noites().isEmpty()) botao("Como funciona", false) { como() }
        val teste = d.pergunta; val sorteada = teste != null && d.noiteDeTeste
        if (teste != null) chave("Noite do teste: ${teste.nome}", d.noiteDeTeste) { d.noiteDeTeste = it; inicio() }
        val modo = if (sorteada) d.config(true).modo else d.modo
        val g = d.sugestao(); val livre = d.recentes(Modo.MADRUGADA) < Refino.MADRUGADAS_SEMANA
        if (sorteada) texto(if (teste!!.cego) "O app já sorteou como será esta noite. Você só descobre no fim do teste." else "Sorteado para hoje: ${if (d.ladoDeHoje() == 0) teste.a else teste.b}.", 16f, OURO, 14)
        else {
            texto((g.modo?.let { "Para hoje: ${it.nome}. " } ?: "") + g.motivo, 16f, OURO, 14)
            escolha("Jeito", Modo.entries.map { it.nome }, d.modo.ordinal) { d.modo = Modo.entries[it]; inicio() }
            nota(d.modo.explica)
        }
        escolha("Treino", Foco.entries.map { it.nome }, d.foco.ordinal) { d.foco = Foco.entries[it] }
        val l = listOf("Um por noite", "Nenhum") + Lugar.todos.map { it.nome }
        escolha("Lugar", l, when (d.lugar) { -1 -> 0; -2 -> 1; else -> d.lugar + 2 }) { d.lugar = when (it) { 0 -> -1; 1 -> -2; else -> it - 2 } }
        if (modo == Modo.MADRUGADA && !livre) nota(if (sorteada) "Você já fez 2 madrugadas nesta semana. Descanse hoje, ou desligue \"Noite do teste\"." else "Você já fez 2 madrugadas nesta semana. Escolha outro jeito para proteger o seu sono.")
        else botao(if (modo == Modo.COCHILO) "Começar o cochilo" else "Começar a noite", j == null || j.has("relato")) { comecar() }
        if (modo == Modo.COCHILO) nota("Não use o cochilo como despertador: o aviso do fim é baixo.")
        nota(if (s.fone) "O som sai por: ${s.nome}." else "O som sai pelo celular. Conecte o fone antes, se quiser usá-lo.")
        botao("Conferir tudo antes de dormir", false, 18) { pedir(); ligar(Noite.TESTE) }
        if (!getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)) {
            texto("O Android pode fechar o app durante a noite.", 14f, FRACO, 18)
            botao("Permitir que rode a noite toda", false, 6) { runCatching { startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))) } }
        }
        if (ultima != null && j != null && j.has("relato")) { secao("Última noite"); resumoCurto(j, NoiteVista(j, ultima)); botao("Ver a noite", false) { detalhe(ultima) } }
    }
    /** O caminho de uma noite, em cinco passos. */
    fun como() {
        nova(); titulo("Como funciona"); põe(Ciclos(this), 10, px(118))
        listOf("Antes de dormir" to "Uma voz calma ensina o sinal. Você aprende que ouvir esse som quer dizer: isto pode ser um sonho.",
            "Você dorme" to "O relógio mede movimento e batimento e calcula a chance de você estar sonhando. Isso é o sono REM.",
            "O sinal toca" to "Quando o REM é provável, o celular ou o fone toca o som bem baixo. A ideia é entrar no sonho, não acordar você.",
            "Você percebe" to "Se notar o som no sonho, lembre: estou sonhando. Fique calmo e olhe em volta. Nem sempre acontece.",
            "De manhã" to "Conte como foi. O app muda no máximo um ajuste por vez, com base no que funcionou para você.").forEachIndexed { i, (a, b) -> secao("${i + 1}. $a"); texto(b) }
        nota("Se o som acordar você, baixe o volume em Ajustes. Não há garantia de sonho lúcido."); botao("Voltar", true, 24) { abrir(0) }
    }
    private fun resumoCurto(j: JSONObject, v: NoiteVista) {
        v.resumo?.let { r -> par("Dormindo", Diario.tempo(r.dormindo)); par("REM", Diario.tempo(r.minutos(Fase.REM))); par("Despertares", r.despertares.size.toString()) }
        if (!d.escondida(j)) par("Sinais", v.sinais.size.toString())
    }
    private fun comecar() {
        if ((d.modo != Modo.COCHILO || d.pergunta != null && d.noiteDeTeste) && d.recentes() >= 4) caixa().setTitle("Descanse hoje?").setMessage("Você já fez ${d.recentes()} noites em 7 dias. Noites sem sinal protegem o seu sono.").setPositiveButton("Descansar", null).setNegativeButton("Começar mesmo assim") { _, _ -> ligar(null) }.show()
        else ligar(null)
    }
    private fun ligar(acao: String?) { abreRelogio(applicationContext); startForegroundService(Intent(this, Noite::class.java).setAction(acao ?: "noite")); mao.postDelayed(::inicio, 400) }
    private fun parar(depois: () -> Unit) { stopService(Intent(this, Noite::class.java)); mao.postDelayed(depois, 900) }

    private fun volumes() {
        for (f in listOf(true, false)) {
            texto(if (f) "Volume no fone" else "Volume no alto-falante", topo = 18)
            põe(SeekBar(this).apply {
                max = 100; progress = (ln(d.volume(f) / .002) / ln(250.0) * 100).toInt().coerceIn(0, 100); contentDescription = if (f) "Volume do sinal no fone" else "Volume do sinal no alto-falante"; minimumHeight = px(48)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(b: SeekBar?, p: Int, u: Boolean) { if (u) d.volume(f, .002 * 250.0.pow(p / 100.0)) }
                    override fun onStartTrackingTouch(b: SeekBar?) = Unit
                    override fun onStopTrackingTouch(b: SeekBar?) = Unit
                })
            }, 2)
        }
        nota("Deixe tão baixo que você quase não ouça com a cabeça no travesseiro.")
    }
    private fun teste() {
        nova(); titulo("Teste")
        texto("O sinal toca a cada 9 segundos."); volumes(); if (d.mascara.isNotEmpty()) brilho()
        secao("Conferir tudo"); estado = texto(conferir().first, 17f, CLARO, 8)
        nota("O relógio abre sozinho. Na primeira vez, permita os sensores nele. O batimento chega em até um minuto.")
        botao("Abrir de novo no relógio", false) { abreRelogio(applicationContext); avisa("Olhe o relógio.") }
        botao("Terminar") { parar(::inicio) }
    }
    private fun andamento() {
        nova(); col.gravity = Gravity.CENTER_VERTICAL
        val treino = Noite.fase == Noite.Momento.TREINO
        if (treino) texto("Feche os olhos.\nA tela pode apagar.", 26f, Color.rgb(150, 105, 55))
        estado = texto(situacao(), 16f, Color.rgb(130, 105, 80), 18)
        if (!treino) botao(when (etapa) { Noite.Etapa.CHAMANDO -> "Estou acordado"; Noite.Etapa.DESPERTO -> "Quero dormir agora"; else -> "Acordei, vou voltar a dormir" }, false, 40) { startService(Intent(this, Noite::class.java).setAction(Noite.ACORDEI)); if (etapa == Noite.Etapa.DORMINDO) avisa("Marcado.") }
        botao(if (treino) "Parar" else "Levantei. Quero contar", false, if (treino) 40 else 14) { parar { val u = d.noites().firstOrNull(); if (!treino && u != null) relato(u) else inicio() } }
    }
    /** Lista do que está pronto (✓) e do que falta (○), e se está tudo certo. */
    internal fun conferir(): Pair<String, Boolean> {
        val e = Noite.ultima; val s = Saida.atual(this); val b = getSystemService(BatteryManager::class.java); val l = ArrayList<Pair<Boolean, String>>()
        l += if (!Noite.relogioOk() || e == null) false to "Relógio: esperando" else if (e.batimento == null) false to "Relógio: aperte um pouco a pulseira" else if (e.bateria in 0..59) false to "Relógio: ${e.batimento!!.toInt()} batimentos, mas carregue. Bateria ${e.bateria}%" else true to "Relógio: ${e.batimento!!.toInt()} batimentos, bateria ${e.bateria}%"
        l += true to if (s.fone) "Som: ${s.nome}" else "Som: alto-falante do celular"
        if (s.fone && d.toquesNoFone) l += if (Noite.toqueFone.isEmpty()) false to "Toque no fone: dê 1, 2 e 3 toques" else true to "Toque no fone: ${Noite.toqueFone}"
        if (d.mascara.isNotEmpty() && d.canal != Canal.SOM) l += when { !Mascara.liberada(this) -> false to "Máscara: permita o Bluetooth em Ajustes"; !Mascara.radioLigado(this) -> false to "Máscara: ligue o Bluetooth do celular"; !Mascara.pronta -> false to "Máscara: procurando a caixinha"; Mascara.bloqueada -> false to "Máscara: toque no botão da caixa para liberar"; else -> true to "Máscara: conectada" }
        l += if (b.isCharging) true to "Celular: na tomada" else false to "Celular: ponha na tomada para dormir"
        l += if (getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)) true to "Celular: roda a noite toda" else false to "Celular: permita que rode a noite toda, na aba Noite"
        val falta = l.count { !it.first }
        return l.joinToString("\n") { (if (it.first) "✓ " else "○ ") + it.second } + "\n\n" + (if (falta == 0) "Tudo pronto para dormir." else if (falta == 1) "Falta 1 item." else "Faltam $falta itens.") to (falta == 0)
    }
    private fun situacao(): String {
        val e = Noite.ultima; val t = Noite.fase == Noite.Momento.TESTE; val s = Saida.atual(this)
        val r = when {
            Noite.relogioOk() && e != null -> "Relógio conectado. " + (e.batimento?.let { "${it.toInt()} batimentos por minuto. " } ?: "Sem batimento: ajuste a pulseira. ") + "Bateria ${e.bateria}%."
            t -> "Relógio: esperando."
            else -> "Relógio ainda não conectado. Se ele não abriu sozinho, abra o Limiar nele e toque em Começar. " + when (Noite.modo) { Modo.SINAIS -> "Sem ele, os sinais tocam a partir de 6 horas."; Modo.MADRUGADA -> "Sem ele, uma voz baixa acorda você em hora fixa."; Modo.COCHILO -> "Sem ele, os sinais tocam a partir de 40 minutos." }
        }
        return r + "\n" + (if (s.fone) "Som: ${s.nome}." else "Som: alto-falante do celular.") + (if (d.mascara.isNotEmpty() && (t || Noite.canal != Canal.SOM)) "\n" + Mascara.situacao() else "") + if (t && s.fone) "\nToque no fone: ${Noite.toqueFone.ifEmpty { "nenhum ainda" }}." else ""
    }

    // ---- aba Noites ----
    private fun noites() {
        titulo("Suas noites"); val n = d.noites()
        if (n.isEmpty()) { texto("Depois da primeira noite, aparecem aqui os horários, as fases do sono, os sinais e o que você viveu."); return }
        botao("Seu padrão de REM", false) { padrao() }
        val c = d.contadas()
        texto("Percebeu que era sonho em ${c.count { it.lucido }} de ${c.size} noites contadas. Sentiu sair do corpo em ${c.count { it.saiu }}.")
        val p = Padroes.comparar(c)
        if (p.isNotEmpty()) {
            secao("O que funciona para você")
            for ((g, l) in p) { texto(g, 16f, CLARO, 14); l.forEach { par(it.grupo, "lúcido ${it.lucido} de ${it.noites}, saída ${it.saiu} de ${it.noites}", 2) } }
            nota("Com poucas noites, diferenças podem ser só acaso.")
        } else nota("Com 3 noites de cada tipo, o app compara o que funciona melhor para você.")
        secao("Noite a noite")
        for (id in n.take(60)) { val j = d.ler(id) ?: continue; val m = j.optJSONObject("relato")?.optJSONArray("marcas").lista()
            botao("${d.data(id)}, ${j.optString("foco").lowercase()}\n${if (d.escondida(j)) "Noite do teste" else "${j.optInt("toques")} sinais"}" + (if ("lucido" in m) ", lúcido" else "") + (if ("saida" in m) ", saída do corpo" else "") + (if (!j.has("relato")) ", falta contar" else ""), false, 8) { detalhe(id) } }
        botao("Copiar tudo para conversar", false, 20) { getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Limiar", d.resumo())); avisa("Copiado.") }
    }
    /** O que o app aprendeu com esta pessoa e quanto isso melhora a previsão. */
    fun padrao() {
        nova(); titulo("Seu padrão de REM"); val l = d.remDasNoites(); val n = l.map { it.second }; val p = Perfil.padrao(n)
        texto(if (p.noites == 0) "Ainda sem noites com fases do sono. Abaixo está o padrão médio de outras pessoas. Ele muda a cada noite sua." else "Aprendido com ${p.noites} ${if (p.noites == 1) "noite sua" else "noites suas"}. Cada nova noite corrige um pouco.")
        secao("Quando seu REM começa"); par("Primeiro REM", "${Diario.tempo(p.primeiro)} após dormir"); par("Um novo a cada", Diario.tempo(p.ciclo))
        if (p.noites > 0) {
            // Mediana da hora de dormir, contada a partir do meio-dia para não quebrar à meia-noite.
            val h = l.take(14).map { (t, _) -> java.util.Calendar.getInstance().run { timeInMillis = t; (get(java.util.Calendar.HOUR_OF_DAY) * 60 + get(java.util.Calendar.MINUTE) + 720) % 1440 } }.sorted().let { it[it.size / 2] }
            fun hora(m: Double) = ((h + m).toInt() + 720).mod(1440).let { "%d:%02d".format(it / 60, it % 60) }
            secao("Previsão para a próxima noite"); nota("Se você dormir por volta das ${hora(0.0)}, como costuma:"); p.previsao().forEachIndexed { i, m -> par("${i + 1}º REM", "perto das ${hora(m)}") }
        }
        nota("O horário varia de uma noite para outra, mesmo na mesma pessoa. Erros de 20 minutos ou mais são normais. Por isso o som segue o relógio, não esta previsão.")
        Perfil.erro(n.reversed())?.let { (a, b) -> secao("Está melhorando?"); par("Erro com o padrão comum", Diario.tempo(a)); par("Erro com o seu padrão", Diario.tempo(b)); nota(if (b < a - 2) "O seu padrão já prevê melhor." else "Por enquanto, o seu padrão não prevê melhor que o comum.") }
        secao("Detector ajustado a você"); val c = d.corte(); val k = d.chances().size
        texto(when { d.limiar > 0 -> "Calibrado com o Samsung Health."; !d.aprender -> "O aprendizado está desligado."; c == null -> "Começa depois da primeira noite com relógio."; d.pergunta != null -> "Parado enquanto o teste acontece."; k < 3 -> "Aprendendo: $k de 3 noites com relógio."; else -> "Ajustado com as suas últimas $k noites com relógio." })
        par("Exigência comum", "${(d.rigor.cedo * 100).toInt()}%"); par("Sua exigência", "${Math.round((c ?: d.rigor.cedo) * 100)}%")
        nota("É a chance de REM que o relógio precisa apontar para o som tocar."); chave("Aprender com as minhas noites", d.aprender) { d.aprender = it; padrao() }
        botao("Voltar", true, 24) { abrir(1) }
    }
    fun detalhe(id: Long) {
        nova(); val j = d.ler(id) ?: return inicio(); val cega = d.escondida(j); val v = NoiteVista(j, id).also { if (cega) it.sinais.clear() }; titulo(d.data(id)); val r = v.resumo
        val modo = Diario.modoDe(j)
        texto("${modo.nome}. ${j.optString("foco")}. ${j.optString("lugar").ifEmpty { "Sem lugar" }}. Som por ${j.optString("saida").ifEmpty { "Celular" }}.", 16f, FRACO, 4)
        if (j.optInt("falhas") > 0) texto("O áudio falhou ${j.optInt("falhas")} vezes. Faça o teste de som antes da próxima noite.")
        j.optString("mudanca").takeIf { it.isNotEmpty() }?.let { secao("Ajuste para a próxima"); texto(it) }
        if (v.epocas > 1 && modo != Modo.COCHILO) põe(Grafico(this, v, d::hora), 16, px(if (v.samsung.isEmpty()) 208 else 260))
        if (r != null) {
            nota("Fases estimadas por movimento e batimento. Podem errar, principalmente entre leve e profundo.")
            secao("Horários")
            par("Treino começou", d.hora(id)); r.adormeceu?.let { par("Dormiu por volta de", d.hora(v.quando(it))) }; r.ultimaDormindo?.let { par("Acordou por volta de", d.hora(v.quando(it))) }
            par("Tempo dormindo", Diario.tempo(r.dormindo)); Fase.entries.drop(1).forEach { par(it.nome, Diario.tempo(r.minutos(it))) }
            secao("Quando acordou no meio"); if (r.despertares.isEmpty()) texto("Nenhum despertar claro."); r.despertares.forEach { par(d.hora(v.quando(it.ini)), Diario.tempo(it.minutos)) }
            secao("Períodos de REM"); if (r.periodosRem.isEmpty()) texto("Nenhum período claro."); r.periodosRem.forEach { par("${d.hora(v.quando(it.ini))} a ${d.hora(v.quando(it.fim))}", Diario.tempo(it.minutos)) }
        } else if (modo == Modo.COCHILO) { secao("Cochilo"); par("Começou", d.hora(id)); par("Duração, sem o treino", Diario.tempo(v.epocas / 2.0)); if (j.optInt("comRelogio") > 0) par("REM provável", Diario.tempo(v.remProvavel)); nota("O cochilo é curto demais para estimar as outras fases.") }
        else texto(if (j.optInt("comRelogio") > 0) "O batimento falhou em boa parte da noite. Sem ele, não dá para estimar as fases." else "Noite sem relógio: não há fases do sono para mostrar.")
        secao("Sinais"); if (cega) texto("Escondidos até o fim do teste.") else par("Tocados", v.sinais.size.toString())
        if (v.sinais.isNotEmpty()) { par("Primeiro e último", "${d.hora(v.quando(v.sinais.first()))} e ${d.hora(v.quando(v.sinais.last()))}"); if (r != null) par("Em REM, pela estimativa", "${r.sinaisEmRem} de ${v.sinais.size}"); par("Você se mexeu depois", "${j.optInt("despertares")} vezes") }
        if (v.marcas.isNotEmpty()) { secao("Durante a noite"); v.marcas.forEach { m -> if (m.tipo == "nota" && d.audio(id, "-${m.t}").exists()) botao("${d.hora(m.t)}: ouvir nota de voz", false, 8) { ouvir(d.audio(id, "-${m.t}")) } else par(d.hora(m.t), m.nome) } }
        if (Saude.existe && v.epocas > 1) {
            secao("Samsung Health")
            if (v.samsung.isEmpty()) { nota("Compare com as fases que o Samsung Health registrou."); botao("Buscar esta noite", false, 8) { buscar(id, j, v) } }
            else { par("REM pelo Limiar", r?.let { Diario.tempo(it.minutos(Fase.REM)) } ?: "sem dados"); par("REM pelo Samsung", Diario.tempo(v.samsungMin(Fase.REM))); if (!cega) par("Sinais no REM do Samsung", "${v.sinaisNoRemSamsung()} de ${v.sinais.size}"); nota("Os dois são estimativas.") }
        }
        secao("O que você viveu")
        j.optJSONObject("relato")?.let { q -> par("Sonhos lúcidos", Diario.lucidos(q).toString()); Diario.CERTO[q.optInt("certo", -1)]?.let { par("Deu certo?", it) }; q.optJSONArray("marcas").lista().forEach { texto(Diario.nomeDaMarca(it)) }; if (q.optString("texto").isNotEmpty()) texto(q.optString("texto")) }
        if (d.audio(id).exists()) botao("Ouvir meu relato", false) { ouvir(d.audio(id)) }
        botao(if (j.has("relato")) "Mudar o relato" else "Contar", !j.has("relato")) { relato(id) }
        botao("Voltar", j.has("relato")) { abrir(1) }
    }
    private fun buscar(id: Long, j: JSONObject, v: NoiteVista) {
        if (!Saude.liberado(this)) { requestPermissions(arrayOf(Saude.PERMISSAO), 3); avisa("Permita a leitura do sono e toque de novo em Buscar."); return }
        Saude.ler(this, id - 3600_000L, v.quando(v.epocas) + 3 * 3600_000L) { a, erro -> if (a != null && a.length() > 0) { d.gravar(id, j.put("samsung", a)); detalhe(id) } else avisa(erro ?: "O Samsung Health não registrou fases nesta noite.") }
    }

    // ---- relato ----
    /** Pergunta central do diário. Devolve como ler a resposta: 2 sim, 1 em parte, 0 não, -1 sem resposta. */
    private fun deuCerto(atual: Int): () -> Int {
        texto("Deu certo?", 19f, OURO, 24)
        val g = RadioGroup(this).apply { orientation = LinearLayout.HORIZONTAL }; var v = atual
        Diario.CERTO.forEach { (k, n) -> g.addView(RadioButton(this).apply { id = View.generateViewId(); text = n; textSize = 17f; setTextColor(CLARO); minHeight = px(48); isChecked = k == atual; setOnCheckedChangeListener { _, s -> if (s) v = k } }, LinearLayout.LayoutParams(0, -2, 1f)) }
        põe(g, 2); return { v }
    }
    private fun gravavel(f: File) {
        lateinit var b: Button
        b = botao(if (f.exists()) "Gravar de novo" else "Gravar minha voz") { if (gravador == null) { if (gravar(f)) b.text = "Parar de gravar" } else { pararAudio(); b.text = "Gravado. Gravar de novo" } }
    }
    fun relato(id: Long) {
        nova(); titulo("O que você viveu?")
        texto("Fique parado, de olhos fechados, e conte em voz alta."); gravavel(d.audio(id))
        val j = d.ler(id); val modo = j?.let(Diario::modoDe) ?: Modo.SINAIS; val velho = j?.optJSONObject("relato"); val marcas = velho?.optJSONArray("marcas").lista().toMutableSet()
        val certo = deuCerto(velho?.optInt("certo", -1) ?: -1)
        nota(if (d.refinar) "A resposta ajusta as próximas noites." else "O ajuste automático está desligado.")
        var sonhos = velho?.optInt("sonhos") ?: 0; var lucidos = Diario.lucidos(velho); contagem(sonhos, lucidos, { sonhos = it }, { lucidos = it })
        texto("Marque o que aconteceu", topo = 22)
        for ((k, v) in Diario.EXTRAS[modo].orEmpty() + Diario.MARCAS) põe(CheckBox(this).apply { text = v; textSize = 17f; setTextColor(CLARO); minHeight = px(48); isChecked = k in marcas; setOnCheckedChangeListener { _, s -> if (s) marcas += k else marcas -= k } }, 0)
        val t = campo(velho?.optString("texto").orEmpty(), "Escreva aqui, ou dite pelo microfone do teclado")
        botao("Guardar") {
            pararAudio(); if (lucidos > 0) marcas += "lucido" else if ("lucido" in marcas) lucidos = 1
            if (d.relatar(id, JSONObject().put("sonhos", maxOf(sonhos, lucidos)).put("lucidos", lucidos).put("certo", certo()).put("marcas", JSONArray(marcas.toList())).put("texto", t.text.toString().trim()))) abrir(0) else detalhe(id)
        }
    }

    private fun contagem(s: Int, l: Int, fs: (Int) -> Unit, fl: (Int) -> Unit) {
        val n = (0..6).map { it.toString() }
        escolha("Sonhos que lembro", n, s.coerceIn(0, 6), fs); escolha("Sonhos lúcidos", n, l.coerceIn(0, 6), fl)
        nota("Só conte como lúcido se você percebeu, durante o sonho, que estava sonhando.")
    }
    /** Manhã sem o app. Serve de comparação para as noites com ele. */
    fun manha(id: Long) {
        val velho = d.relato(id); var s = velho?.optInt("sonhos") ?: 0; var l = velho?.optInt("lucidos") ?: 0
        nova(); titulo("Manhã sem o app"); contagem(s, l, { s = it }, { l = it }); val t = campo(velho?.optString("texto").orEmpty(), "O que você sonhou?")
        botao("Guardar") { d.gravarRelato(id, JSONObject().put("tipo", Diario.MANHA).put("sonhos", maxOf(s, l)).put("lucidos", l).put("texto", t.text.toString().trim())); abrir(4) }
        if (velho != null) botao("Apagar", false) { d.apagarRelato(id); abrir(4) }
    }

    // ---- aba Teste ----
    private fun vezes(x: Double) = String.format(java.util.Locale("pt", "BR"), "%.1f", x)
    private fun testes() {
        titulo("Seus sonhos lúcidos"); val m = d.manhas(); val agora = System.currentTimeMillis()
        if (m.none { d.data(it.t) == d.data(agora) }) botao("Registrar esta manhã sem o app") { manha(agora) }
        if (m.isEmpty()) texto("Comece com 7 manhãs sem o app. Elas mostram quantos sonhos lúcidos você já tem por semana.")
        else {
            secao("Por semana")
            val sem = (m.groupBy { ((agora - it.t) / (7 * 86_400_000L)).toInt() }).toSortedMap()
            for ((k, l) in sem.entries.take(8)) par(if (k == 0) "Últimos 7 dias" else if (k == 1) "Uma semana antes" else "$k semanas antes", l.sumOf { it.lucidos }.let { "$it ${if (it == 1) "lúcido" else "lúcidos"}, ${l.size} ${if (l.size == 1) "manhã" else "manhãs"}" })
            secao("Antes e depois"); val (com, sem2) = m.partition { it.comApp }
            for ((n, l) in listOf("Sem o app" to sem2, "Com o app" to com)) par(n, if (l.isEmpty()) "sem manhãs" else "${vezes(Teste.Placar(l.size, l.sumOf { it.lucidos }).porSemana)} por semana, ${l.size} ${if (l.size == 1) "manhã" else "manhãs"}")
            nota(if (sem2.size < 7) "Faltam ${7 - sem2.size} manhãs sem o app para uma comparação justa." else "Esta comparação ainda mistura expectativa e acaso. O teste abaixo separa melhor.")
        }
        val p = d.pergunta
        if (p != null) {
            secao("Teste em andamento"); texto(p.nome, 19f); texto(p.explica, 15f, FRACO, 4)
            val (a, b) = d.placar(); val (v, lado) = Teste.veredito(a, b); val mostra = !p.cego || v == Teste.Veredito.FORTE
            par("Noites contadas", "${a.noites + b.noites}")
            if (mostra && v != Teste.Veredito.CEDO) lados(p, a, b)
            texto(when (v) { Teste.Veredito.CEDO -> "Ainda é cedo. A primeira leitura sai com ${Teste.MINIMO} noites de cada lado."; Teste.Veredito.FORTE -> "Resultado forte: ${if (lado == 0) p.a else p.b} rende mais para você."
                Teste.Veredito.INDICIO -> if (p.cego) "Há um indício de diferença. Continue para confirmar." else "Indício a favor de: ${if (lado == 0) p.a else p.b}. Continue para confirmar."; else -> "Ainda não dá para saber. A diferença pode ser acaso." })
            nota("Continue sua vida igual: mesmo horário, mesmo treino. Durante o teste, os ajustes automáticos ficam parados.")
            botao("Encerrar e ver o resultado", v == Teste.Veredito.FORTE) { caixa().setTitle("Encerrar o teste?").setMessage("Depois de ver o resultado, este teste não pode continuar.").setPositiveButton("Encerrar") { _, _ -> encerrar() }.setNegativeButton("Cancelar", null).show() }
        } else {
            secao("Teste o que funciona em você"); texto("O app sorteia como será cada noite e compara os sonhos lúcidos por semana.")
            Pergunta.entries.forEach { q -> botao(q.nome, false, 10) { propor(q) } }
            nota("Tenha paciência: diferenças do tamanho das vistas em estudos podem pedir 30 a 60 noites de cada lado.")
        }
        if (d.testes.isNotEmpty()) { secao("Testes encerrados"); d.testes.forEach { (t, s) -> texto("${d.data(t)}. $s", 15f) } }
    }
    private fun lados(p: Pergunta, a: Teste.Placar, b: Teste.Placar) = listOf(p.a to a, p.b to b).forEach { (n, x) -> val f = x.faixa(); par(n, "${emNoites(x)}"); nota("Perto de ${vezes(x.porSemana)} por semana. Faixa provável: ${vezes(f.first)} a ${vezes(f.second)}.") }
    private fun emNoites(x: Teste.Placar) = "${x.lucidos} em ${x.noites} ${if (x.noites == 1) "noite" else "noites"}"
    private fun propor(p: Pergunta) {
        if (p == Pergunta.LUZ && d.mascara.isEmpty()) { avisa("Este teste precisa da máscara de luz."); mascara(); return }
        if (p == Pergunta.VOZ && d.voz() == null) { avisa("Grave a sua voz primeiro."); fino(); return }
        val base = d.manhas().count { !it.comApp }
        caixa().setTitle(p.nome).setMessage("${p.explica}\n\nCada noite será sorteada entre \"${p.a}\" e \"${p.b}\"." + if (base < 7) "\n\nVocê tem $base de 7 manhãs sem o app. Pode começar assim mesmo." else "").setPositiveButton("Começar o teste") { _, _ -> d.comecarTeste(p); inicio() }.setNegativeButton("Cancelar", null).show()
    }
    fun encerrar() {
        val p = d.pergunta ?: return; val (a, b) = d.placar(); val (v, lado) = Teste.veredito(a, b); val bom = if (lado == 0) p.a else p.b
        val fim = when (v) { Teste.Veredito.CEDO -> "Poucas noites para concluir."; Teste.Veredito.NADA -> "Não deu para separar os dois lados."; Teste.Veredito.INDICIO -> "Indício a favor de: $bom."; Teste.Veredito.FORTE -> "Resultado forte a favor de: $bom." }
        d.encerrarTeste("${p.nome} ${p.a}: ${emNoites(a)}. ${p.b}: ${emNoites(b)}. $fim")
        nova(); titulo("Resultado"); texto(p.nome, 19f); lados(p, a, b); texto(fim, 19f, OURO, 20)
        nota("Chance estimada de \"$bom\" render mais: ${(maxOf(Teste.chance(a, b), Teste.chance(b, a)) * 100).toInt()}%. Mesmo um resultado forte pode enganar.")
        if (!p.cego && (v == Teste.Veredito.INDICIO || v == Teste.Veredito.FORTE)) botao("Usar nos meus ajustes") { d.aplicar(p, lado); avisa("Pronto."); abrir(3) }
        botao("Voltar", false) { abrir(4) }
    }

    // ---- ajuste fino ----
    fun fino() {
        nova(); titulo("Personalizar")
        if (d.pergunta != null) texto("Há um teste em andamento. Mudar algo aqui pode estragar a comparação.", 16f, OURO)
        secao("Seu sinal"); val sons = Som.entries.filter { it != Som.VOZ || d.voz() != null }
        escolha("Som", sons.map { it.nome }, sons.indexOf(d.sinal).coerceAtLeast(0)) { d.sinal = sons[it] }
        botao(if (d.voz() == null) "Gravar minha voz como sinal" else "Gravar minha voz de novo", false, 10) { gravarSinal() }
        nota("Diga algo curto e calmo, como \"isto é um sonho\". O app corta o silêncio e iguala o volume.")
        botao("Ouvir em teste", false, 10) { pedir(); ligar(Noite.TESTE) }
        secao("Seus avisos de sonho"); nota("O treino passa a dizer: \"Quando aparecer ..., vou lembrar que estou sonhando.\"")
        val achados = Avisos.achar(d.textos()); val todos = (d.avisos + achados.map { it.first }).distinct()
        todos.forEach { a -> põe(CheckBox(this).apply { text = a + (achados.firstOrNull { it.first == a }?.let { ", em ${it.second} relatos" } ?: ""); textSize = 17f; setTextColor(CLARO); minHeight = px(48); isChecked = a in d.avisos; setOnCheckedChangeListener { _, s -> d.avisos = if (s) (d.avisos + a).distinct() else d.avisos - a } }, 0) }
        if (achados.isEmpty()) nota("Quando algo se repetir em 2 relatos escritos, aparece aqui.")
        val novo = linha("", "Outro aviso, como: a casa da minha avó"); botao("Adicionar aviso", false, 8) { novo.text.toString().trim().let { if (it.isNotEmpty()) { d.avisos = (d.avisos + it).distinct().take(6); fino() } } }
        secao("Sua frase"); val f = linha(d.frase, "Hoje eu percebo que estou sonhando."); botao("Guardar frase", false, 8) { d.frase = f.text.toString().trim(); avisa("Guardada. Ela entra no treino.") }
        secao("Voz do treino"); lista("Ritmo", listOf("Bem lento" to 70, "Lento" to 82, "Normal" to 100), Math.round(d.vozRitmo * 100)) { d.vozRitmo = it / 100f }
        lista("Tom", listOf("Grave" to 80, "Médio" to 95, "Agudo" to 115), Math.round(d.vozTom * 100)) { d.vozTom = it / 100f }
        lista("Pausas", listOf("Curtas" to 70, "Normais" to 100, "Longas" to 150), d.pausas) { d.pausas = it }
        lista("Repetições do treino", listOf("Automático" to 0, "1" to 1, "2" to 2, "4" to 4, "6" to 6), d.repete) { d.repete = it }
        secao("Sinais durante o sono"); lista("Intervalo mínimo", listOf("30 segundos" to 1, "1 minuto" to 2, "2 minutos" to 4, "5 minutos" to 10), d.cada) { d.cada = it }
        lista("Máximo por noite", listOf("Sem limite" to 0, "20" to 20, "40" to 40, "80" to 80, "150" to 150), d.maximo) { d.maximo = it }
        lista("Subida do volume", listOf("Nenhuma" to 0, "Suave" to 3, "Normal" to 6), d.subida) { d.subida = it }
        lista("Cochilo", listOf("60 minutos" to 60, "90 minutos" to 90, "120 minutos" to 120), d.cochiloMin) { d.cochiloMin = it }
        secao("Detector no seu corpo")
        val (n, c) = d.calibrar(); val falta = d.noites().filter { id -> d.ler(id)?.let { !it.has("samsung") && it.optInt("comRelogio") > 240 && Diario.modoDe(it) != Modo.COCHILO } == true }.take(20)
        texto(if (d.limiar > 0) "Usando a exigência calibrada: ${d.limiar}%." else if (d.corte() != null) "Usando a exigência aprendida com as suas noites: ${Math.round(d.corte()!! * 100)}%." else "Usando o ajuste \"${d.rigor.nome}\".")
        if (c == null) nota("Com ${Calibragem.NOITES} noites do Samsung Health, o app calcula a melhor exigência para você. Já tem $n.")
        else { par("Sinais em REM, hoje", "${(c.acertoAtual * 100).toInt()}%"); par("Com a exigência pessoal", "${(c.acerto * 100).toInt()}%"); nota("Medido em $n noites, contra o Samsung Health, que também erra."); if (c.acerto > c.acertoAtual + .03) botao("Usar a exigência pessoal", true, 10) { d.limiar = Math.round(c.limiar * 100).toInt(); fino() } }
        if (d.limiar > 0) botao("Voltar à exigência comum", false, 10) { d.limiar = 0; fino() }
        if (Saude.existe && falta.isNotEmpty()) botao("Buscar ${falta.size} noites no Samsung Health", false, 10) { if (!Saude.liberado(this)) requestPermissions(arrayOf(Saude.PERMISSAO), 3) else buscarTodas(falta, 0) }
        botao("Restaurar os ajustes de fábrica", false, 30) { caixa().setTitle("Restaurar os ajustes?").setMessage("Volumes, diário, frase, avisos e voz gravada continuam.").setPositiveButton("Restaurar") { _, _ -> d.restaurar(); fino() }.setNegativeButton("Cancelar", null).show() }
        botao("Voltar", true, 10) { abrir(3) }
    }
    private fun linha(s: String, dica: String) = EditText(this).apply { hint = dica; setHintTextColor(FRACO); setTextColor(CLARO); textSize = 17f; isSingleLine = true; setText(s) }.also { põe(it, 8) }
    private fun lista(n: String, l: List<Pair<String, Int>>, atual: Int, f: (Int) -> Unit) = escolha(n, l.map { it.first }, l.indexOfFirst { it.second == atual }.coerceAtLeast(0)) { f(l[it].second) }
    private fun buscarTodas(l: List<Long>, achou: Int) {
        val id = l.firstOrNull() ?: run { avisa("$achou noites encontradas."); if (dentro) fino(); return }; val j = d.ler(id) ?: return buscarTodas(l.drop(1), achou); val v = NoiteVista(j, id)
        Saude.ler(this, id - 3600_000L, v.quando(v.epocas) + 3 * 3600_000L) { a, _ -> val ok = a != null && a.length() > 0; if (ok) d.gravar(id, j.put("samsung", a)); buscarTodas(l.drop(1), achou + if (ok) 1 else 0) }
    }
    /** Grava 5 s direto do microfone. O mesmo som serve no treino e durante o sono. */
    @android.annotation.SuppressLint("MissingPermission") private fun gravarSinal() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) { requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 2); return }
        avisa("Fale agora. Gravo por 5 segundos.")
        Thread {
            val bruto = ShortArray(5 * Sinal.TAXA)
            val ok = runCatching {
                val r = android.media.AudioRecord(MediaRecorder.AudioSource.MIC, Sinal.TAXA, android.media.AudioFormat.CHANNEL_IN_MONO, android.media.AudioFormat.ENCODING_PCM_16BIT, Sinal.TAXA * 2)
                try { r.startRecording(); var n = 0; while (n < bruto.size) { val k = r.read(bruto, n, bruto.size - n); if (k <= 0) break; n += k }; r.stop() } finally { r.release() }
                d.guardarVoz(bruto)
            }.getOrDefault(false)
            runOnUiThread { if (ok) { d.sinal = Som.VOZ; avisa("Pronto. Sua voz agora é o sinal.") } else avisa("Não ouvi a sua voz. Tente mais perto do microfone."); if (dentro && !isDestroyed) fino() }
        }.start()
    }

    // ---- aba Diário ----
    private fun diario() {
        titulo("Diário"); texto("Sonhos, viagens e meditações, com ou sem o app na noite.")
        botao("Novo relato") { solto(System.currentTimeMillis()) }
        val itens = d.relatos().map { it to false } + d.noites().filter { d.ler(it)?.has("relato") == true }.map { it to true }
        if (itens.isEmpty()) return
        val busca = EditText(this).apply { hint = "Procurar no diário"; setHintTextColor(FRACO); setTextColor(CLARO); textSize = 17f; isSingleLine = true }; põe(busca, 18)
        val lista = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; põe(lista, 4); val fora = col
        fun pinta(q: String) {
            lista.removeAllViews(); col = lista; var n = 0
            for ((id, noite) in itens.sortedByDescending { it.first }) {
                val j = (if (noite) d.ler(id)?.optJSONObject("relato") else d.relato(id)) ?: continue; val m = j.optJSONArray("marcas").lista()
                val tipo = if (!noite) j.optString("tipo") else if ("lucido" in m) "Sonho lúcido" else if ("saida" in m) "Viagem astral" else "Noite"
                val s = "${d.data(id)}. $tipo${Diario.CERTO[j.optInt("certo", -1)]?.let { ". Deu certo: ${it.lowercase()}" } ?: ""}\n${j.optString("texto").ifEmpty { "Sem texto" }.take(140)}"
                if (q.isNotBlank() && !("$tipo ${j.optString("texto")}").contains(q.trim(), true)) continue
                botao(s, false, 8) { if (noite) detalhe(id) else if (j.optString("tipo") == Diario.MANHA) manha(id) else solto(id) }.gravity = Gravity.START or Gravity.CENTER_VERTICAL
                if (++n >= 60) break
            }
            if (n == 0) texto("Nada com essa palavra."); col = fora
        }
        busca.addTextChangedListener(object : android.text.TextWatcher { override fun afterTextChanged(e: android.text.Editable?) = pinta(e.toString()); override fun beforeTextChanged(a: CharSequence?, b: Int, c: Int, e: Int) = Unit; override fun onTextChanged(a: CharSequence?, b: Int, c: Int, e: Int) = Unit })
        pinta("")
    }
    fun solto(id: Long) {
        val velho = d.relato(id); var tipo = velho?.optString("tipo") ?: Diario.TIPOS[0]
        nova(); titulo(if (velho == null) "Novo relato" else d.data(id))
        escolha("Tipo", Diario.TIPOS, Diario.TIPOS.indexOf(tipo).coerceAtLeast(0)) { tipo = Diario.TIPOS[it] }
        gravavel(d.audioRelato(id)); if (d.audioRelato(id).exists()) botao("Ouvir", false) { ouvir(d.audioRelato(id)) }
        val t = campo(velho?.optString("texto").orEmpty(), "O que você viu, ouviu e sentiu?")
        val certo = deuCerto(velho?.optInt("certo", -1) ?: -1)
        botao("Guardar") { pararAudio(); if (t.text.isBlank() && !d.audioRelato(id).exists()) avisa("Escreva ou grave algo antes de guardar.") else { d.gravarRelato(id, JSONObject().put("tipo", tipo).put("certo", certo()).put("texto", t.text.toString().trim())); abrir(2) } }
        if (velho != null) botao("Apagar", false) { caixa().setTitle("Apagar este relato?").setMessage("O texto e o áudio serão apagados deste celular.").setPositiveButton("Apagar") { _, _ -> d.apagarRelato(id); abrir(2) }.setNegativeButton("Cancelar", null).show() }
    }

    // ---- aba Ajustes ----
    private fun ajustes() {
        titulo("Ajustes")
        botao("Personalizar som, voz, frases e detector") { fino() }
        secao("Sinais"); escolha("Começar após", HORAS.map { "$it horas" }, HORAS.indexOf(d.inicioH).coerceAtLeast(0)) { d.inicioH = HORAS[it] }
        escolha("Quando tocar", Rigor.entries.map { it.nome }, d.rigor.ordinal) { d.rigor = Rigor.entries[it] }
        volumes(); chave("Vibrar o relógio junto com o som", d.vibrar) { d.vibrar = it }
        secao("Máscara de luz"); nota(if (d.mascara.isEmpty()) "Opcional. Uma luz vermelha lenta acompanha o som." else "Sinal: ${d.canal.nome.lowercase()}."); botao("Máscara de luz", false, 8) { mascara() }
        secao("Madrugada")
        escolha("Treino acordado", Roteiro.VIGILIAS.map { "$it minutos" }, Roteiro.VIGILIAS.indexOf(d.vigilia).coerceAtLeast(0)) { d.vigilia = Roteiro.VIGILIAS[it] }
        escolha("Acordar entre", JANELAS.map { janela(it) }, JANELAS.indexOf(d.janelaH).coerceAtLeast(0)) { d.janelaH = JANELAS[it] }
        escolha("Vibração do aviso", listOf("Leve", "Média", "Forte"), d.aviso - 1) { d.aviso = it + 1 }
        secao("Ajuste automático"); chave("Ajustar pelo que eu conto no diário", d.refinar) { d.refinar = it }
        nota("Muda no máximo um ajuste por vez, além do volume, e mostra o motivo. Quando dá certo, não mexe em nada.")
        d.mudancas.take(8).let { m -> if (m.isEmpty()) nota("Nenhuma mudança ainda.") else m.forEach { (id, s) -> texto("${d.data(id)}: $s", 15f, CLARO, 8) } }
        secao("Treino"); escolha("Duração", listOf("Automática", "Completo", "Curto"), d.treino) { d.treino = it }
        chave("Voz quando eu acordar de um sonho", d.vozAoAcordar) { d.vozAoAcordar = it }
        nota("Uma frase baixa ajuda a ficar parado e voltar ao sonho, ou a tentar sair do corpo. No máximo 3 por noite. É experimental.")
        secao("Fone")
        chave("Sopro de fundo no treino", d.fundo) { d.fundo = it }
        chave("Batida binaural no treino", d.binaural) { d.binaural = it }
        nota("Efeito incerto. Pode relaxar, mas não há prova de que cause sonho lúcido ou projeção.")
        chave("Usar os toques do fone", d.toquesNoFone) { d.toquesNoFone = it }
        nota("1 toque: acordei. 2 toques: tive lucidez. 3 toques: gravar nota de voz.")
        nota("Desligue o cancelamento de ruído. Se o travesseiro apertar o fone, bloqueie os toques no Galaxy Wearable.")
        if (Saude.existe) { secao("Samsung Health"); nota("No Samsung Health, ligue a sincronização do sono com o Conexão Saúde."); botao(if (Saude.liberado(this)) "Leitura do sono permitida" else "Permitir leitura do sono", false, 8) { if (!Saude.liberado(this)) requestPermissions(arrayOf(Saude.PERMISSAO), 3) } }
        secao("Cópia na nuvem"); nota(if (Nuvem(this).ligada) "Ligada." else "Desligada. Se perder o celular, você perde as noites e o diário."); botao("Cópia na nuvem", false, 8) { nuvem() }
        secao("Melhorar o detector"); nota(if (d.doando) "Enviando suas noites sem identificação." else "Desligado. Nada é enviado."); botao("Ajudar com as minhas noites", false, 8) { doacao() }
        secao("Ajuda"); botao("Como funciona", false, 8) { como() }
        secao("Cuidado"); botao("Rever os avisos", false, 8) { caixa().setTitle("Avisos").setMessage("Sons durante o sono podem deixá-lo mais agitado.\n\nNão use sem orientação profissional se tem epilepsia, psicose, mania ou dissociação.\n\nNão dirija logo após uma sessão ou uma noite ruim.\n\nNunca faça algo perigoso para testar se é um sonho.").setPositiveButton("Fechar", null).show() }
    }

    /** Ligar, regular e desligar a máscara de luz. */
    fun mascara() {
        nova(); titulo("Máscara de luz")
        if (d.mascara.isEmpty()) {
            texto("Dois LEDs vermelhos fracos acendem e apagam devagar sobre os olhos fechados, junto com o som. No sonho, a luz pode aparecer como um farol, um pôr do sol ou o ambiente mudando de cor.")
            secao("O que se sabe"); texto("Num teste com 14 pessoas, houve 22 sonhos lúcidos nas noites com luz e 10 nas noites sem luz. É animador, mas foi um estudo pequeno.")
            secao("Do que precisa"); texto("Da máscara montada com a placa ESP32. O passo a passo acompanha o app.")
            secao("Não use se"); texto("Você ou alguém da sua família próxima já teve epilepsia ou convulsão, ou se luzes causam enxaqueca, tontura ou mal-estar em você.")
            botao("Procurar a máscara", true, 24) {
                caixa().setTitle("Antes de usar luz").setMessage("Confirme que ninguém da sua família próxima, nem você, teve epilepsia ou convulsão, e que luzes não lhe fazem mal.\n\nPare se sentir qualquer desconforto.").setPositiveButton("Confirmo") { _, _ -> procurar() }.setNegativeButton("Cancelar", null).show()
            }
            botao("Voltar", false) { abrir(3) }; return
        }
        escolha("Sinal", Canal.entries.map { it.nome }, d.canal.ordinal) { d.canal = Canal.entries[it] }
        nota("No treino, som e luz aparecem juntos, para você ligar os dois à ideia de estar sonhando. Se a máscara desconectar, o som continua.")
        brilho(); nota("Comece baixo, no escuro e de olhos fechados. Deve ser só perceptível. Se a luz acordar você, o app baixa o brilho.")
        botao("Testar a luz", true, 20) { pedir(); ligar(Noite.TESTE) }
        nota("O botão da caixa apaga a luz por 8 horas. Outro toque libera.")
        botao("Esquecer esta máscara", false, 24) { if (d.pergunta == Pergunta.LUZ) avisa("Encerre antes o teste da luz.") else { d.mascara = ""; mascara() } }
        botao("Voltar", false) { abrir(3) }
    }
    private fun brilho() {
        texto("Brilho", topo = 18)
        põe(SeekBar(this).apply {
            max = 97; progress = (d.brilho * 100).toInt() - 3; contentDescription = "Brilho da máscara"; minimumHeight = px(48)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(b: SeekBar?, p: Int, u: Boolean) { if (u) d.brilho = (p + 3) / 100.0 }
                override fun onStartTrackingTouch(b: SeekBar?) = Unit
                override fun onStopTrackingTouch(b: SeekBar?) = Unit
            })
        }, 2)
    }
    private fun procurar() {
        if (!Mascara.liberada(this)) { requestPermissions(Mascara.permissoes, 5); avisa("Permita o Bluetooth e toque de novo em Procurar."); return }
        if (!Mascara.radioLigado(this)) { avisa("Ligue o Bluetooth do celular."); return }
        avisa("Procurando. Deixe a caixa ligada e perto.")
        Mascara.procura(applicationContext) { e -> if (isDestroyed) return@procura; if (e == null) avisa("Não encontrei. Confira se a caixa está na tomada e perto do celular.") else { d.mascara = e; avisa("Máscara encontrada."); mascara() } }
    }

    /** Cópia de segurança: ligar, recuperar, ver o código e apagar. */
    fun nuvem(n: Nuvem = Nuvem(applicationContext)) {
        nova(); titulo("Cópia na nuvem"); val livre = Noite.fase == Noite.Momento.NADA
        var ocupado = false
        fun roda(f: () -> Unit, ok: String?) { if (ocupado) return; if (!livre) { avisa("Espere a noite terminar."); return }; ocupado = true; avisa("Um momento..."); Nuvem.fazer(f) { e -> if (isDestroyed) return@fazer; (e ?: ok)?.let(::avisa); nuvem(n) } }
        if (!n.ligada) {
            texto("Guarda noites, diário e ajustes para você recuperar em outro celular. Não precisa de conta nem de e-mail.")
            secao("Como protege"); texto("Tudo é cifrado neste celular antes de sair. Nem quem administra a nuvem consegue ler seus sonhos.")
            texto("A nuvem vê só o tamanho dos dados, quando mudaram e o endereço de internet do celular.")
            texto("Os áudios não vão. Eles ficam só neste celular.")
            secao("O seu código"); texto("Você recebe um código. Sem ele, ninguém recupera a cópia, nem você. Guarde fora do celular.")
            botao("Ligar a cópia") { roda({ n.criar() }, null) }
            secao("Já tenho um código"); val c = linha("", "Digite ou cole o código"); nota("Traz os seus dados e os ajustes da nuvem. As noites deste celular continuam aqui.")
            botao("Recuperar meus dados", false) { roda({ n.entrar(c.text.toString()) }, "Seus dados voltaram.") }
        } else {
            texto(if (n.ultima == 0L) "Ligada. Ainda não terminou a primeira cópia." else "Ligada. Última cópia: ${d.data(n.ultima)}, ${d.hora(n.ultima)}."); n.erro?.let { texto(Nuvem.texto(it), 16f, OURO) }
            secao("Seu código de recuperação"); texto(n.codigo!!, 17f).setTextIsSelectable(true); nota("Guarde fora deste celular, num papel ou gerenciador de senhas. Quem tiver o código lê tudo. Se você o perder junto com o celular, não há como recuperar.")
            botao("Copiar o código", false) { getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Código do Limiar", n.codigo).apply { description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) } }); avisa("Código copiado.") }
            botao("Copiar para a nuvem agora", false) { roda(n::sincronizar, "Cópia em dia.") }
            nota("O app também copia sozinho ao abrir e ao sair.")
            secao("Parar"); botao("Desligar neste celular", false, 8) { caixa().setTitle("Desligar a cópia?").setMessage("O que já está na nuvem continua lá. Para usar de novo, você precisa do código. Já guardou?").setPositiveButton("Desligar") { _, _ -> roda(n::desligar, "Cópia desligada.") }.setNegativeButton("Cancelar", null).show() }
            botao("Apagar tudo da nuvem", false) { caixa().setTitle("Apagar a cópia da nuvem?").setMessage("A cópia some de vez e o código deixa de funcionar. Os dados deste celular continuam.").setPositiveButton("Apagar") { _, _ -> roda(n::apagarTudo, "Cópia apagada da nuvem.") }.setNegativeButton("Cancelar", null).show() }
        }
        botao("Voltar", true, 24) { abrir(3) }
    }

    /** Envio de noites sem identificação, com autorização própria. */
    fun doacao(n: Nuvem = Nuvem(applicationContext)) {
        nova(); titulo("Melhorar o detector"); var ocupado = false
        fun roda(f: () -> Unit, ok: String) { if (ocupado) return; if (Noite.fase != Noite.Momento.NADA) { avisa("Espere a noite terminar."); return }; ocupado = true; avisa("Um momento..."); Nuvem.fazer(f) { e -> if (isDestroyed) return@fazer; avisa(e ?: ok); doacao(n) } }
        texto("O detector aprendeu com 31 pessoas usando outro relógio. Noites reais podem ensiná-lo a acertar mais.")
        secao("O que é enviado"); texto("Movimento, batimento, chance de REM e fases do Samsung Health, em minutos desde o começo da noite. Só noites que têm essas fases.")
        secao("O que nunca é enviado"); texto("Textos, áudios, respostas do diário, data, nome, e-mail e o código da cópia.")
        texto("Quem administra o app consegue ver esses números, mas sem saber de quem são. O provedor vê o endereço de internet do celular no momento do envio.")
        val f = n.doadas(); val p = n.paraDoar().size; secao("Agora"); par("Noites enviadas", "$f"); par("Prontas para enviar", "$p")
        if (d.doando) { texto("Ligado. O app envia as noites novas ao abrir e ao sair."); botao("Parar de enviar", false) { d.doando = false; doacao(n) } }
        else { nota("Só para maiores de 18 anos. É opcional, e o app funciona igual sem isso. Você pode parar e apagar quando quiser."); botao("Autorizo o envio") { roda(n::autorizar, "Obrigado. Envio ligado.") } }
        if (d.doador.isNotEmpty()) botao("Parar e apagar o que enviei", false) { caixa().setTitle("Apagar o que você enviou?").setMessage("As noites enviadas somem do servidor. As deste celular continuam. Um detector que já aprendeu com elas não muda.").setPositiveButton("Apagar") { _, _ -> roda(n::desfazer, "Tudo apagado do servidor.") }.setNegativeButton("Cancelar", null).show() }
        botao("Voltar", true, 24) { abrir(3) }
    }

    // ---- áudio e permissões ----
    private fun gravar(f: File): Boolean {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) { requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 2); return false }
        @Suppress("DEPRECATION") val g = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else MediaRecorder()
        return runCatching {
            g.setAudioSource(MediaRecorder.AudioSource.MIC); g.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4); g.setAudioEncoder(MediaRecorder.AudioEncoder.AAC); g.setAudioEncodingBitRate(64000); g.setAudioSamplingRate(44100)
            g.setOutputFile(f); g.prepare(); g.start(); gravador = g
        }.onFailure { g.release(); avisa("Não consegui usar o microfone.") }.isSuccess
    }
    private fun ouvir(f: File) { pararAudio(); tocador = runCatching { MediaPlayer().apply { setDataSource(f.path); prepare(); start() } }.getOrNull(); if (tocador == null) avisa("Não consegui tocar este áudio.") }
    private fun pararAudio() { gravador?.let { runCatching { it.stop() }; it.release() }; gravador = null; tocador?.release(); tocador = null }
    private fun pedir() {
        val q = mutableListOf(Manifest.permission.RECORD_AUDIO); if (Build.VERSION.SDK_INT >= 33) q += Manifest.permission.POST_NOTIFICATIONS
        q.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }.takeIf { it.isNotEmpty() }?.let { requestPermissions(it.toTypedArray(), 1) }
    }
    companion object {
        /** Abre o Limiar no relógio, já começando. Trocável nos testes. */
        internal var abreRelogio: (Context) -> Unit = { c -> runCatching { androidx.wear.remote.interactions.RemoteActivityHelper(c).startRemoteActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Recado.COMECAR)).addCategory(Intent.CATEGORY_BROWSABLE)) } }
        val OURO = Color.rgb(224, 160, 80); val CLARO = Color.rgb(242, 226, 205); val FRACO = Color.rgb(168, 145, 120); val ABAS = listOf(0 to "Noite", 1 to "Noites", 4 to "Teste", 2 to "Diário", 3 to "Ajustes"); val HORAS = listOf(3, 4, 5, 6); val JANELAS = listOf(5.0, 5.5, 6.0)
        private fun h(x: Double) = "${x.toInt()} h" + ((x * 60).toInt() % 60).let { if (it > 0) " $it" else "" }
        fun janela(x: Double) = "${h(x)} e ${h(x + 1.25)} de sono" }
}

/** Linha do tempo da noite: fases, sinais e marcas, com a hora do relógio embaixo. */
class Grafico(c: Context, private val v: NoiteVista, private val hora: (Long) -> String) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val u = resources.displayMetrics.density
    init { contentDescription = "Linha do tempo da noite, com fases do sono, sinais tocados e marcas" }
    override fun onDraw(k: Canvas) {
        val esq = 66 * u; val dir = width - 8 * u; val n = maxOf(v.epocas, 60).toFloat(); fun x(e: Float) = esq + (dir - esq) * (e / n).coerceIn(0f, 1f)
        fun rotulo(s: String, y: Float) { p.style = Paint.Style.FILL; p.color = Tela.FRACO; p.textSize = 12 * u; p.textAlign = Paint.Align.LEFT; k.drawText(s, 0f, y + 4 * u, p) }
        val alt = 30 * u; var y0 = 8 * u
        fun faixas(t: List<Triple<Float, Float, Fase>>, h: Float) {
            for ((i, f) in ORDEM.withIndex()) { val y = y0 + i * h + h / 2; p.color = Color.rgb(34, 26, 20); p.strokeWidth = u; k.drawLine(esq, y, dir, y, p) }
            for ((a, b, f) in t) { val y = y0 + ORDEM.indexOf(f) * h; p.style = Paint.Style.FILL; p.color = COR.getValue(f); k.drawRoundRect(x(a), y + h * .16f, maxOf(x(b), x(a) + 1.5f * u), y + h * .84f, 2 * u, 2 * u, p) }
        }
        ORDEM.forEachIndexed { i, f -> rotulo(f.nome, y0 + i * alt + alt / 2) }
        faixas(v.trechos.orEmpty().map { Triple(it.ini.toFloat(), it.fim.toFloat(), it.fase) }, alt); y0 += 4 * alt + 12 * u
        rotulo("Sinais", y0); p.color = Color.rgb(242, 226, 205); for (s in v.sinais) k.drawCircle(x(s + .5f), y0, 2.2f * u, p); y0 += 24 * u
        rotulo("Marcas", y0); for (m in v.marcas) { p.color = if (m.tipo == "lucido") Tela.OURO else if (m.tipo == "acordei" || m.tipo == "nota") Color.rgb(242, 226, 205) else Color.rgb(110, 90, 72); val q = x((m.t - v.zero) / 30000f); k.drawRect(q - u, y0 - 7 * u, q + u, y0 + 7 * u, p) }; y0 += 18 * u
        if (v.samsung.isNotEmpty()) { rotulo("Samsung", y0 + 22 * u); faixas(v.samsung.filter { it.second > v.zero && it.first < v.quando(v.epocas) }.map { Triple((it.first - v.zero) / 30000f, (it.second - v.zero) / 30000f, it.third) }, 11 * u); y0 += 52 * u }
        p.color = Tela.FRACO; p.textSize = 12 * u; p.textAlign = Paint.Align.CENTER; val passo = if (n > 480) 240 else 120
        var t = passo; while (t < n - 30) { k.drawText(hora(v.quando(t)), x(t.toFloat()), y0 + 14 * u, p); t += passo }
    }
    companion object { val ORDEM = listOf(Fase.ACORDADO, Fase.REM, Fase.LEVE, Fase.PROFUNDO); val COR = mapOf(Fase.ACORDADO to Color.rgb(222, 212, 198), Fase.REM to Tela.OURO, Fase.LEVE to Color.rgb(134, 98, 128), Fase.PROFUNDO to Color.rgb(92, 84, 160)) }
}

/** Desenho de uma noite típica: a linha desce no sono profundo e sobe no REM. As partes douradas são onde o som toca. */
class Ciclos(c: android.content.Context) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val u = resources.displayMetrics.density
    init { contentDescription = "Desenho de uma noite com cinco ciclos. O som toca nos trechos de sonho do fim da noite." }
    override fun onDraw(k: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); val alto = maxOf(h * .30f, 38 * u); val baixo = h - 5 * u
        // Lua minguante, no canto.
        val r = 13 * u; val lx = w - r - 4 * u; val ly = r + 2 * u; p.style = Paint.Style.FILL; p.color = Tela.OURO; val lua = Path().apply { addCircle(lx, ly, r, Path.Direction.CW) }; lua.op(Path().apply { addCircle(lx - r * .55f, ly - r * .2f, r * .9f, Path.Direction.CW) }, Path.Op.DIFFERENCE); k.drawPath(lua, p)
        p.color = Color.rgb(120, 95, 70); listOf(.12f to .10f, .34f to .04f, .55f to .13f, .74f to .05f).forEach { (x, y) -> k.drawCircle(x * w, y * h + 2 * u, 1.3f * u, p) }
        val n = 240; fun y(t: Float): Float { val f = t * 5; val ciclo = f.toInt().coerceAtMost(4); val fundo = floatArrayOf(1f, .85f, .55f, .4f, .35f)[ciclo]; return alto + (baixo - alto) * fundo * kotlin.math.sin((f - ciclo) * Math.PI).toFloat().let { it * it } }
        p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
        fun trecho(a: Float, b: Float, cor: Int, g: Float) { p.color = cor; p.strokeWidth = g * u; val c = Path(); for (i in 0..n) { val t = a + (b - a) * i / n; val x = 4 * u + (w - 8 * u) * t; if (i == 0) c.moveTo(x, y(t)) else c.lineTo(x, y(t)) }; k.drawPath(c, p) }
        trecho(0f, 1f, Color.rgb(110, 80, 120), 2.5f); listOf(.565f to .63f, .755f to .84f, .93f to 1f).forEach { (a, b) -> trecho(a, b, Tela.OURO, 5f) }
    }
}
