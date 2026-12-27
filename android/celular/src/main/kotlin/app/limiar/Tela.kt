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
import kotlin.math.ln
import kotlin.math.pow

class Tela : Activity() {
    private val d by lazy { Diario(this) }
    private val mao = Handler(Looper.getMainLooper())
    private lateinit var col: LinearLayout
    private var gravador: MediaRecorder? = null
    private var tocador: MediaPlayer? = null
    private var fase = Noite.Fase.NADA
    private var estado: TextView? = null
    private val dp by lazy { resources.displayMetrics.density }

    override fun onCreate(s: Bundle?) { super.onCreate(s); inicio() }
    override fun onResume() { super.onResume(); if (Noite.fase != fase || Noite.fase != Noite.Fase.NADA) inicio(); laco() }
    override fun onPause() { mao.removeCallbacksAndMessages(null); super.onPause() }
    override fun onStop() { pararAudio(); super.onStop() }
    private fun laco() {
        if (Noite.fase != fase) inicio()
        estado?.text = situacao()
        mao.postDelayed(::laco, 1500)
    }

    // ---- peças ----
    private fun nova() {
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(px(22), px(24), px(22), px(40)) }
        estado = null; fase = Noite.fase
        setContentView(ScrollView(this).apply { setBackgroundColor(Color.BLACK); isFillViewport = true; fitsSystemWindows = true; addView(col) })
    }
    private fun px(v: Int) = (v * dp).toInt()
    private fun titulo(s: String) = texto(s, 28f, OURO, 0)
    private fun texto(s: String, tam: Float = 17f, cor: Int = CLARO, topo: Int = 10) = TextView(this).apply { text = s; textSize = tam; setTextColor(cor); setLineSpacing(0f, 1.15f) }.also { põe(it, topo) }
    private fun põe(v: View, topo: Int = 10, alt: Int = -2) { col.addView(v, LinearLayout.LayoutParams(-1, alt).apply { topMargin = px(topo) }) }
    private fun botao(s: String, forte: Boolean = true, topo: Int = 14, f: () -> Unit) = Button(this).apply {
        text = s; isAllCaps = false; textSize = 18f; stateListAnimator = null; minHeight = px(56); setTextColor(if (forte) Color.BLACK else CLARO)
        background = GradientDrawable().apply { cornerRadius = 14 * dp; if (forte) setColor(OURO) else { setColor(Color.rgb(16, 12, 10)); setStroke(px(1), Color.rgb(80, 60, 40)) } }
        setOnClickListener { f() }
    }.also { põe(it, topo) }
    private fun escolha(rotulo: String, itens: List<String>, atual: Int, f: (Int) -> Unit) {
        lateinit var b: Button
        var sel = atual
        b = botao("$rotulo: ${itens[atual]}", false, 10) { AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle(rotulo).setSingleChoiceItems(itens.toTypedArray(), sel) { j, i -> sel = i; f(i); b.text = "$rotulo: ${itens[i]}"; j.dismiss() }.show() }
    }

    // ---- telas ----
    fun inicio() {
        if (Noite.fase == Noite.Fase.NADA && d.ativa > 0) d.ativa = 0 // noite que o sistema encerrou: já está no diário
        when {
            !d.aceito -> cuidado()
            Noite.fase == Noite.Fase.TESTE -> teste()
            Noite.fase != Noite.Fase.NADA -> andamento()
            d.pausaAte > System.currentTimeMillis() -> pausa()
            else -> casa()
        }
    }
    private fun cuidado() {
        nova(); titulo("Antes de usar")
        texto("Este app toca sons enquanto você dorme. Isso pode deixar o sono mais agitado.")
        texto("Não use sem orientação profissional se você tem epilepsia, psicose, mania ou dissociação.")
        texto("Não dirija logo após uma sessão ou uma noite ruim.")
        texto("Nunca faça algo perigoso para testar se é um sonho.")
        texto("Se houver sensação de irrealidade, medo frequente ou noites ruins seguidas, o app faz uma pausa de 14 dias.")
        botao("Entendi e posso usar") { d.aceito = true; pedir(); inicio() }
    }
    private fun pausa() {
        nova(); titulo("Pausa")
        texto("Pelo que você contou, é melhor descansar até ${d.data(d.pausaAte)}. Se o mal-estar continuar, procure um profissional de saúde.")
        noites()
    }
    private fun casa() {
        nova(); titulo("Limiar")
        val falta = d.noites().firstOrNull()?.takeIf { d.ler(it)?.has("relato") == false && System.currentTimeMillis() - it < 36 * 3600_000L }
        if (falta != null) botao("Contar como foi a noite") { relato(falta) }
        texto("Deite, toque em começar e feche os olhos. O resto é por voz e som.")
        botao("Começar a noite", falta == null) { comecar() }
        escolha("Treino", Foco.entries.map { it.nome }, d.foco.ordinal) { d.foco = Foco.entries[it] }
        val l = listOf("Um por noite", "Nenhum") + Lugar.todos.map { it.nome }
        escolha("Lugar", l, when (d.lugar) { -1 -> 0; -2 -> 1; else -> d.lugar + 2 }) { d.lugar = when (it) { 0 -> -1; 1 -> -2; else -> it - 2 } }
        volume()
        põe(Switch(this).apply { text = "Vibrar o relógio junto com o som"; textSize = 17f; setTextColor(CLARO); isChecked = d.vibrar; minHeight = px(48); setOnCheckedChangeListener { _, v -> d.vibrar = v } })
        botao("Testar som e relógio", false) { pedir(); ligar(Noite.TESTE) }
        if (!getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)) {
            texto("O Android pode fechar o app durante a noite.", 14f, FRACO, 18)
            botao("Permitir que rode a noite toda", false, 6) { runCatching { startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))) } }
        }
        noites()
    }
    private fun volume() {
        texto("Volume do sinal", topo = 22)
        texto("Deixe tão baixo que você quase não ouça com a cabeça no travesseiro.", 14f, FRACO, 2)
        põe(SeekBar(this).apply {
            max = 100; progress = (ln(d.volume / .002) / ln(250.0) * 100).toInt().coerceIn(0, 100); contentDescription = "Volume do sinal"; minimumHeight = px(48)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(b: SeekBar?, p: Int, u: Boolean) { if (u) d.volume = .002 * 250.0.pow(p / 100.0) }
                override fun onStartTrackingTouch(b: SeekBar?) = Unit
                override fun onStopTrackingTouch(b: SeekBar?) = Unit
            })
        })
    }
    private fun comecar() {
        if (d.recentes() >= 4) AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle("Descanse hoje?").setMessage("Você já fez ${d.recentes()} noites em 7 dias. Noites sem sinal protegem o seu sono.")
            .setPositiveButton("Descansar", null).setNegativeButton("Começar mesmo assim") { _, _ -> ligar(null) }.show()
        else ligar(null)
    }
    private fun ligar(acao: String?) { startForegroundService(Intent(this, Noite::class.java).setAction(acao ?: "noite")); mao.postDelayed(::inicio, 400) }

    private fun teste() {
        nova(); titulo("Teste")
        texto("1. O sinal toca a cada 9 segundos. Ajuste o volume com a cabeça no travesseiro.")
        volume()
        texto("2. No relógio, abra o Limiar e toque em Começar.")
        texto("3. Em até um minuto, o batimento aparece aqui.")
        estado = texto(situacao(), 20f, OURO, 24)
        botao("Terminar") { stopService(Intent(this, Noite::class.java)); mao.postDelayed(::inicio, 400) }
    }
    private fun andamento() {
        nova(); col.gravity = Gravity.CENTER_VERTICAL
        if (Noite.fase == Noite.Fase.TREINO) texto("Feche os olhos.\nA tela pode apagar.", 26f, Color.rgb(150, 105, 55))
        estado = texto(situacao(), 16f, Color.rgb(130, 105, 80), 18)
        botao(if (Noite.fase == Noite.Fase.TREINO) "Parar" else "Acordei. Quero contar", false, 40) {
            val contar = Noite.fase == Noite.Fase.SONO; stopService(Intent(this, Noite::class.java))
            mao.postDelayed({ val u = d.noites().firstOrNull(); if (contar && u != null) relato(u) else inicio() }, 500)
        }
    }
    private fun situacao(): String {
        val e = Noite.ultima
        return when {
            Noite.relogioOk() && e != null -> "Relógio conectado. " + (e.batimento?.let { "${it.toInt()} batimentos por minuto. " } ?: "Sem batimento: ajuste a pulseira. ") + "Bateria ${e.bateria}%."
            Noite.fase == Noite.Fase.TESTE -> "Esperando o relógio."
            else -> "Relógio ainda não conectado. Abra o Limiar nele e toque em Começar. Sem ele, os sinais tocam a partir de 6 horas."
        }
    }

    // ---- relato ----
    fun relato(id: Long) {
        nova(); titulo("O que você viveu?")
        texto("Fique parado, de olhos fechados, e conte em voz alta.")
        lateinit var b: Button
        b = botao(if (d.audio(id).exists()) "Gravar de novo" else "Gravar minha voz") {
            if (gravador == null) { if (gravar(id)) b.text = "Parar de gravar" } else { pararAudio(); b.text = "Gravado. Gravar de novo" }
        }
        val velho = d.ler(id)?.optJSONObject("relato"); val marcas = velho?.optJSONArray("marcas").lista().toMutableSet()
        texto("Marque o que aconteceu", topo = 22)
        for ((k, v) in Diario.MARCAS) põe(CheckBox(this).apply { text = v; textSize = 17f; setTextColor(CLARO); minHeight = px(48); isChecked = k in marcas; setOnCheckedChangeListener { _, s -> if (s) marcas += k else marcas -= k } }, 0)
        val t = EditText(this).apply { hint = "Escreva aqui, ou dite pelo microfone do teclado"; setHintTextColor(FRACO); setTextColor(CLARO); textSize = 17f; minLines = 3; gravity = Gravity.TOP; setText(velho?.optString("texto").orEmpty()) }; põe(t, 14)
        botao("Guardar") {
            pararAudio()
            val p = d.relatar(id, JSONObject().put("marcas", JSONArray(marcas.toList())).put("texto", t.text.toString().trim()))
            if (p) pausa() else detalhe(id)
        }
    }
    private fun gravar(id: Long): Boolean {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) { requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 2); return false }
        @Suppress("DEPRECATION") val g = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else MediaRecorder()
        return runCatching {
            g.setAudioSource(MediaRecorder.AudioSource.MIC); g.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4); g.setAudioEncoder(MediaRecorder.AudioEncoder.AAC); g.setAudioEncodingBitRate(64000); g.setAudioSamplingRate(44100)
            g.setOutputFile(d.audio(id)); g.prepare(); g.start(); gravador = g
        }.onFailure { g.release(); Toast.makeText(this, "Não consegui usar o microfone.", Toast.LENGTH_LONG).show() }.isSuccess
    }
    private fun pararAudio() { gravador?.let { runCatching { it.stop() }; it.release() }; gravador = null; tocador?.release(); tocador = null }

    // ---- noites ----
    private fun noites() {
        val n = d.noites(); if (n.isEmpty()) return
        texto("Suas noites", 22f, OURO, 30)
        val r = n.mapNotNull { d.ler(it)?.optJSONObject("relato") }.map { it.optJSONArray("marcas").lista() }
        texto("${n.size} ${if (n.size == 1) "noite" else "noites"}. Percebeu que era sonho em ${r.count { "lucido" in it }}. Sentiu sair do corpo em ${r.count { "saida" in it }}.", 15f, FRACO, 4)
        for (id in n.take(14)) botao("${d.data(id)}: ${d.ler(id)?.optInt("toques") ?: 0} sinais", false, 8) { detalhe(id) }
        botao("Copiar para conversar", false, 18) { getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Limiar", d.resumo())); Toast.makeText(this, "Copiado.", Toast.LENGTH_SHORT).show() }
    }
    fun detalhe(id: Long) {
        nova(); val j = d.ler(id) ?: return inicio(); titulo(d.data(id))
        val linha = j.optJSONArray("linha") ?: JSONArray()
        texto("${j.optString("foco")}. ${j.optString("lugar").ifEmpty { "Sem lugar" }}. ${j.optInt("toques")} sinais. Você se mexeu logo depois de ${j.optInt("despertares")}.")
        if (j.optInt("falhas") > 0) texto("O áudio falhou ${j.optInt("falhas")} vezes. Faça o teste de som antes da próxima noite.")
        if (linha.length() > 1) {
            põe(Grafico(this, linha), 16, px(190))
            texto(if (j.optInt("comRelogio") > 0) "Linha: chance estimada de REM, a fase com mais sonhos. Pontos: sinais tocados. É uma estimativa." else "Noite sem relógio. Pontos: sinais tocados.", 14f, FRACO, 6)
        }
        j.optJSONObject("relato")?.let { r -> r.optJSONArray("marcas").lista().forEach { texto(Diario.MARCAS[it] ?: it) }; if (r.optString("texto").isNotEmpty()) texto(r.optString("texto")) }
        if (d.audio(id).exists()) botao("Ouvir meu relato", false) { pararAudio(); tocador = runCatching { MediaPlayer().apply { setDataSource(d.audio(id).path); prepare(); start() } }.getOrNull() }
        botao("Mudar o relato", false) { relato(id) }
        botao("Voltar") { inicio() }
    }
    private fun pedir() {
        val q = mutableListOf(Manifest.permission.RECORD_AUDIO); if (Build.VERSION.SDK_INT >= 33) q += Manifest.permission.POST_NOTIFICATIONS
        q.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }.takeIf { it.isNotEmpty() }?.let { requestPermissions(it.toTypedArray(), 1) }
    }
    companion object { val OURO = Color.rgb(224, 160, 80); val CLARO = Color.rgb(242, 226, 205); val FRACO = Color.rgb(168, 145, 120) }
}

/** Chance de REM ao longo da noite e os sinais tocados. */
class Grafico(c: Context, private val linha: JSONArray) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val u = resources.displayMetrics.density
    override fun onDraw(k: Canvas) {
        val fim = maxOf(120, linha.getJSONArray(linha.length() - 1).getInt(0)).toFloat(); val base = height - 26 * u; val topo = 12 * u
        fun x(e: Int) = 6 * u + (width - 12 * u) * e / fim
        fun y(v: Double) = (base - (base - topo) * v).toFloat()
        p.color = Color.rgb(60, 46, 34); p.strokeWidth = u; p.style = Paint.Style.STROKE; k.drawLine(6 * u, base, width - 6 * u, base, p)
        p.style = Paint.Style.FILL; p.color = Tela.FRACO; p.textSize = 12 * u; p.textAlign = Paint.Align.CENTER
        for (h in 1..(fim / 120).toInt()) if (h * 120 < fim - 20) k.drawText("$h h", x(h * 120), height - 8 * u, p)
        val c = Path(); var solto = true
        for (i in 0 until linha.length()) { val a = linha.getJSONArray(i); val v = a.getDouble(1); if (v < 0) { solto = true; continue }; if (solto) c.moveTo(x(a.getInt(0)), y(v)) else c.lineTo(x(a.getInt(0)), y(v)); solto = false }
        p.style = Paint.Style.STROKE; p.strokeWidth = 2 * u; p.color = Tela.OURO; k.drawPath(c, p)
        p.style = Paint.Style.FILL; p.color = Color.rgb(170, 150, 230)
        for (i in 0 until linha.length()) { val a = linha.getJSONArray(i); if (a.getDouble(4) > 0) k.drawCircle(x(a.getInt(0)), base - 4 * u, 2.4f * u, p) }
        contentDescription = "Gráfico da noite, com a chance estimada de REM e os sinais tocados"
    }
}
