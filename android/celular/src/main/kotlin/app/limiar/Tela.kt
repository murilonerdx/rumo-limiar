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

    override fun onCreate(s: Bundle?) { super.onCreate(s); Idioma.escolha = d.idioma; aba = s?.getInt("aba") ?: 0; inicio() }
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
                ABAS.forEach { (i, n) -> addView(Button(context).apply { text = n; isAllCaps = false; maxLines = 1; setAutoSizeTextTypeUniformWithConfiguration(10, (14 * resources.configuration.fontScale).toInt().coerceIn(14, 20), 1, android.util.TypedValue.COMPLEX_UNIT_DIP); stateListAnimator = null; background = null; isSelected = i == aba; setTextColor(if (i == aba) OURO else FRACO); setPadding(px(4), 0, px(4), 0); setOnClickListener { aba = i; inicio() } }, LinearLayout.LayoutParams(0, px(56), 1f)) }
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
        nova(); titulo(tr("Antes de usar", "Before you start"))
        texto(tr("Este app toca sons enquanto você dorme. Isso pode deixar o sono mais agitado.", "This app plays sounds while you sleep. That can make your sleep more restless."))
        texto(tr("Não use sem orientação profissional se você tem epilepsia, psicose, mania ou dissociação.", "Do not use it without professional advice if you have epilepsy, psychosis, mania or dissociation."))
        texto(tr("Não dirija logo após uma sessão ou uma noite ruim.", "Do not drive right after a session or a bad night."))
        texto(tr("Nunca faça algo perigoso para testar se é um sonho.", "Never do anything dangerous to test whether you are dreaming."))
        texto(tr("Se houver sensação de irrealidade, medo frequente ou noites ruins seguidas, o app faz uma pausa de 14 dias.", "If things feel unreal, or if fear or bad nights keep coming back, the app pauses for 14 days."))
        texto(tr("Sono, voz e relatos ficam só neste celular. O app só usa a internet se você ligar a cópia na nuvem ou o envio de noites.", "Sleep data, voice and reports stay on this phone. The app only uses the internet if you turn on the cloud backup or night sharing."))
        botao(tr("Entendi e posso usar", "I understand and can use it")) { d.aceito = true; pedir(); inicio() }
    }

    // ---- aba Noite ----
    private fun casa() {
        titulo("Limiar")
        val ultima = d.noites().firstOrNull()?.takeIf { System.currentTimeMillis() - it < 36 * 3600_000L }; val j = ultima?.let { d.ler(it) }
        if (ultima != null && j != null && !j.has("relato")) botao(tr("Contar como foi a noite", "Report how the night went")) { relato(ultima) }
        if (d.pausaAte > System.currentTimeMillis()) { texto(tr("Pausa até ${d.data(d.pausaAte)}", "Paused until ${d.data(d.pausaAte)}"), 21f); texto(tr("Pelo que você contou, é melhor descansar. Se o mal-estar continuar, procure um profissional de saúde.", "From what you reported, it is better to rest. If you keep feeling unwell, talk to a health professional.")); return }
        val s = Saida.atual(this)
        põe(Ciclos(this), 6, px(if (d.noites().isEmpty()) 118 else 84)); if (d.noites().isEmpty()) nota(tr("Uma noite: o som toca baixo nos trechos dourados, quando os sonhos são mais longos.", "One night: the sound plays softly in the golden parts, when dreams are longest."))
        texto(tr("Deite, toque em começar e feche os olhos. O resto é por voz e som.", "Lie down, tap start and close your eyes. The rest is voice and sound.")); if (d.noites().isEmpty()) botao(tr("Como funciona", "How it works"), false) { como() }
        val teste = d.pergunta; val sorteada = teste != null && d.noiteDeTeste
        if (teste != null) chave(tr("Noite do teste: ${teste.nome}", "Test night: ${teste.nome}"), d.noiteDeTeste) { d.noiteDeTeste = it; inicio() }
        val modo = if (sorteada) d.config(true).modo else d.modo
        val g = d.sugestao(); val livre = d.recentes(Modo.MADRUGADA) < Refino.MADRUGADAS_SEMANA
        if (sorteada) texto(if (teste!!.cego) tr("O app já sorteou como será esta noite. Você só descobre no fim do teste.", "The app has already drawn how tonight will be. You will only find out when the test ends.") else tr("Sorteado para hoje: ${if (d.ladoDeHoje() == 0) teste.a else teste.b}.", "Drawn for tonight: ${if (d.ladoDeHoje() == 0) teste.a else teste.b}."), 16f, OURO, 14)
        else {
            texto((g.modo?.let { tr("Para hoje: ${it.nome}. ", "For tonight: ${it.nome}. ") } ?: "") + g.motivo, 16f, OURO, 14)
            escolha(tr("Jeito", "Mode"), Modo.entries.map { it.nome }, d.modo.ordinal) { d.modo = Modo.entries[it]; inicio() }
            nota(d.modo.explica)
        }
        escolha(tr("Treino", "Training"), Foco.entries.map { it.nome }, d.foco.ordinal) { d.foco = Foco.entries[it] }
        val l = listOf(tr("Um por noite", "One per night"), tr("Nenhum", "None")) + Lugar.todos.map { it.nome }
        escolha(tr("Lugar", "Place"), l, when (d.lugar) { -1 -> 0; -2 -> 1; else -> d.lugar + 2 }) { d.lugar = when (it) { 0 -> -1; 1 -> -2; else -> it - 2 } }
        if (modo == Modo.MADRUGADA && !livre) nota(if (sorteada) tr("Você já fez 2 madrugadas nesta semana. Descanse hoje, ou desligue \"Noite do teste\".", "You have already done 2 wake-back-to-bed nights this week. Rest tonight, or turn off \"Test night\".") else tr("Você já fez 2 madrugadas nesta semana. Escolha outro jeito para proteger o seu sono.", "You have already done 2 wake-back-to-bed nights this week. Choose another mode to protect your sleep."))
        else botao(if (modo == Modo.COCHILO) tr("Começar o cochilo", "Start the nap") else tr("Começar a noite", "Start the night"), j == null || j.has("relato")) { comecar() }
        if (modo == Modo.COCHILO) nota(tr("Não use o cochilo como despertador: o aviso do fim é baixo.", "Do not use the nap as an alarm clock: the final alert is quiet."))
        nota(if (s.fone) tr("O som sai por: ${s.nome}.", "Sound plays through: ${mostra(s.nome)}.") else tr("O som sai pelo celular. Conecte o fone antes, se quiser usá-lo.", "Sound plays through the phone. Connect your earbuds first if you want to use them."))
        botao(tr("Conferir tudo antes de dormir", "Check everything before bed"), false, 18) { pedir(); ligar(Noite.TESTE) }
        if (!getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)) {
            texto(tr("O Android pode fechar o app durante a noite.", "Android may close the app during the night."), 14f, FRACO, 18)
            botao(tr("Permitir que rode a noite toda", "Allow it to run all night"), false, 6) { runCatching { startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))) } }
        }
        if (ultima != null && j != null && j.has("relato")) { secao(tr("Última noite", "Last night")); resumoCurto(j, NoiteVista(j, ultima)); botao(tr("Ver a noite", "View the night"), false) { detalhe(ultima) } }
    }
    /** O caminho de uma noite, em cinco passos. */
    fun como() {
        nova(); titulo(tr("Como funciona", "How it works")); põe(Ciclos(this), 10, px(118))
        listOf(tr("Antes de dormir", "Before sleep") to tr("Uma voz calma ensina o sinal. Você aprende que ouvir esse som quer dizer: isto pode ser um sonho.", "A calm voice teaches you the cue. You learn that hearing this sound means: this may be a dream."),
            tr("Você dorme", "You fall asleep") to tr("O relógio mede movimento e batimento e calcula a chance de você estar sonhando. Isso é o sono REM.", "The watch reads movement and heart rate and estimates how likely it is that you are dreaming. That is REM sleep."),
            tr("O sinal toca", "The cue plays") to tr("Quando o REM é provável, o celular ou o fone toca o som bem baixo. A ideia é entrar no sonho, não acordar você.", "When REM is likely, the phone or earbuds play the sound very softly. The idea is to enter the dream, not to wake you."),
            tr("Você percebe", "You notice") to tr("Se notar o som no sonho, lembre: estou sonhando. Fique calmo e olhe em volta. Nem sempre acontece.", "If you notice the sound in a dream, remember: I am dreaming. Stay calm and look around. It does not always happen."),
            tr("De manhã", "In the morning") to tr("Conte como foi. O app muda no máximo um ajuste por vez, com base no que funcionou para você.", "Report how it went. The app changes at most one setting at a time, based on what worked for you.")).forEachIndexed { i, (a, b) -> secao("${i + 1}. $a"); texto(b) }
        nota(tr("Se o som acordar você, baixe o volume em Ajustes. Não há garantia de sonho lúcido.", "If the sound wakes you, lower the volume in Settings. A lucid dream is not guaranteed.")); botao(tr("Voltar", "Back"), true, 24) { abrir(0) }
    }
    private fun resumoCurto(j: JSONObject, v: NoiteVista) {
        v.resumo?.let { r -> par(tr("Dormindo", "Asleep"), Diario.tempo(r.dormindo)); par("REM", Diario.tempo(r.minutos(Fase.REM))); par(tr("Despertares", "Awakenings"), r.despertares.size.toString()) }
        if (!d.escondida(j)) par(tr("Sinais", "Cues"), v.sinais.size.toString())
    }
    private fun comecar() {
        if ((d.modo != Modo.COCHILO || d.pergunta != null && d.noiteDeTeste) && d.recentes() >= 4) caixa().setTitle(tr("Descanse hoje?", "Rest tonight?")).setMessage(tr("Você já fez ${d.recentes()} noites em 7 dias. Noites sem sinal protegem o seu sono.", "You have already done ${d.recentes()} nights in 7 days. Nights without cues protect your sleep.")).setPositiveButton(tr("Descansar", "Rest"), null).setNegativeButton(tr("Começar mesmo assim", "Start anyway")) { _, _ -> ligar(null) }.show()
        else ligar(null)
    }
    private fun ligar(acao: String?) { abreRelogio(applicationContext); startForegroundService(Intent(this, Noite::class.java).setAction(acao ?: "noite")); mao.postDelayed(::inicio, 400) }
    private fun parar(depois: () -> Unit) { stopService(Intent(this, Noite::class.java)); mao.postDelayed(depois, 900) }

    private fun volumes() {
        for (f in listOf(true, false)) {
            texto(if (f) tr("Volume no fone", "Earbud volume") else tr("Volume no alto-falante", "Speaker volume"), topo = 18)
            põe(SeekBar(this).apply {
                max = 100; progress = (ln(d.volume(f) / .002) / ln(250.0) * 100).toInt().coerceIn(0, 100); contentDescription = if (f) tr("Volume do sinal no fone", "Cue volume in the earbuds") else tr("Volume do sinal no alto-falante", "Cue volume on the speaker"); minimumHeight = px(48)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(b: SeekBar?, p: Int, u: Boolean) { if (u) d.volume(f, .002 * 250.0.pow(p / 100.0)) }
                    override fun onStartTrackingTouch(b: SeekBar?) = Unit
                    override fun onStopTrackingTouch(b: SeekBar?) = Unit
                })
            }, 2)
        }
        nota(tr("Deixe tão baixo que você quase não ouça com a cabeça no travesseiro.", "Set it so low that you can barely hear it with your head on the pillow."))
    }
    private fun teste() {
        nova(); titulo(tr("Teste", "Test"))
        texto(tr("O sinal toca a cada 9 segundos.", "The cue plays every 9 seconds.")); volumes(); if (d.mascara.isNotEmpty()) brilho()
        secao(tr("Conferir tudo", "Check everything")); estado = texto(conferir().first, 17f, CLARO, 8)
        nota(tr("O relógio abre sozinho. Na primeira vez, permita os sensores nele. O batimento chega em até um minuto.", "The watch app opens by itself. The first time, allow the sensors on the watch. Your heart rate arrives within a minute."))
        botao(tr("Abrir de novo no relógio", "Open on the watch again"), false) { abreRelogio(applicationContext); avisa(tr("Olhe o relógio.", "Look at your watch.")) }
        botao(tr("Terminar", "Finish")) { parar(::inicio) }
    }
    private fun andamento() {
        nova(); col.gravity = Gravity.CENTER_VERTICAL
        val treino = Noite.fase == Noite.Momento.TREINO
        if (treino) texto(tr("Feche os olhos.\nA tela pode apagar.", "Close your eyes.\nThe screen can turn off."), 26f, Color.rgb(150, 105, 55))
        estado = texto(situacao(), 16f, Color.rgb(130, 105, 80), 18)
        if (!treino) botao(when (etapa) { Noite.Etapa.CHAMANDO -> tr("Estou acordado", "I am awake"); Noite.Etapa.DESPERTO -> tr("Quero dormir agora", "I want to sleep now"); else -> tr("Acordei, vou voltar a dormir", "I woke up, going back to sleep") }, false, 40) { startService(Intent(this, Noite::class.java).setAction(Noite.ACORDEI)); if (etapa == Noite.Etapa.DORMINDO) avisa(tr("Marcado.", "Marked.")) }
        botao(if (treino) tr("Parar", "Stop") else tr("Levantei. Quero contar", "I am up. Report the night"), false, if (treino) 40 else 14) { parar { val u = d.noites().firstOrNull(); if (!treino && u != null) relato(u) else inicio() } }
    }
    /** Lista do que está pronto (✓) e do que falta (○), e se está tudo certo. */
    internal fun conferir(): Pair<String, Boolean> {
        val e = Noite.ultima; val s = Saida.atual(this); val b = getSystemService(BatteryManager::class.java); val l = ArrayList<Pair<Boolean, String>>()
        l += if (!Noite.relogioOk() || e == null) false to tr("Relógio: esperando", "Watch: waiting") else if (e.batimento == null) false to tr("Relógio: aperte um pouco a pulseira", "Watch: tighten the strap a little") else if (e.bateria in 0..59) false to tr("Relógio: ${e.batimento!!.toInt()} batimentos, mas carregue. Bateria ${e.bateria}%", "Watch: ${e.batimento!!.toInt()} bpm, but charge it. Battery ${e.bateria}%") else true to tr("Relógio: ${e.batimento!!.toInt()} batimentos, bateria ${e.bateria}%", "Watch: ${e.batimento!!.toInt()} bpm, battery ${e.bateria}%")
        l += true to if (s.fone) tr("Som: ${s.nome}", "Sound: ${mostra(s.nome)}") else tr("Som: alto-falante do celular", "Sound: phone speaker")
        if (s.fone && d.toquesNoFone) l += if (Noite.toqueFone.isEmpty()) false to tr("Toque no fone: dê 1, 2 e 3 toques", "Earbud taps: try 1, 2 and 3 taps") else true to tr("Toque no fone: ${Noite.toqueFone}", "Earbud taps: ${Noite.toqueFone}")
        if (d.mascara.isNotEmpty() && d.canal != Canal.SOM) l += when { !Mascara.liberada(this) -> false to tr("Máscara: permita o Bluetooth em Ajustes", "Mask: allow Bluetooth in Settings"); !Mascara.radioLigado(this) -> false to tr("Máscara: ligue o Bluetooth do celular", "Mask: turn on Bluetooth on the phone"); !Mascara.pronta -> false to tr("Máscara: procurando a caixinha", "Mask: searching for the box"); Mascara.bloqueada -> false to tr("Máscara: toque no botão da caixa para liberar", "Mask: press the box button to unlock"); else -> true to tr("Máscara: conectada", "Mask: connected") }
        l += if (b.isCharging) true to tr("Celular: na tomada", "Phone: charging") else false to tr("Celular: ponha na tomada para dormir", "Phone: plug it in before you sleep")
        l += if (getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)) true to tr("Celular: roda a noite toda", "Phone: can run all night") else false to tr("Celular: permita que rode a noite toda, na aba Noite", "Phone: allow it to run all night, in the Night tab")
        val falta = l.count { !it.first }
        return l.joinToString("\n") { (if (it.first) "✓ " else "○ ") + it.second } + "\n\n" + (if (falta == 0) tr("Tudo pronto para dormir.", "All set for the night.") else if (falta == 1) tr("Falta 1 item.", "1 item left.") else tr("Faltam $falta itens.", "$falta items left.")) to (falta == 0)
    }
    private fun situacao(): String {
        val e = Noite.ultima; val t = Noite.fase == Noite.Momento.TESTE; val s = Saida.atual(this)
        val r = when {
            Noite.relogioOk() && e != null -> tr("Relógio conectado. ", "Watch connected. ") + (e.batimento?.let { tr("${it.toInt()} batimentos por minuto. ", "${it.toInt()} beats per minute. ") } ?: tr("Sem batimento: ajuste a pulseira. ", "No heart rate: adjust the strap. ")) + tr("Bateria ${e.bateria}%.", "Battery ${e.bateria}%.")
            t -> tr("Relógio: esperando.", "Watch: waiting.")
            else -> tr("Relógio ainda não conectado. Se ele não abriu sozinho, abra o Limiar nele e toque em Começar. ", "Watch not connected yet. If it did not open by itself, open Limiar on it and tap Start. ") + when (Noite.modo) { Modo.SINAIS -> tr("Sem ele, os sinais tocam a partir de 6 horas.", "Without it, cues start after 6 hours."); Modo.MADRUGADA -> tr("Sem ele, uma voz baixa acorda você em hora fixa.", "Without it, a quiet voice wakes you at a fixed time."); Modo.COCHILO -> tr("Sem ele, os sinais tocam a partir de 40 minutos.", "Without it, cues start after 40 minutes.") }
        }
        return r + "\n" + (if (s.fone) tr("Som: ${s.nome}.", "Sound: ${mostra(s.nome)}.") else tr("Som: alto-falante do celular.", "Sound: phone speaker.")) + (if (d.mascara.isNotEmpty() && (t || Noite.canal != Canal.SOM)) "\n" + Mascara.situacao() else "") + if (t && s.fone) tr("\nToque no fone: ${Noite.toqueFone.ifEmpty { "nenhum ainda" }}.", "\nEarbud taps: ${Noite.toqueFone.ifEmpty { "none yet" }}.") else ""
    }

    // ---- aba Noites ----
    private fun noites() {
        titulo(tr("Suas noites", "Your nights")); val n = d.noites()
        if (n.isEmpty()) { texto(tr("Depois da primeira noite, aparecem aqui os horários, as fases do sono, os sinais e o que você viveu.", "After the first night, you will see times, sleep stages, cues and what you experienced here.")); return }
        botao(tr("Seu padrão de REM", "Your REM pattern"), false) { padrao() }
        val c = d.contadas()
        texto(tr("Percebeu que era sonho em ${c.count { it.lucido }} de ${c.size} noites contadas. Sentiu sair do corpo em ${c.count { it.saiu }}.", "You realized it was a dream in ${c.count { it.lucido }} of ${c.size} reported nights. You felt yourself leave your body in ${c.count { it.saiu }}."))
        val p = Padroes.comparar(c)
        if (p.isNotEmpty()) {
            secao(tr("O que funciona para você", "What works for you"))
            for ((g, l) in p) { texto(g, 16f, CLARO, 14); l.forEach { par(it.grupo, tr("lúcido ${it.lucido} de ${it.noites}, saída ${it.saiu} de ${it.noites}", "lucid ${it.lucido} of ${it.noites}, exit ${it.saiu} of ${it.noites}"), 2) } }
            nota(tr("Com poucas noites, diferenças podem ser só acaso.", "With few nights, differences may be pure chance."))
        } else nota(tr("Com 3 noites de cada tipo, o app compara o que funciona melhor para você.", "With 3 nights of each kind, the app compares what works best for you."))
        secao(tr("Noite a noite", "Night by night"))
        for (id in n.take(60)) { val j = d.ler(id) ?: continue; val m = j.optJSONObject("relato")?.optJSONArray("marcas").lista()
            botao(tr("${d.data(id)}, ${j.optString("foco").lowercase()}\n${if (d.escondida(j)) "Noite do teste" else "${j.optInt("toques")} sinais"}", "${d.data(id)}, ${mostra(j.optString("foco")).lowercase()}\n${if (d.escondida(j)) "Test night" else "${j.optInt("toques")} cues"}") + (if ("lucido" in m) tr(", lúcido", ", lucid") else "") + (if ("saida" in m) tr(", saída do corpo", ", left the body") else "") + (if (!j.has("relato")) tr(", falta contar", ", not reported yet") else ""), false, 8) { detalhe(id) } }
        botao(tr("Copiar tudo para conversar", "Copy everything to share in a chat"), false, 20) { getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Limiar", d.resumo())); avisa(tr("Copiado.", "Copied.")) }
    }
    /** O que o app aprendeu com esta pessoa e quanto isso melhora a previsão. */
    fun padrao() {
        nova(); titulo(tr("Seu padrão de REM", "Your REM pattern")); val l = d.remDasNoites(); val n = l.map { it.second }; val p = Perfil.padrao(n)
        texto(if (p.noites == 0) tr("Ainda sem noites com fases do sono. Abaixo está o padrão médio de outras pessoas. Ele muda a cada noite sua.", "No nights with sleep stages yet. Below is the average pattern of other people. It changes with each of your nights.") else tr("Aprendido com ${p.noites} ${if (p.noites == 1) "noite sua" else "noites suas"}. Cada nova noite corrige um pouco.", "Learned from ${p.noites} of your nights. Each new night refines it a little."))
        secao(tr("Quando seu REM começa", "When your REM starts")); par(tr("Primeiro REM", "First REM"), tr("${Diario.tempo(p.primeiro)} após dormir", "${Diario.tempo(p.primeiro)} after falling asleep")); par(tr("Um novo a cada", "A new one every"), Diario.tempo(p.ciclo))
        if (p.noites > 0) {
            // Mediana da hora de dormir, contada a partir do meio-dia para não quebrar à meia-noite.
            val h = l.take(14).map { (t, _) -> java.util.Calendar.getInstance().run { timeInMillis = t; (get(java.util.Calendar.HOUR_OF_DAY) * 60 + get(java.util.Calendar.MINUTE) + 720) % 1440 } }.sorted().let { it[it.size / 2] }
            fun hora(m: Double) = ((h + m).toInt() + 720).mod(1440).let { "%d:%02d".format(it / 60, it % 60) }
            secao(tr("Previsão para a próxima noite", "Forecast for the next night")); nota(tr("Se você dormir por volta das ${hora(0.0)}, como costuma:", "If you fall asleep around ${hora(0.0)}, as usual:")); p.previsao().forEachIndexed { i, m -> par(tr("${i + 1}º REM", "REM ${i + 1}"), tr("perto das ${hora(m)}", "around ${hora(m)}")) }
        }
        nota(tr("O horário varia de uma noite para outra, mesmo na mesma pessoa. Erros de 20 minutos ou mais são normais. Por isso o som segue o relógio, não esta previsão.", "Times vary from night to night, even in the same person. Errors of 20 minutes or more are normal. That is why the sound follows the watch, not this forecast."))
        Perfil.erro(n.reversed())?.let { (a, b) -> secao(tr("Está melhorando?", "Is it improving?")); par(tr("Erro com o padrão comum", "Error with the average pattern"), Diario.tempo(a)); par(tr("Erro com o seu padrão", "Error with your pattern"), Diario.tempo(b)); nota(if (b < a - 2) tr("O seu padrão já prevê melhor.", "Your pattern already predicts better.") else tr("Por enquanto, o seu padrão não prevê melhor que o comum.", "For now, your pattern does not predict better than the average one.")) }
        secao(tr("Detector ajustado a você", "Detector tuned to you")); val c = d.corte(); val k = d.chances().size
        texto(when { d.limiar > 0 -> tr("Calibrado com o Samsung Health.", "Calibrated with Samsung Health."); !d.aprender -> tr("O aprendizado está desligado.", "Learning is turned off."); c == null -> tr("Começa depois da primeira noite com relógio.", "Starts after the first night with the watch."); d.pergunta != null -> tr("Parado enquanto o teste acontece.", "Paused while the test is running."); k < 3 -> tr("Aprendendo: $k de 3 noites com relógio.", "Learning: $k of 3 nights with the watch."); else -> tr("Ajustado com as suas últimas $k noites com relógio.", "Tuned with your last $k nights with the watch.") })
        par(tr("Exigência comum", "Default threshold"), "${(d.rigor.cedo * 100).toInt()}%"); par(tr("Sua exigência", "Your threshold"), "${Math.round((c ?: d.rigor.cedo) * 100)}%")
        nota(tr("É a chance de REM que o relógio precisa apontar para o som tocar.", "It is the REM likelihood the watch must report for the sound to play.")); chave(tr("Aprender com as minhas noites", "Learn from my nights"), d.aprender) { d.aprender = it; padrao() }
        botao(tr("Voltar", "Back"), true, 24) { abrir(1) }
    }
    fun detalhe(id: Long) {
        nova(); val j = d.ler(id) ?: return inicio(); val cega = d.escondida(j); val v = NoiteVista(j, id).also { if (cega) it.sinais.clear() }; titulo(d.data(id)); val r = v.resumo
        val modo = Diario.modoDe(j)
        texto(tr("${modo.nome}. ${j.optString("foco")}. ${j.optString("lugar").ifEmpty { "Sem lugar" }}. Som por ${j.optString("saida").ifEmpty { "Celular" }}.", "${modo.nome}. ${mostra(j.optString("foco"))}. ${mostra(j.optString("lugar")).ifEmpty { "No place" }}. Sound from ${mostra(j.optString("saida").ifEmpty { "Celular" })}."), 16f, FRACO, 4)
        if (j.optInt("falhas") > 0) texto(tr("O áudio falhou ${j.optInt("falhas")} vezes. Faça o teste de som antes da próxima noite.", "Audio failed ${j.optInt("falhas")} times. Run the sound test before the next night."))
        j.optString("mudanca").takeIf { it.isNotEmpty() }?.let { secao(tr("Ajuste para a próxima", "Change for the next night")); texto(it) }
        if (v.epocas > 1 && modo != Modo.COCHILO) põe(Grafico(this, v, d::hora), 16, px(if (v.samsung.isEmpty()) 208 else 260))
        if (r != null) {
            nota(tr("Fases estimadas por movimento e batimento. Podem errar, principalmente entre leve e profundo.", "Stages estimated from movement and heart rate. They can be wrong, mostly between light and deep."))
            secao(tr("Horários", "Times"))
            par(tr("Treino começou", "Training started"), d.hora(id)); r.adormeceu?.let { par(tr("Dormiu por volta de", "Fell asleep around"), d.hora(v.quando(it))) }; r.ultimaDormindo?.let { par(tr("Acordou por volta de", "Woke up around"), d.hora(v.quando(it))) }
            par(tr("Tempo dormindo", "Time asleep"), Diario.tempo(r.dormindo)); Fase.entries.drop(1).forEach { par(it.nome, Diario.tempo(r.minutos(it))) }
            secao(tr("Quando acordou no meio", "When you woke up during the night")); if (r.despertares.isEmpty()) texto(tr("Nenhum despertar claro.", "No clear awakening.")); r.despertares.forEach { par(d.hora(v.quando(it.ini)), Diario.tempo(it.minutos)) }
            secao(tr("Períodos de REM", "REM periods")); if (r.periodosRem.isEmpty()) texto(tr("Nenhum período claro.", "No clear period.")); r.periodosRem.forEach { par(tr("${d.hora(v.quando(it.ini))} a ${d.hora(v.quando(it.fim))}", "${d.hora(v.quando(it.ini))} to ${d.hora(v.quando(it.fim))}"), Diario.tempo(it.minutos)) }
        } else if (modo == Modo.COCHILO) { secao(tr("Cochilo", "Nap")); par(tr("Começou", "Started"), d.hora(id)); par(tr("Duração, sem o treino", "Length, without training"), Diario.tempo(v.epocas / 2.0)); if (j.optInt("comRelogio") > 0) par(tr("REM provável", "Likely REM"), Diario.tempo(v.remProvavel)); nota(tr("O cochilo é curto demais para estimar as outras fases.", "A nap is too short to estimate the other stages.")) }
        else texto(if (j.optInt("comRelogio") > 0) tr("O batimento falhou em boa parte da noite. Sem ele, não dá para estimar as fases.", "The heart rate was missing for much of the night. Without it, the stages cannot be estimated.") else tr("Noite sem relógio: não há fases do sono para mostrar.", "Night without the watch: there are no sleep stages to show."))
        secao(tr("Sinais", "Cues")); if (cega) texto(tr("Escondidos até o fim do teste.", "Hidden until the test ends.")) else par(tr("Tocados", "Played"), v.sinais.size.toString())
        if (v.sinais.isNotEmpty()) { par(tr("Primeiro e último", "First and last"), tr("${d.hora(v.quando(v.sinais.first()))} e ${d.hora(v.quando(v.sinais.last()))}", "${d.hora(v.quando(v.sinais.first()))} and ${d.hora(v.quando(v.sinais.last()))}")); if (r != null) par(tr("Em REM, pela estimativa", "In REM, by our estimate"), tr("${r.sinaisEmRem} de ${v.sinais.size}", "${r.sinaisEmRem} of ${v.sinais.size}")); par(tr("Você se mexeu depois", "You moved afterwards"), tr("${j.optInt("despertares")} vezes", "${j.optInt("despertares")} times")) }
        if (v.marcas.isNotEmpty()) { secao(tr("Durante a noite", "During the night")); v.marcas.forEach { m -> if (m.tipo == "nota" && d.audio(id, "-${m.t}").exists()) botao(tr("${d.hora(m.t)}: ouvir nota de voz", "${d.hora(m.t)}: play voice note"), false, 8) { ouvir(d.audio(id, "-${m.t}")) } else par(d.hora(m.t), m.nome) } }
        if (Saude.existe && v.epocas > 1) {
            secao("Samsung Health")
            if (v.samsung.isEmpty()) { nota(tr("Compare com as fases que o Samsung Health registrou.", "Compare with the stages Samsung Health recorded.")); botao(tr("Buscar esta noite", "Get this night"), false, 8) { buscar(id, j, v) } }
            else { par(tr("REM pelo Limiar", "REM by Limiar"), r?.let { Diario.tempo(it.minutos(Fase.REM)) } ?: tr("sem dados", "no data")); par(tr("REM pelo Samsung", "REM by Samsung"), Diario.tempo(v.samsungMin(Fase.REM))); if (!cega) par(tr("Sinais no REM do Samsung", "Cues in Samsung REM"), tr("${v.sinaisNoRemSamsung()} de ${v.sinais.size}", "${v.sinaisNoRemSamsung()} of ${v.sinais.size}")); nota(tr("Os dois são estimativas.", "Both are estimates.")) }
        }
        secao(tr("O que você viveu", "What you experienced"))
        j.optJSONObject("relato")?.let { q -> par(tr("Sonhos lúcidos", "Lucid dreams"), Diario.lucidos(q).toString()); Diario.CERTO[q.optInt("certo", -1)]?.let { par(tr("Deu certo?", "Did it work?"), it) }; q.optJSONArray("marcas").lista().forEach { texto(Diario.nomeDaMarca(it)) }; if (q.optString("texto").isNotEmpty()) texto(q.optString("texto")) }
        if (d.audio(id).exists()) botao(tr("Ouvir meu relato", "Play my report"), false) { ouvir(d.audio(id)) }
        botao(if (j.has("relato")) tr("Mudar o relato", "Edit the report") else tr("Contar", "Report"), !j.has("relato")) { relato(id) }
        botao(tr("Voltar", "Back"), j.has("relato")) { abrir(1) }
    }
    private fun buscar(id: Long, j: JSONObject, v: NoiteVista) {
        if (!Saude.liberado(this)) { requestPermissions(arrayOf(Saude.PERMISSAO), 3); avisa(tr("Permita a leitura do sono e toque de novo em Buscar.", "Allow sleep access and tap Get again.")); return }
        Saude.ler(this, id - 3600_000L, v.quando(v.epocas) + 3 * 3600_000L) { a, erro -> if (a != null && a.length() > 0) { d.gravar(id, j.put("samsung", a)); detalhe(id) } else avisa(erro ?: tr("O Samsung Health não registrou fases nesta noite.", "Samsung Health recorded no stages for this night.")) }
    }

    // ---- relato ----
    /** Pergunta central do diário. Devolve como ler a resposta: 2 sim, 1 em parte, 0 não, -1 sem resposta. */
    private fun deuCerto(atual: Int): () -> Int {
        texto(tr("Deu certo?", "Did it work?"), 19f, OURO, 24)
        val g = RadioGroup(this).apply { orientation = LinearLayout.HORIZONTAL }; var v = atual
        Diario.CERTO.forEach { (k, n) -> g.addView(RadioButton(this).apply { id = View.generateViewId(); text = n; textSize = 17f; setTextColor(CLARO); minHeight = px(48); isChecked = k == atual; setOnCheckedChangeListener { _, s -> if (s) v = k } }, LinearLayout.LayoutParams(0, -2, 1f)) }
        põe(g, 2); return { v }
    }
    private fun gravavel(f: File) {
        lateinit var b: Button
        b = botao(if (f.exists()) tr("Gravar de novo", "Record again") else tr("Gravar minha voz", "Record my voice")) { if (gravador == null) { if (gravar(f)) b.text = tr("Parar de gravar", "Stop recording") } else { pararAudio(); b.text = tr("Gravado. Gravar de novo", "Recorded. Record again") } }
    }
    fun relato(id: Long) {
        nova(); titulo(tr("O que você viveu?", "What did you experience?"))
        texto(tr("Fique parado, de olhos fechados, e conte em voz alta.", "Stay still, eyes closed, and tell it out loud.")); gravavel(d.audio(id))
        val j = d.ler(id); val modo = j?.let(Diario::modoDe) ?: Modo.SINAIS; val velho = j?.optJSONObject("relato"); val marcas = velho?.optJSONArray("marcas").lista().toMutableSet()
        val certo = deuCerto(velho?.optInt("certo", -1) ?: -1)
        nota(if (d.refinar) tr("A resposta ajusta as próximas noites.", "Your answer adjusts the next nights.") else tr("O ajuste automático está desligado.", "Automatic adjustment is turned off."))
        var sonhos = velho?.optInt("sonhos") ?: 0; var lucidos = Diario.lucidos(velho); contagem(sonhos, lucidos, { sonhos = it }, { lucidos = it })
        texto(tr("Marque o que aconteceu", "Mark what happened"), topo = 22)
        for ((k, v) in Diario.EXTRAS[modo].orEmpty() + Diario.MARCAS) põe(CheckBox(this).apply { text = v; textSize = 17f; setTextColor(CLARO); minHeight = px(48); isChecked = k in marcas; setOnCheckedChangeListener { _, s -> if (s) marcas += k else marcas -= k } }, 0)
        val t = campo(velho?.optString("texto").orEmpty(), tr("Escreva aqui, ou dite pelo microfone do teclado", "Write here, or dictate with the keyboard microphone"))
        botao(tr("Guardar", "Save")) {
            pararAudio(); if (lucidos > 0) marcas += "lucido" else if ("lucido" in marcas) lucidos = 1
            if (d.relatar(id, JSONObject().put("sonhos", maxOf(sonhos, lucidos)).put("lucidos", lucidos).put("certo", certo()).put("marcas", JSONArray(marcas.toList())).put("texto", t.text.toString().trim()))) abrir(0) else detalhe(id)
        }
    }

    private fun contagem(s: Int, l: Int, fs: (Int) -> Unit, fl: (Int) -> Unit) {
        val n = (0..6).map { it.toString() }
        escolha(tr("Sonhos que lembro", "Dreams I remember"), n, s.coerceIn(0, 6), fs); escolha(tr("Sonhos lúcidos", "Lucid dreams"), n, l.coerceIn(0, 6), fl)
        nota(tr("Só conte como lúcido se você percebeu, durante o sonho, que estava sonhando.", "Only count it as lucid if you realized, during the dream, that you were dreaming."))
    }
    /** Manhã sem o app. Serve de comparação para as noites com ele. */
    fun manha(id: Long) {
        val velho = d.relato(id); var s = velho?.optInt("sonhos") ?: 0; var l = velho?.optInt("lucidos") ?: 0
        nova(); titulo(mostra(Diario.MANHA)); contagem(s, l, { s = it }, { l = it }); val t = campo(velho?.optString("texto").orEmpty(), tr("O que você sonhou?", "What did you dream?"))
        botao(tr("Guardar", "Save")) { d.gravarRelato(id, JSONObject().put("tipo", Diario.MANHA).put("sonhos", maxOf(s, l)).put("lucidos", l).put("texto", t.text.toString().trim())); abrir(4) }
        if (velho != null) botao(tr("Apagar", "Delete"), false) { d.apagarRelato(id); abrir(4) }
    }

    // ---- aba Teste ----
    private fun vezes(x: Double) = String.format(Idioma.local, "%.1f", x)
    private fun testes() {
        titulo(tr("Seus sonhos lúcidos", "Your lucid dreams")); val m = d.manhas(); val agora = System.currentTimeMillis()
        if (m.none { d.data(it.t) == d.data(agora) }) botao(tr("Registrar esta manhã sem o app", "Log this morning without the app")) { manha(agora) }
        if (m.isEmpty()) texto(tr("Comece com 7 manhãs sem o app. Elas mostram quantos sonhos lúcidos você já tem por semana.", "Start with 7 mornings without the app. They show how many lucid dreams you already have per week."))
        else {
            secao(tr("Por semana", "Per week"))
            val sem = (m.groupBy { ((agora - it.t) / (7 * 86_400_000L)).toInt() }).toSortedMap()
            for ((k, l) in sem.entries.take(8)) par(if (k == 0) tr("Últimos 7 dias", "Last 7 days") else if (k == 1) tr("Uma semana antes", "One week earlier") else tr("$k semanas antes", "$k weeks earlier"), l.sumOf { it.lucidos }.let { tr("$it ${if (it == 1) "lúcido" else "lúcidos"}, ${l.size} ${if (l.size == 1) "manhã" else "manhãs"}", "$it lucid, ${l.size} ${if (l.size == 1) "morning" else "mornings"}") })
            secao(tr("Antes e depois", "Before and after")); val (com, sem2) = m.partition { it.comApp }
            for ((n, l) in listOf(tr("Sem o app", "Without the app") to sem2, tr("Com o app", "With the app") to com)) par(n, if (l.isEmpty()) tr("sem manhãs", "no mornings") else tr("${vezes(Teste.Placar(l.size, l.sumOf { it.lucidos }).porSemana)} por semana, ${l.size} ${if (l.size == 1) "manhã" else "manhãs"}", "${vezes(Teste.Placar(l.size, l.sumOf { it.lucidos }).porSemana)} per week, ${l.size} ${if (l.size == 1) "morning" else "mornings"}"))
            nota(if (sem2.size < 7) tr("Faltam ${7 - sem2.size} manhãs sem o app para uma comparação justa.", "${7 - sem2.size} more mornings without the app are needed for a fair comparison.") else tr("Esta comparação ainda mistura expectativa e acaso. O teste abaixo separa melhor.", "This comparison still mixes expectation and chance. The test below separates them better."))
        }
        val p = d.pergunta
        if (p != null) {
            secao(tr("Teste em andamento", "Test in progress")); texto(p.nome, 19f); texto(p.explica, 15f, FRACO, 4)
            val (a, b) = d.placar(); val (v, lado) = Teste.veredito(a, b); val mostra = !p.cego || v == Teste.Veredito.FORTE
            par(tr("Noites contadas", "Nights counted"), "${a.noites + b.noites}")
            if (mostra && v != Teste.Veredito.CEDO) lados(p, a, b)
            texto(when (v) { Teste.Veredito.CEDO -> tr("Ainda é cedo. A primeira leitura sai com ${Teste.MINIMO} noites de cada lado.", "Too early. The first reading comes with ${Teste.MINIMO} nights on each side."); Teste.Veredito.FORTE -> tr("Resultado forte: ${if (lado == 0) p.a else p.b} rende mais para você.", "Strong result: ${if (lado == 0) p.a else p.b} works better for you.")
                Teste.Veredito.INDICIO -> if (p.cego) tr("Há um indício de diferença. Continue para confirmar.", "There is a hint of a difference. Keep going to confirm it.") else tr("Indício a favor de: ${if (lado == 0) p.a else p.b}. Continue para confirmar.", "Hint in favor of: ${if (lado == 0) p.a else p.b}. Keep going to confirm it."); else -> tr("Ainda não dá para saber. A diferença pode ser acaso.", "Cannot tell yet. The difference may be chance.") })
            nota(tr("Continue sua vida igual: mesmo horário, mesmo treino. Durante o teste, os ajustes automáticos ficam parados.", "Keep your routine: same schedule, same training. During the test, automatic adjustments are paused."))
            botao(tr("Encerrar e ver o resultado", "End and see the result"), v == Teste.Veredito.FORTE) { caixa().setTitle(tr("Encerrar o teste?", "End the test?")).setMessage(tr("Depois de ver o resultado, este teste não pode continuar.", "Once you see the result, this test cannot continue.")).setPositiveButton(tr("Encerrar", "End")) { _, _ -> encerrar() }.setNegativeButton(tr("Cancelar", "Cancel"), null).show() }
        } else {
            secao(tr("Teste o que funciona em você", "Test what works for you")); texto(tr("O app sorteia como será cada noite e compara os sonhos lúcidos por semana.", "The app draws how each night will be and compares lucid dreams per week."))
            Pergunta.entries.forEach { q -> botao(q.nome, false, 10) { propor(q) } }
            nota(tr("Tenha paciência: diferenças do tamanho das vistas em estudos podem pedir 30 a 60 noites de cada lado.", "Be patient: differences the size of those seen in studies may take 30 to 60 nights on each side."))
        }
        if (d.testes.isNotEmpty()) { secao(tr("Testes encerrados", "Finished tests")); d.testes.forEach { (t, s) -> texto("${d.data(t)}. $s", 15f) } }
    }
    private fun lados(p: Pergunta, a: Teste.Placar, b: Teste.Placar) = listOf(p.a to a, p.b to b).forEach { (n, x) -> val f = x.faixa(); par(n, "${emNoites(x)}"); nota(tr("Perto de ${vezes(x.porSemana)} por semana. Faixa provável: ${vezes(f.first)} a ${vezes(f.second)}.", "About ${vezes(x.porSemana)} per week. Likely range: ${vezes(f.first)} to ${vezes(f.second)}.")) }
    private fun emNoites(x: Teste.Placar) = tr("${x.lucidos} em ${x.noites} ${if (x.noites == 1) "noite" else "noites"}", "${x.lucidos} in ${x.noites} ${if (x.noites == 1) "night" else "nights"}")
    private fun propor(p: Pergunta) {
        if (p == Pergunta.LUZ && d.mascara.isEmpty()) { avisa(tr("Este teste precisa da máscara de luz.", "This test needs the light mask.")); mascara(); return }
        if (p == Pergunta.VOZ && d.voz() == null) { avisa(tr("Grave a sua voz primeiro.", "Record your voice first.")); fino(); return }
        val base = d.manhas().count { !it.comApp }
        caixa().setTitle(p.nome).setMessage(tr("${p.explica}\n\nCada noite será sorteada entre \"${p.a}\" e \"${p.b}\".", "${p.explica}\n\nEach night will be drawn between \"${p.a}\" and \"${p.b}\".") + if (base < 7) tr("\n\nVocê tem $base de 7 manhãs sem o app. Pode começar assim mesmo.", "\n\nYou have $base of 7 mornings without the app. You can start anyway.") else "").setPositiveButton(tr("Começar o teste", "Start the test")) { _, _ -> d.comecarTeste(p); inicio() }.setNegativeButton(tr("Cancelar", "Cancel"), null).show()
    }
    fun encerrar() {
        val p = d.pergunta ?: return; val (a, b) = d.placar(); val (v, lado) = Teste.veredito(a, b); val bom = if (lado == 0) p.a else p.b
        val fim = when (v) { Teste.Veredito.CEDO -> tr("Poucas noites para concluir.", "Too few nights to conclude."); Teste.Veredito.NADA -> tr("Não deu para separar os dois lados.", "The two sides could not be told apart."); Teste.Veredito.INDICIO -> tr("Indício a favor de: $bom.", "Hint in favor of: $bom."); Teste.Veredito.FORTE -> tr("Resultado forte a favor de: $bom.", "Strong result in favor of: $bom.") }
        d.encerrarTeste("${p.nome} ${p.a}: ${emNoites(a)}. ${p.b}: ${emNoites(b)}. $fim")
        nova(); titulo(tr("Resultado", "Result")); texto(p.nome, 19f); lados(p, a, b); texto(fim, 19f, OURO, 20)
        nota(tr("Chance estimada de \"$bom\" render mais: ${(maxOf(Teste.chance(a, b), Teste.chance(b, a)) * 100).toInt()}%. Mesmo um resultado forte pode enganar.", "Estimated chance that \"$bom\" works better: ${(maxOf(Teste.chance(a, b), Teste.chance(b, a)) * 100).toInt()}%. Even a strong result can be misleading."))
        if (!p.cego && (v == Teste.Veredito.INDICIO || v == Teste.Veredito.FORTE)) botao(tr("Usar nos meus ajustes", "Use it in my settings")) { d.aplicar(p, lado); avisa(tr("Pronto.", "Done.")); abrir(3) }
        botao(tr("Voltar", "Back"), false) { abrir(4) }
    }

    // ---- ajuste fino ----
    fun fino() {
        nova(); titulo(tr("Personalizar", "Customize"))
        if (d.pergunta != null) texto(tr("Há um teste em andamento. Mudar algo aqui pode estragar a comparação.", "A test is in progress. Changing something here may spoil the comparison."), 16f, OURO)
        secao(tr("Seu sinal", "Your cue")); val sons = Som.entries.filter { it != Som.VOZ || d.voz() != null }
        escolha(tr("Som", "Sound"), sons.map { it.nome }, sons.indexOf(d.sinal).coerceAtLeast(0)) { d.sinal = sons[it] }
        botao(if (d.voz() == null) tr("Gravar minha voz como sinal", "Record my voice as the cue") else tr("Gravar minha voz de novo", "Record my voice again"), false, 10) { gravarSinal() }
        nota(tr("Diga algo curto e calmo, como \"isto é um sonho\". O app corta o silêncio e iguala o volume.", "Say something short and calm, like \"this is a dream\". The app trims the silence and evens out the volume."))
        botao(tr("Ouvir em teste", "Listen in test mode"), false, 10) { pedir(); ligar(Noite.TESTE) }
        secao(tr("Seus avisos de sonho", "Your dream signs")); nota(tr("O treino passa a dizer: \"Quando aparecer ..., vou lembrar que estou sonhando.\"", "The training will say: \"When ... appears, I will remember that I am dreaming.\""))
        val achados = Avisos.achar(d.textos()); val todos = (d.avisos + achados.map { it.first }).distinct()
        todos.forEach { a -> põe(CheckBox(this).apply { text = a + (achados.firstOrNull { it.first == a }?.let { tr(", em ${it.second} relatos", ", in ${it.second} reports") } ?: ""); textSize = 17f; setTextColor(CLARO); minHeight = px(48); isChecked = a in d.avisos; setOnCheckedChangeListener { _, s -> d.avisos = if (s) (d.avisos + a).distinct() else d.avisos - a } }, 0) }
        if (achados.isEmpty()) nota(tr("Quando algo se repetir em 2 relatos escritos, aparece aqui.", "When something repeats in 2 written reports, it shows up here."))
        val novo = linha("", tr("Outro aviso, como: a casa da minha avó", "Another sign, such as: my grandmother's house")); botao(tr("Adicionar aviso", "Add dream sign"), false, 8) { novo.text.toString().trim().let { if (it.isNotEmpty()) { d.avisos = (d.avisos + it).distinct().take(6); fino() } } }
        secao(tr("Sua frase", "Your phrase")); val f = linha(d.frase, tr("Hoje eu percebo que estou sonhando.", "Today I notice that I am dreaming.")); botao(tr("Guardar frase", "Save phrase"), false, 8) { d.frase = f.text.toString().trim(); avisa(tr("Guardada. Ela entra no treino.", "Saved. It joins the training.")) }
        secao(tr("Voz do treino", "Training voice")); lista(tr("Ritmo", "Pace"), listOf(tr("Bem lento", "Very slow") to 70, tr("Lento", "Slow") to 82, "Normal" to 100), Math.round(d.vozRitmo * 100)) { d.vozRitmo = it / 100f }
        lista(tr("Tom", "Pitch"), listOf(tr("Grave", "Low") to 80, tr("Médio", "Medium") to 95, tr("Agudo", "High") to 115), Math.round(d.vozTom * 100)) { d.vozTom = it / 100f }
        lista(tr("Pausas", "Pauses"), listOf(tr("Curtas", "Short") to 70, tr("Normais", "Normal") to 100, tr("Longas", "Long") to 150), d.pausas) { d.pausas = it }
        lista(tr("Repetições do treino", "Training repetitions"), listOf(tr("Automático", "Automatic") to 0, "1" to 1, "2" to 2, "4" to 4, "6" to 6), d.repete) { d.repete = it }
        secao(tr("Sinais durante o sono", "Cues during sleep")); lista(tr("Intervalo mínimo", "Minimum interval"), listOf(tr("30 segundos", "30 seconds") to 1, tr("1 minuto", "1 minute") to 2, tr("2 minutos", "2 minutes") to 4, tr("5 minutos", "5 minutes") to 10), d.cada) { d.cada = it }
        lista(tr("Máximo por noite", "Maximum per night"), listOf(tr("Sem limite", "No limit") to 0, "20" to 20, "40" to 40, "80" to 80, "150" to 150), d.maximo) { d.maximo = it }
        lista(tr("Subida do volume", "Volume increase"), listOf(tr("Nenhuma", "None") to 0, tr("Suave", "Gentle") to 3, "Normal" to 6), d.subida) { d.subida = it }
        lista(tr("Cochilo", "Nap"), listOf(tr("60 minutos", "60 minutes") to 60, tr("90 minutos", "90 minutes") to 90, tr("120 minutos", "120 minutes") to 120), d.cochiloMin) { d.cochiloMin = it }
        secao(tr("Detector no seu corpo", "Detector on your body"))
        val (n, c) = d.calibrar(); val falta = d.noites().filter { id -> d.ler(id)?.let { !it.has("samsung") && it.optInt("comRelogio") > 240 && Diario.modoDe(it) != Modo.COCHILO } == true }.take(20)
        texto(if (d.limiar > 0) tr("Usando a exigência calibrada: ${d.limiar}%.", "Using the calibrated threshold: ${d.limiar}%.") else if (d.corte() != null) tr("Usando a exigência aprendida com as suas noites: ${Math.round(d.corte()!! * 100)}%.", "Using the threshold learned from your nights: ${Math.round(d.corte()!! * 100)}%.") else tr("Usando o ajuste \"${d.rigor.nome}\".", "Using the \"${d.rigor.nome}\" setting."))
        if (c == null) nota(tr("Com ${Calibragem.NOITES} noites do Samsung Health, o app calcula a melhor exigência para você. Já tem $n.", "With ${Calibragem.NOITES} Samsung Health nights, the app calculates the best threshold for you. You have $n so far."))
        else { par(tr("Sinais em REM, hoje", "Cues in REM, today"), "${(c.acertoAtual * 100).toInt()}%"); par(tr("Com a exigência pessoal", "With the personal threshold"), "${(c.acerto * 100).toInt()}%"); nota(tr("Medido em $n noites, contra o Samsung Health, que também erra.", "Measured on $n nights against Samsung Health, which also makes mistakes.")); if (c.acerto > c.acertoAtual + .03) botao(tr("Usar a exigência pessoal", "Use the personal threshold"), true, 10) { d.limiar = Math.round(c.limiar * 100).toInt(); fino() } }
        if (d.limiar > 0) botao(tr("Voltar à exigência comum", "Go back to the default threshold"), false, 10) { d.limiar = 0; fino() }
        if (Saude.existe && falta.isNotEmpty()) botao(tr("Buscar ${falta.size} noites no Samsung Health", "Get ${falta.size} nights from Samsung Health"), false, 10) { if (!Saude.liberado(this)) requestPermissions(arrayOf(Saude.PERMISSAO), 3) else buscarTodas(falta, 0) }
        botao(tr("Restaurar os ajustes de fábrica", "Restore default settings"), false, 30) { caixa().setTitle(tr("Restaurar os ajustes?", "Restore the settings?")).setMessage(tr("Volumes, diário, frase, avisos e voz gravada continuam.", "Volumes, journal, phrase, dream signs and recorded voice are kept.")).setPositiveButton(tr("Restaurar", "Restore")) { _, _ -> d.restaurar(); fino() }.setNegativeButton(tr("Cancelar", "Cancel"), null).show() }
        botao(tr("Voltar", "Back"), true, 10) { abrir(3) }
    }
    private fun linha(s: String, dica: String) = EditText(this).apply { hint = dica; setHintTextColor(FRACO); setTextColor(CLARO); textSize = 17f; isSingleLine = true; setText(s) }.also { põe(it, 8) }
    private fun lista(n: String, l: List<Pair<String, Int>>, atual: Int, f: (Int) -> Unit) = escolha(n, l.map { it.first }, l.indexOfFirst { it.second == atual }.coerceAtLeast(0)) { f(l[it].second) }
    private fun buscarTodas(l: List<Long>, achou: Int) {
        val id = l.firstOrNull() ?: run { avisa(tr("$achou noites encontradas.", "$achou nights found.")); if (dentro) fino(); return }; val j = d.ler(id) ?: return buscarTodas(l.drop(1), achou); val v = NoiteVista(j, id)
        Saude.ler(this, id - 3600_000L, v.quando(v.epocas) + 3 * 3600_000L) { a, _ -> val ok = a != null && a.length() > 0; if (ok) d.gravar(id, j.put("samsung", a)); buscarTodas(l.drop(1), achou + if (ok) 1 else 0) }
    }
    /** Grava 5 s direto do microfone. O mesmo som serve no treino e durante o sono. */
    @android.annotation.SuppressLint("MissingPermission") private fun gravarSinal() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) { requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 2); return }
        avisa(tr("Fale agora. Gravo por 5 segundos.", "Speak now. Recording for 5 seconds."))
        Thread {
            val bruto = ShortArray(5 * Sinal.TAXA)
            val ok = runCatching {
                val r = android.media.AudioRecord(MediaRecorder.AudioSource.MIC, Sinal.TAXA, android.media.AudioFormat.CHANNEL_IN_MONO, android.media.AudioFormat.ENCODING_PCM_16BIT, Sinal.TAXA * 2)
                try { r.startRecording(); var n = 0; while (n < bruto.size) { val k = r.read(bruto, n, bruto.size - n); if (k <= 0) break; n += k }; r.stop() } finally { r.release() }
                d.guardarVoz(bruto)
            }.getOrDefault(false)
            runOnUiThread { if (ok) { d.sinal = Som.VOZ; avisa(tr("Pronto. Sua voz agora é o sinal.", "Done. Your voice is now the cue.")) } else avisa(tr("Não ouvi a sua voz. Tente mais perto do microfone.", "I could not hear your voice. Try closer to the microphone.")); if (dentro && !isDestroyed) fino() }
        }.start()
    }

    // ---- aba Diário ----
    private fun diario() {
        titulo(tr("Diário", "Journal")); texto(tr("Sonhos, viagens e meditações, com ou sem o app na noite.", "Dreams, out-of-body experiences and meditations, with or without the app that night."))
        botao(tr("Novo relato", "New entry")) { solto(System.currentTimeMillis()) }
        val itens = d.relatos().map { it to false } + d.noites().filter { d.ler(it)?.has("relato") == true }.map { it to true }
        if (itens.isEmpty()) return
        val busca = EditText(this).apply { hint = tr("Procurar no diário", "Search the journal"); setHintTextColor(FRACO); setTextColor(CLARO); textSize = 17f; isSingleLine = true }; põe(busca, 18)
        val lista = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; põe(lista, 4); val fora = col
        fun pinta(q: String) {
            lista.removeAllViews(); col = lista; var n = 0
            for ((id, noite) in itens.sortedByDescending { it.first }) {
                val j = (if (noite) d.ler(id)?.optJSONObject("relato") else d.relato(id)) ?: continue; val m = j.optJSONArray("marcas").lista()
                val tipo = if (!noite) mostra(j.optString("tipo")) else if ("lucido" in m) mostra("Sonho lúcido") else if ("saida" in m) mostra("Viagem astral") else tr("Noite", "Night")
                val s = tr("${d.data(id)}. $tipo${Diario.CERTO[j.optInt("certo", -1)]?.let { ". Deu certo: ${it.lowercase()}" } ?: ""}\n${j.optString("texto").ifEmpty { "Sem texto" }.take(140)}", "${d.data(id)}. $tipo${Diario.CERTO[j.optInt("certo", -1)]?.let { ". Worked: ${it.lowercase()}" } ?: ""}\n${j.optString("texto").ifEmpty { "No text" }.take(140)}")
                if (q.isNotBlank() && !("$tipo ${j.optString("texto")}").contains(q.trim(), true)) continue
                botao(s, false, 8) { if (noite) detalhe(id) else if (j.optString("tipo") == Diario.MANHA) manha(id) else solto(id) }.gravity = Gravity.START or Gravity.CENTER_VERTICAL
                if (++n >= 60) break
            }
            if (n == 0) texto(tr("Nada com essa palavra.", "Nothing with that word.")); col = fora
        }
        busca.addTextChangedListener(object : android.text.TextWatcher { override fun afterTextChanged(e: android.text.Editable?) = pinta(e.toString()); override fun beforeTextChanged(a: CharSequence?, b: Int, c: Int, e: Int) = Unit; override fun onTextChanged(a: CharSequence?, b: Int, c: Int, e: Int) = Unit })
        pinta("")
    }
    fun solto(id: Long) {
        val velho = d.relato(id); var tipo = velho?.optString("tipo") ?: Diario.TIPOS[0]
        nova(); titulo(if (velho == null) tr("Novo relato", "New entry") else d.data(id))
        escolha(tr("Tipo", "Type"), Diario.TIPOS.map(::mostra), Diario.TIPOS.indexOf(tipo).coerceAtLeast(0)) { tipo = Diario.TIPOS[it] }
        gravavel(d.audioRelato(id)); if (d.audioRelato(id).exists()) botao(tr("Ouvir", "Play"), false) { ouvir(d.audioRelato(id)) }
        val t = campo(velho?.optString("texto").orEmpty(), tr("O que você viu, ouviu e sentiu?", "What did you see, hear and feel?"))
        val certo = deuCerto(velho?.optInt("certo", -1) ?: -1)
        botao(tr("Guardar", "Save")) { pararAudio(); if (t.text.isBlank() && !d.audioRelato(id).exists()) avisa(tr("Escreva ou grave algo antes de guardar.", "Write or record something before saving.")) else { d.gravarRelato(id, JSONObject().put("tipo", tipo).put("certo", certo()).put("texto", t.text.toString().trim())); abrir(2) } }
        if (velho != null) botao(tr("Apagar", "Delete"), false) { caixa().setTitle(tr("Apagar este relato?", "Delete this entry?")).setMessage(tr("O texto e o áudio serão apagados deste celular.", "The text and audio will be deleted from this phone.")).setPositiveButton(tr("Apagar", "Delete")) { _, _ -> d.apagarRelato(id); abrir(2) }.setNegativeButton(tr("Cancelar", "Cancel"), null).show() }
    }

    // ---- aba Ajustes ----
    private fun ajustes() {
        titulo(tr("Ajustes", "Settings"))
        botao(tr("Personalizar som, voz, frases e detector", "Customize sound, voice, phrases and detector")) { fino() }
        secao(tr("Sinais", "Cues")); escolha(tr("Começar após", "Start after"), HORAS.map { tr("$it horas", "$it hours") }, HORAS.indexOf(d.inicioH).coerceAtLeast(0)) { d.inicioH = HORAS[it] }
        escolha(tr("Quando tocar", "When to play"), Rigor.entries.map { it.nome }, d.rigor.ordinal) { d.rigor = Rigor.entries[it] }
        volumes(); chave(tr("Vibrar o relógio junto com o som", "Vibrate the watch along with the sound"), d.vibrar) { d.vibrar = it }
        secao(tr("Máscara de luz", "Light mask")); nota(if (d.mascara.isEmpty()) tr("Opcional. Uma luz vermelha lenta acompanha o som.", "Optional. A slow red light goes with the sound.") else tr("Sinal: ${d.canal.nome.lowercase()}.", "Cue: ${d.canal.nome.lowercase()}.")); botao(tr("Máscara de luz", "Light mask"), false, 8) { mascara() }
        secao(tr("Madrugada", "Wake back to bed"))
        escolha(tr("Treino acordado", "Training while awake"), Roteiro.VIGILIAS.map { tr("$it minutos", "$it minutes") }, Roteiro.VIGILIAS.indexOf(d.vigilia).coerceAtLeast(0)) { d.vigilia = Roteiro.VIGILIAS[it] }
        escolha(tr("Acordar entre", "Wake me between"), JANELAS.map { janela(it) }, JANELAS.indexOf(d.janelaH).coerceAtLeast(0)) { d.janelaH = JANELAS[it] }
        escolha(tr("Vibração do aviso", "Alert vibration"), listOf(tr("Leve", "Light"), tr("Média", "Medium"), tr("Forte", "Strong")), d.aviso - 1) { d.aviso = it + 1 }
        secao(tr("Ajuste automático", "Automatic adjustment")); chave(tr("Ajustar pelo que eu conto no diário", "Adjust based on my journal"), d.refinar) { d.refinar = it }
        nota(tr("Muda no máximo um ajuste por vez, além do volume, e mostra o motivo. Quando dá certo, não mexe em nada.", "Changes at most one setting at a time, besides the volume, and shows the reason. When it works, it changes nothing."))
        d.mudancas.take(8).let { m -> if (m.isEmpty()) nota(tr("Nenhuma mudança ainda.", "No changes yet.")) else m.forEach { (id, s) -> texto("${d.data(id)}: $s", 15f, CLARO, 8) } }
        secao(tr("Treino", "Training")); escolha(tr("Duração", "Length"), listOf(tr("Automática", "Automatic"), tr("Completo", "Full"), tr("Curto", "Short")), d.treino) { d.treino = it }
        chave(tr("Voz quando eu acordar de um sonho", "Voice when I wake from a dream"), d.vozAoAcordar) { d.vozAoAcordar = it }
        nota(tr("Uma frase baixa ajuda a ficar parado e voltar ao sonho, ou a tentar sair do corpo. No máximo 3 por noite. É experimental.", "A quiet phrase helps you stay still and return to the dream, or try to leave your body. At most 3 per night. Experimental."))
        secao("Fone")
        chave(tr("Sopro de fundo no treino", "Soft background sound during training"), d.fundo) { d.fundo = it }
        chave(tr("Batida binaural no treino", "Binaural beat during training"), d.binaural) { d.binaural = it }
        nota(tr("Efeito incerto. Pode relaxar, mas não há prova de que cause sonho lúcido ou projeção.", "Uncertain effect. It may relax you, but there is no proof that it causes lucid dreams or projection."))
        chave(tr("Usar os toques do fone", "Use earbud taps"), d.toquesNoFone) { d.toquesNoFone = it }
        nota(tr("1 toque: acordei. 2 toques: tive lucidez. 3 toques: gravar nota de voz.", "1 tap: I woke up. 2 taps: I was lucid. 3 taps: record a voice note."))
        nota(tr("Desligue o cancelamento de ruído. Se o travesseiro apertar o fone, bloqueie os toques no Galaxy Wearable.", "Turn off noise cancelling. If the pillow presses the earbuds, block touches in Galaxy Wearable."))
        if (Saude.existe) { secao("Samsung Health"); nota(tr("No Samsung Health, ligue a sincronização do sono com o Conexão Saúde.", "In Samsung Health, turn on sleep sync with Health Connect.")); botao(if (Saude.liberado(this)) tr("Leitura do sono permitida", "Sleep access allowed") else tr("Permitir leitura do sono", "Allow sleep access"), false, 8) { if (!Saude.liberado(this)) requestPermissions(arrayOf(Saude.PERMISSAO), 3) } }
        secao(tr("Cópia na nuvem", "Cloud backup")); nota(if (Nuvem(this).ligada) tr("Ligada.", "On.") else tr("Desligada. Se perder o celular, você perde as noites e o diário.", "Off. If you lose your phone, you lose your nights and journal.")); botao(tr("Cópia na nuvem", "Cloud backup"), false, 8) { nuvem() }
        secao(tr("Melhorar o detector", "Improve the detector")); nota(if (d.doando) tr("Enviando suas noites sem identificação.", "Sharing your nights without identification.") else tr("Desligado. Nada é enviado.", "Off. Nothing is sent.")); botao(tr("Ajudar com as minhas noites", "Help with my nights"), false, 8) { doacao() }
        secao(tr("Ajuda", "Help")); botao(tr("Como funciona", "How it works"), false, 8) { como() }
        secao("Idioma / Language"); escolha(tr("Idioma", "Language"), Idioma.nomes, d.idioma) { d.idioma = it; inicio() }
        nota(tr("A voz do treino usa o mesmo idioma.", "The training voice uses the same language."))
        secao(tr("Cuidado", "Safety")); botao(tr("Rever os avisos", "Review the warnings"), false, 8) { caixa().setTitle(tr("Avisos", "Warnings")).setMessage(tr("Sons durante o sono podem deixá-lo mais agitado.\n\nNão use sem orientação profissional se tem epilepsia, psicose, mania ou dissociação.\n\nNão dirija logo após uma sessão ou uma noite ruim.\n\nNunca faça algo perigoso para testar se é um sonho.", "Sounds during sleep can make you more restless.\n\nDo not use it without professional advice if you have epilepsy, psychosis, mania or dissociation.\n\nDo not drive right after a session or a bad night.\n\nNever do anything dangerous to test whether you are dreaming.")).setPositiveButton(tr("Fechar", "Close"), null).show() }
    }

    /** Ligar, regular e desligar a máscara de luz. */
    fun mascara() {
        nova(); titulo(tr("Máscara de luz", "Light mask"))
        if (d.mascara.isEmpty()) {
            texto(tr("Dois LEDs vermelhos fracos acendem e apagam devagar sobre os olhos fechados, junto com o som. No sonho, a luz pode aparecer como um farol, um pôr do sol ou o ambiente mudando de cor.", "Two dim red LEDs fade in and out slowly over your closed eyes, along with the sound. In a dream, the light may show up as a lighthouse, a sunset or a change of color around you."))
            secao(tr("O que se sabe", "What we know")); texto(tr("Num teste com 14 pessoas, houve 22 sonhos lúcidos nas noites com luz e 10 nas noites sem luz. É animador, mas foi um estudo pequeno.", "In a trial with 14 people, there were 22 lucid dreams on nights with light and 10 on nights without it. That is encouraging, but it was a small study."))
            secao(tr("Do que precisa", "What you need")); texto(tr("Da máscara montada com a placa ESP32. O passo a passo acompanha o app.", "The mask, built with the ESP32 board. The step-by-step guide comes with the app."))
            secao(tr("Não use se", "Do not use it if")); texto(tr("Você ou alguém da sua família próxima já teve epilepsia ou convulsão, ou se luzes causam enxaqueca, tontura ou mal-estar em você.", "You or a close relative has ever had epilepsy or a seizure, or if lights give you migraine, dizziness or discomfort."))
            botao(tr("Procurar a máscara", "Search for the mask"), true, 24) {
                caixa().setTitle(tr("Antes de usar luz", "Before using light")).setMessage(tr("Confirme que ninguém da sua família próxima, nem você, teve epilepsia ou convulsão, e que luzes não lhe fazem mal.\n\nPare se sentir qualquer desconforto.", "Confirm that neither you nor any close relative has had epilepsy or a seizure, and that lights do not make you unwell.\n\nStop if you feel any discomfort.")).setPositiveButton(tr("Confirmo", "I confirm")) { _, _ -> procurar() }.setNegativeButton(tr("Cancelar", "Cancel"), null).show()
            }
            botao(tr("Voltar", "Back"), false) { abrir(3) }; return
        }
        escolha(tr("Sinal", "Cue"), Canal.entries.map { it.nome }, d.canal.ordinal) { d.canal = Canal.entries[it] }
        nota(tr("No treino, som e luz aparecem juntos, para você ligar os dois à ideia de estar sonhando. Se a máscara desconectar, o som continua.", "During training, sound and light come together, so you link both to the idea of dreaming. If the mask disconnects, the sound goes on."))
        brilho(); nota(tr("Comece baixo, no escuro e de olhos fechados. Deve ser só perceptível. Se a luz acordar você, o app baixa o brilho.", "Start low, in the dark, with your eyes closed. It should be barely noticeable. If the light wakes you, the app lowers the brightness."))
        botao(tr("Testar a luz", "Test the light"), true, 20) { pedir(); ligar(Noite.TESTE) }
        nota(tr("O botão da caixa apaga a luz por 8 horas. Outro toque libera.", "The box button turns the light off for 8 hours. Another press unlocks it."))
        botao(tr("Esquecer esta máscara", "Forget this mask"), false, 24) { if (d.pergunta == Pergunta.LUZ) avisa(tr("Encerre antes o teste da luz.", "End the light test first.")) else { d.mascara = ""; mascara() } }
        botao(tr("Voltar", "Back"), false) { abrir(3) }
    }
    private fun brilho() {
        texto(tr("Brilho", "Brightness"), topo = 18)
        põe(SeekBar(this).apply {
            max = 97; progress = (d.brilho * 100).toInt() - 3; contentDescription = tr("Brilho da máscara", "Mask brightness"); minimumHeight = px(48)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(b: SeekBar?, p: Int, u: Boolean) { if (u) d.brilho = (p + 3) / 100.0 }
                override fun onStartTrackingTouch(b: SeekBar?) = Unit
                override fun onStopTrackingTouch(b: SeekBar?) = Unit
            })
        }, 2)
    }
    private fun procurar() {
        if (!Mascara.liberada(this)) { requestPermissions(Mascara.permissoes, 5); avisa(tr("Permita o Bluetooth e toque de novo em Procurar.", "Allow Bluetooth and tap Search again.")); return }
        if (!Mascara.radioLigado(this)) { avisa(tr("Ligue o Bluetooth do celular.", "Turn on Bluetooth on the phone.")); return }
        avisa(tr("Procurando. Deixe a caixa ligada e perto.", "Searching. Keep the box powered on and nearby."))
        Mascara.procura(applicationContext) { e -> if (isDestroyed) return@procura; if (e == null) avisa(tr("Não encontrei. Confira se a caixa está na tomada e perto do celular.", "Not found. Check that the box is plugged in and close to the phone.")) else { d.mascara = e; avisa(tr("Máscara encontrada.", "Mask found.")); mascara() } }
    }

    /** Cópia de segurança: ligar, recuperar, ver o código e apagar. */
    fun nuvem(n: Nuvem = Nuvem(applicationContext)) {
        nova(); titulo(tr("Cópia na nuvem", "Cloud backup")); val livre = Noite.fase == Noite.Momento.NADA
        var ocupado = false
        fun roda(f: () -> Unit, ok: String?) { if (ocupado) return; if (!livre) { avisa(tr("Espere a noite terminar.", "Wait for the night to end.")); return }; ocupado = true; avisa(tr("Um momento...", "One moment...")); Nuvem.fazer(f) { e -> if (isDestroyed) return@fazer; (e ?: ok)?.let(::avisa); nuvem(n) } }
        if (!n.ligada) {
            texto(tr("Guarda noites, diário e ajustes para você recuperar em outro celular. Não precisa de conta nem de e-mail.", "Keeps nights, journal and settings so you can recover them on another phone. No account or email needed."))
            secao(tr("Como protege", "How it protects you")); texto(tr("Tudo é cifrado neste celular antes de sair. Nem quem administra a nuvem consegue ler seus sonhos.", "Everything is encrypted on this phone before it leaves. Not even the people who run the cloud can read your dreams."))
            texto(tr("A nuvem vê só o tamanho dos dados, quando mudaram e o endereço de internet do celular.", "The cloud only sees the size of the data, when it changed and the internet address of the phone."))
            texto(tr("Os áudios não vão. Eles ficam só neste celular.", "Audio is not sent. It stays on this phone only."))
            secao(tr("O seu código", "Your code")); texto(tr("Você recebe um código. Sem ele, ninguém recupera a cópia, nem você. Guarde fora do celular.", "You get a code. Without it, nobody can recover the backup, not even you. Keep it somewhere other than your phone."))
            botao(tr("Ligar a cópia", "Turn on backup")) { roda({ n.criar() }, null) }
            secao(tr("Já tenho um código", "I already have a code")); val c = linha("", tr("Digite ou cole o código", "Type or paste the code")); nota(tr("Traz os seus dados e os ajustes da nuvem. As noites deste celular continuam aqui.", "Brings your data and settings from the cloud. The nights on this phone stay here."))
            botao(tr("Recuperar meus dados", "Recover my data"), false) { roda({ n.entrar(c.text.toString()) }, tr("Seus dados voltaram.", "Your data is back.")) }
        } else {
            texto(if (n.ultima == 0L) tr("Ligada. Ainda não terminou a primeira cópia.", "On. The first backup has not finished yet.") else tr("Ligada. Última cópia: ${d.data(n.ultima)}, ${d.hora(n.ultima)}.", "On. Last backup: ${d.data(n.ultima)}, ${d.hora(n.ultima)}.")); n.erro?.let { texto(Nuvem.texto(it), 16f, OURO) }
            secao(tr("Seu código de recuperação", "Your recovery code")); texto(n.codigo!!, 17f).setTextIsSelectable(true); nota(tr("Guarde fora deste celular, num papel ou gerenciador de senhas. Quem tiver o código lê tudo. Se você o perder junto com o celular, não há como recuperar.", "Keep it outside this phone, on paper or in a password manager. Anyone with the code can read everything. If you lose it along with the phone, there is no way to recover."))
            botao(tr("Copiar o código", "Copy the code"), false) { getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(tr("Código do Limiar", "Limiar code"), n.codigo).apply { description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) } }); avisa(tr("Código copiado.", "Code copied.")) }
            botao(tr("Copiar para a nuvem agora", "Back up to the cloud now"), false) { roda(n::sincronizar, tr("Cópia em dia.", "Backup is up to date.")) }
            nota(tr("O app também copia sozinho ao abrir e ao sair.", "The app also backs up by itself when you open and leave it."))
            secao(tr("Parar", "Stop")); botao(tr("Desligar neste celular", "Turn off on this phone"), false, 8) { caixa().setTitle(tr("Desligar a cópia?", "Turn off backup?")).setMessage(tr("O que já está na nuvem continua lá. Para usar de novo, você precisa do código. Já guardou?", "What is already in the cloud stays there. To use it again, you need the code. Have you saved it?")).setPositiveButton(tr("Desligar", "Turn off")) { _, _ -> roda(n::desligar, tr("Cópia desligada.", "Backup turned off.")) }.setNegativeButton(tr("Cancelar", "Cancel"), null).show() }
            botao(tr("Apagar tudo da nuvem", "Delete everything from the cloud"), false) { caixa().setTitle(tr("Apagar a cópia da nuvem?", "Delete the cloud backup?")).setMessage(tr("A cópia some de vez e o código deixa de funcionar. Os dados deste celular continuam.", "The backup is gone for good and the code stops working. The data on this phone stays.")).setPositiveButton(tr("Apagar", "Delete")) { _, _ -> roda(n::apagarTudo, tr("Cópia apagada da nuvem.", "Backup deleted from the cloud.")) }.setNegativeButton(tr("Cancelar", "Cancel"), null).show() }
        }
        botao(tr("Voltar", "Back"), true, 24) { abrir(3) }
    }

    /** Envio de noites sem identificação, com autorização própria. */
    fun doacao(n: Nuvem = Nuvem(applicationContext)) {
        nova(); titulo(tr("Melhorar o detector", "Improve the detector")); var ocupado = false
        fun roda(f: () -> Unit, ok: String) { if (ocupado) return; if (Noite.fase != Noite.Momento.NADA) { avisa(tr("Espere a noite terminar.", "Wait for the night to end.")); return }; ocupado = true; avisa(tr("Um momento...", "One moment...")); Nuvem.fazer(f) { e -> if (isDestroyed) return@fazer; avisa(e ?: ok); doacao(n) } }
        texto(tr("O detector aprendeu com 31 pessoas usando outro relógio. Noites reais podem ensiná-lo a acertar mais.", "The detector learned from 31 people wearing a different watch. Real nights can teach it to be more accurate."))
        secao(tr("O que é enviado", "What is sent")); texto(tr("Movimento, batimento, chance de REM e fases do Samsung Health, em minutos desde o começo da noite. Só noites que têm essas fases.", "Movement, heart rate, REM likelihood and Samsung Health stages, in minutes from the start of the night. Only nights that have those stages."))
        secao(tr("O que nunca é enviado", "What is never sent")); texto(tr("Textos, áudios, respostas do diário, data, nome, e-mail e o código da cópia.", "Text, audio, journal answers, date, name, email and the backup code."))
        texto(tr("Quem administra o app consegue ver esses números, mas sem saber de quem são. O provedor vê o endereço de internet do celular no momento do envio.", "Whoever runs the app can see these numbers, but not whose they are. The provider sees the internet address of the phone at the moment of sending."))
        val f = n.doadas(); val p = n.paraDoar().size; secao(tr("Agora", "Now")); par(tr("Noites enviadas", "Nights sent"), "$f"); par(tr("Prontas para enviar", "Ready to send"), "$p")
        if (d.doando) { texto(tr("Ligado. O app envia as noites novas ao abrir e ao sair.", "On. The app sends new nights when you open and leave it.")); botao(tr("Parar de enviar", "Stop sending"), false) { d.doando = false; doacao(n) } }
        else { nota(tr("Só para maiores de 18 anos. É opcional, e o app funciona igual sem isso. Você pode parar e apagar quando quiser.", "Only for people over 18. It is optional, and the app works the same without it. You can stop and delete at any time.")); botao(tr("Autorizo o envio", "I authorize sending")) { roda(n::autorizar, tr("Obrigado. Envio ligado.", "Thank you. Sharing is on.")) } }
        if (d.doador.isNotEmpty()) botao(tr("Parar e apagar o que enviei", "Stop and delete what I sent"), false) { caixa().setTitle(tr("Apagar o que você enviou?", "Delete what you sent?")).setMessage(tr("As noites enviadas somem do servidor. As deste celular continuam. Um detector que já aprendeu com elas não muda.", "The nights you sent disappear from the server. The ones on this phone stay. A detector that has already learned from them does not change.")).setPositiveButton(tr("Apagar", "Delete")) { _, _ -> roda(n::desfazer, tr("Tudo apagado do servidor.", "Everything deleted from the server.")) }.setNegativeButton(tr("Cancelar", "Cancel"), null).show() }
        botao(tr("Voltar", "Back"), true, 24) { abrir(3) }
    }

    // ---- áudio e permissões ----
    private fun gravar(f: File): Boolean {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) { requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 2); return false }
        @Suppress("DEPRECATION") val g = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else MediaRecorder()
        return runCatching {
            g.setAudioSource(MediaRecorder.AudioSource.MIC); g.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4); g.setAudioEncoder(MediaRecorder.AudioEncoder.AAC); g.setAudioEncodingBitRate(64000); g.setAudioSamplingRate(44100)
            g.setOutputFile(f); g.prepare(); g.start(); gravador = g
        }.onFailure { g.release(); avisa(tr("Não consegui usar o microfone.", "I could not use the microphone.")) }.isSuccess
    }
    private fun ouvir(f: File) { pararAudio(); tocador = runCatching { MediaPlayer().apply { setDataSource(f.path); prepare(); start() } }.getOrNull(); if (tocador == null) avisa(tr("Não consegui tocar este áudio.", "I could not play this audio.")) }
    private fun pararAudio() { gravador?.let { runCatching { it.stop() }; it.release() }; gravador = null; tocador?.release(); tocador = null }
    private fun pedir() {
        val q = mutableListOf(Manifest.permission.RECORD_AUDIO); if (Build.VERSION.SDK_INT >= 33) q += Manifest.permission.POST_NOTIFICATIONS
        q.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }.takeIf { it.isNotEmpty() }?.let { requestPermissions(it.toTypedArray(), 1) }
    }
    companion object {
        /** Abre o Limiar no relógio, já começando. Trocável nos testes. */
        internal var abreRelogio: (Context) -> Unit = { c -> runCatching { androidx.wear.remote.interactions.RemoteActivityHelper(c).startRemoteActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Recado.comecar())).addCategory(Intent.CATEGORY_BROWSABLE)) } }
        val OURO = Color.rgb(224, 160, 80); val CLARO = Color.rgb(242, 226, 205); val FRACO = Color.rgb(168, 145, 120); val ABAS get() = listOf(0 to tr("Noite", "Night"), 1 to tr("Noites", "Nights"), 4 to tr("Teste", "Test"), 2 to tr("Diário", "Journal"), 3 to tr("Ajustes", "Settings")); val HORAS = listOf(3, 4, 5, 6); val JANELAS = listOf(5.0, 5.5, 6.0)
        private fun h(x: Double) = "${x.toInt()} h" + ((x * 60).toInt() % 60).let { if (it > 0) " $it" else "" }
        fun janela(x: Double) = tr("${h(x)} e ${h(x + 1.25)} de sono", "${h(x)} and ${h(x + 1.25)} of sleep") }
}

/** Linha do tempo da noite: fases, sinais e marcas, com a hora do relógio embaixo. */
class Grafico(c: Context, private val v: NoiteVista, private val hora: (Long) -> String) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val u = resources.displayMetrics.density
    init { contentDescription = tr("Linha do tempo da noite, com fases do sono, sinais tocados e marcas", "Night timeline with sleep stages, cues played and marks") }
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
        rotulo(tr("Sinais", "Cues"), y0); p.color = Color.rgb(242, 226, 205); for (s in v.sinais) k.drawCircle(x(s + .5f), y0, 2.2f * u, p); y0 += 24 * u
        rotulo(tr("Marcas", "Marks"), y0); for (m in v.marcas) { p.color = if (m.tipo == "lucido") Tela.OURO else if (m.tipo == "acordei" || m.tipo == "nota") Color.rgb(242, 226, 205) else Color.rgb(110, 90, 72); val q = x((m.t - v.zero) / 30000f); k.drawRect(q - u, y0 - 7 * u, q + u, y0 + 7 * u, p) }; y0 += 18 * u
        if (v.samsung.isNotEmpty()) { rotulo("Samsung", y0 + 22 * u); faixas(v.samsung.filter { it.second > v.zero && it.first < v.quando(v.epocas) }.map { Triple((it.first - v.zero) / 30000f, (it.second - v.zero) / 30000f, it.third) }, 11 * u); y0 += 52 * u }
        p.color = Tela.FRACO; p.textSize = 12 * u; p.textAlign = Paint.Align.CENTER; val passo = if (n > 480) 240 else 120
        var t = passo; while (t < n - 30) { k.drawText(hora(v.quando(t)), x(t.toFloat()), y0 + 14 * u, p); t += passo }
    }
    companion object { val ORDEM = listOf(Fase.ACORDADO, Fase.REM, Fase.LEVE, Fase.PROFUNDO); val COR = mapOf(Fase.ACORDADO to Color.rgb(222, 212, 198), Fase.REM to Tela.OURO, Fase.LEVE to Color.rgb(134, 98, 128), Fase.PROFUNDO to Color.rgb(92, 84, 160)) }
}

/** Desenho de uma noite típica: a linha desce no sono profundo e sobe no REM. As partes douradas são onde o som toca. */
class Ciclos(c: android.content.Context) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val u = resources.displayMetrics.density
    init { contentDescription = tr("Desenho de uma noite com cinco ciclos. O som toca nos trechos de sonho do fim da noite.", "Drawing of a night with five cycles. The sound plays in the dream stretches at the end of the night.") }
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
