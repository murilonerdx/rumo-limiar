package app.limiar

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.*
import android.media.*
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.*
import android.speech.tts.TextToSpeech
import android.view.KeyEvent
import com.google.android.gms.wearable.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/** Conduz a noite: treino falado, espera, sinais durante o REM. Funciona com a tela apagada. */
class Noite : Service(), SensorEventListener, MessageClient.OnMessageReceivedListener {
    enum class Momento { NADA, TREINO, SONO, TESTE }
    enum class Etapa { DORMINDO, CHAMANDO, DESPERTO }
    companion object {
        const val TESTE = "teste"
        const val ACORDEI = "acordei"
        @Volatile var fase = Momento.NADA
        @Volatile var ultima: Epoca? = null
        @Volatile private var chegou = 0L
        @Volatile var toques = 0
        /** Dentro do sono: dormindo, sendo chamado ou no treino da madrugada. */
        @Volatile var etapa = Etapa.DORMINDO
        @Volatile var modo = Modo.SINAIS
        @Volatile var canal = Canal.SOM
        /** Último toque recebido do fone, para a tela de teste. */
        @Volatile var toqueFone = ""
        fun relogioOk() = ultima != null && SystemClock.elapsedRealtime() - chegou < 100_000
        /** Trocável nos testes. */
        internal var abreMascara: (Context, String) -> Luzes = { c, e -> Mascara(c, e) }
        fun recebe(e: Epoca) { ultima = e; chegou = SystemClock.elapsedRealtime() }
    }

    private val linha = HandlerThread("noite").apply { start() }
    private val mao = Handler(linha.looper)
    private val diario by lazy { Diario(this) }
    private val som by lazy { getSystemService(AudioManager::class.java) }
    private val coletor = Coletor()
    private var trava: PowerManager.WakeLock? = null
    private var voz: TextToSpeech? = null
    private var vozPronta = false
    private var trilha: AudioTrack? = null
    private var fundo: AudioTrack? = null
    private var sessao: MediaSession? = null
    private var gravador: MediaRecorder? = null
    private val volumesAntes = HashMap<String, Int>()
    private var saida = Saida(false, "Celular")
    private var id = 0L
    private var inicioSono = 0L
    private var proxima = 0L
    private var surdoAte = 0L
    private var falhas = 0
    private var tinhaRelogio = false
    /** Fica vazio antes de a madrugada acontecer: até lá, nenhum sinal toca. */
    private var maestro: Maestro? = null
    private var despertador: Despertador? = null
    private var detector: DetectorRem? = null
    private var tentativa = 0
    private val filaMadrugada = Any()
    private var j = JSONObject()
    private lateinit var conf: Config
    private var mono = Sinal.pcm
    private var estereo = Sinal.fone
    private var micLiberado = false
    private var mascara: Luzes? = null

    override fun onBind(i: Intent?) = null
    override fun onStartCommand(i: Intent?, f: Int, n: Int): Int {
        Idioma.escolha = diario.idioma
        if (fase != Momento.NADA) { if (i?.action == ACORDEI) mao.post { acordei() }; return START_STICKY }
        if (i?.action == ACORDEI) { stopSelf(); return START_NOT_STICKY }
        val teste = i?.action == TESTE
        val retoma = i == null && diario.ativa > 0
        if (i == null && !retoma) { stopSelf(); return START_NOT_STICKY }
        fase = if (teste) Momento.TESTE else if (retoma) Momento.SONO else Momento.TREINO
        toques = 0; toqueFone = ""; etapa = Etapa.DORMINDO; conf = if (retoma) diario.configDa(diario.ativa) else if (teste) diario.config(false) else diario.config(true); modo = conf.modo; canal = conf.canal; frente(!retoma)
        if (conf.som != Som.PADRAO) { mono = Sinal.mono(conf.som, diario.voz()); estereo = Sinal.estereo(mono, conf.som != Som.VOZ) }
        trava = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "limiar:noite").apply { acquire(12 * 3600_000L) }
        voz = TextToSpeech(this) { r -> if (r == TextToSpeech.SUCCESS) { voz?.language = Idioma.local; voz?.setSpeechRate(diario.vozRitmo); voz?.setPitch(diario.vozTom); voz?.setAudioAttributes(ATR); vozPronta = true } }
        Wearable.getMessageClient(this).addListener(this)
        if (diario.mascara.isNotEmpty() && (teste || conf.canal != Canal.SOM)) mascara = runCatching { abreMascara(this, diario.mascara) }.getOrNull()
        when {
            teste -> { olharSaida(); testar() }
            retoma -> { id = diario.ativa; j = diario.ler(id) ?: JSONObject().put("inicio", id); toques = j.optInt("toques"); falhas = j.optInt("falhas"); olharSaida(); inicioSono = SystemClock.elapsedRealtime() - (System.currentTimeMillis() - id - j.optLong("treinoMs")); vigiar() }
            else -> treinar()
        }
        som.registerAudioDeviceCallback(aparelhos, mao)
        if (diario.toquesNoFone) ouvirToques()
        return if (teste) START_NOT_STICKY else START_STICKY
    }
    private fun frente(daTela: Boolean) {
        val c = "noite"
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(c, tr("Noite", "Night"), NotificationManager.IMPORTANCE_LOW))
        val abre = PendingIntent.getActivity(this, 0, Intent(this, Tela::class.java), PendingIntent.FLAG_IMMUTABLE)
        val a = Notification.Builder(this, c).setSmallIcon(R.drawable.icone).setContentTitle("Limiar").setContentText(tr("Noite em andamento. Toque para parar ou contar.", "Night in progress. Tap to stop or report.")).setContentIntent(abre).setOngoing(true).build()
        // O microfone só pode ser usado de madrugada se a noite começou pela tela do app.
        micLiberado = daTela && checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (Build.VERSION.SDK_INT >= 30) startForeground(1, a, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK or if (micLiberado) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0) else startForeground(1, a)
    }

    // ---- som ----
    private val ATR = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    private val aparelhos = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(d: Array<out AudioDeviceInfo>?) = olharSaida()
        override fun onAudioDevicesRemoved(d: Array<out AudioDeviceInfo>?) = olharSaida()
    }
    /** Fixa o volume de mídia de cada saída, para o nível escolhido valer a noite toda. Devolve ao terminar. */
    private fun olharSaida() {
        val nova = Saida.atual(this); val mudou = nova.fone != saida.fone; saida = nova
        if (volumesAntes[nova.nome] == null) volumesAntes[nova.nome] = som.getStreamVolume(AudioManager.STREAM_MUSIC)
        runCatching { som.setStreamVolume(AudioManager.STREAM_MUSIC, (som.getStreamMaxVolume(AudioManager.STREAM_MUSIC) * if (nova.fone) .4 else .6).toInt(), 0) }
        if (mudou && id > 0) marcar(if (nova.fone) "foneEntrou" else "foneSaiu")
        if (!nova.fone) { runCatching { fundo?.release() }; fundo = null }
        if (id > 0 && nova.fone) j.put("fone", true).put("saida", nova.nome)
    }
    private fun faixa(p: ShortArray, taxa: Int, canais: Int) = AudioTrack.Builder().setAudioAttributes(ATR)
        .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(taxa).setChannelMask(if (canais == 2) AudioFormat.CHANNEL_OUT_STEREO else AudioFormat.CHANNEL_OUT_MONO).build())
        .setBufferSizeInBytes(p.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build().apply { write(p, 0, p.size) }
    /** A luz acompanha o som: 3 ondas lentas. Devolve true se a máscara recebeu o pedido. */
    private fun acender(forca: Double): Boolean {
        val m = mascara ?: return false
        if (conf.canal == Canal.SOM && fase != Momento.TESTE || conf.luzMuda && fase == Momento.SONO) return false
        val foi = runCatching { m.acende((diario.brilho * forca * 100).toInt().coerceIn(2, 100), 3) }.getOrDefault(false)
        if (foi && fase == Momento.SONO) j.put("luzes", j.optInt("luzes") + 1)
        return foi
    }
    /** Toca o sinal. Uma falha de áudio não pode derrubar a noite: tenta de novo no próximo. */
    private fun tocar(forca: Double, minimo: Double = 0.0) {
        // "Só luz" vale durante o sono. Se a máscara falhar, o som assume.
        if (acender(forca) && conf.canal == Canal.LUZ && fase == Momento.SONO && etapa == Etapa.DORMINDO) return
        surdoAte = SystemClock.elapsedRealtime() + 5000 // o próprio som não pode contar como movimento
        val v = maxOf(diario.volume(saida.fone) * forca, minimo).coerceAtMost(if (saida.fone) .4 else .8)
        runCatching { trilha?.release(); trilha = null; trilha = (if (saida.fone) faixa(estereo, Sinal.TAXA, 2) else faixa(mono, Sinal.TAXA, 1)).apply { setVolume(v.toFloat()); play() } }.onFailure { falhas++ }
    }
    private fun falar(s: String, v: Double) { if (vozPronta) voz?.speak(s, TextToSpeech.QUEUE_ADD, Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, v.toFloat()) }, "f") }

    // ---- toques no fone ----
    private fun ouvirToques() {
        sessao = MediaSession(this, "Limiar").apply {
            setMetadata(MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, "Limiar").build())
            setPlaybackState(PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS).setState(PlaybackState.STATE_PLAYING, 0, 1f).build())
            setCallback(object : MediaSession.Callback() {
                override fun onMediaButtonEvent(i: Intent): Boolean {
                    @Suppress("DEPRECATION") val e = i.getParcelableExtra<KeyEvent>(Intent.EXTRA_KEY_EVENT) ?: return false
                    if (e.action != KeyEvent.ACTION_DOWN || e.repeatCount > 0) return true
                    toqueDoFone(e.keyCode); return true
                }
            }, mao); isActive = true
        }
    }
    /** 1 toque: acordei. 2 toques: tive lucidez. 3 toques: gravar uma nota. */
    internal fun toqueDoFone(tecla: Int) {
        val t = when (tecla) { KeyEvent.KEYCODE_MEDIA_NEXT -> 2; KeyEvent.KEYCODE_MEDIA_PREVIOUS -> 3; KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.KEYCODE_MEDIA_PAUSE, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_HEADSETHOOK -> 1; else -> return }
        toqueFone = tr("$t ${if (t == 1) "toque" else "toques"}", "$t ${if (t == 1) "tap" else "taps"}")
        if (fase != Momento.SONO) return
        when (t) { 1 -> acordei(); 2 -> { marcar("lucido"); maestro?.silenciar(15); falar(tr("Marcado.", "Marked."), .12) }; 3 -> nota() }
    }
    /** Um toque no fone, o botão do relógio ou o do celular. O efeito depende do momento. */
    private fun acordei() {
        if (fase != Momento.SONO) return
        runCatching { mascara?.apaga() }
        when {
            etapa == Etapa.CHAMANDO -> reagiu()
            etapa == Etapa.DESPERTO -> if (gravador != null) fimDaNota() else if (modo == Modo.MADRUGADA) voltar()
            // Acordou sozinho perto da hora: aproveita e treina agora.
            modo == Modo.MADRUGADA && !j.has("voltouH") && horas() >= 4.5 -> { marcar("acordei"); reagiu() }
            else -> { marcar("acordei"); maestro?.silenciar(15) }
        }
    }
    private fun nota() {
        if (gravador != null) { fimDaNota(); return }
        maestro?.silenciar(20)
        if (!micLiberado) { falar(tr("Sem acesso ao microfone.", "No access to the microphone."), .15); return }
        falar(tr("Pode contar.", "Go ahead."), .15); gravar(1800, 120)
    }
    private fun gravar(esperaMs: Long, segundos: Int) {
        if (!micLiberado) return
        mao.postDelayed({
            if (gravador != null || fase != Momento.SONO) return@postDelayed
            @Suppress("DEPRECATION") val g = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else MediaRecorder()
            val agora = System.currentTimeMillis()
            runCatching { g.setAudioSource(MediaRecorder.AudioSource.MIC); g.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4); g.setAudioEncoder(MediaRecorder.AudioEncoder.AAC); g.setAudioEncodingBitRate(64000); g.setAudioSamplingRate(44100); g.setOutputFile(diario.audio(id, "-$agora")); g.prepare(); g.start(); gravador = g; marcar("nota", agora); mao.postDelayed(fimNota, segundos * 1000L) }
                .onFailure { g.release(); falar(tr("Não consegui gravar.", "I could not record."), .15) }
        }, filaMadrugada, esperaMs)
    }
    private val fimNota = Runnable { fimDaNota() }
    private fun fimDaNota() { mao.removeCallbacks(fimNota); gravador?.let { g -> runCatching { g.stop() }; g.release(); falar(tr("Guardado.", "Saved."), .12) }; gravador = null }
    private fun marcar(tipo: String, t: Long = System.currentTimeMillis()) { val a = j.optJSONArray("marcas") ?: JSONArray().also { j.put("marcas", it) }; a.put(JSONObject().put("t", t).put("tipo", tipo)); salvar() }

    // ---- treino ----
    private fun treinar() {
        id = System.currentTimeMillis(); val lugar = diario.lugarDaNoite(); val completo = if (modo == Modo.COCHILO) false else when (diario.treino) { 1 -> true; 2 -> false; else -> diario.noites().size < 2 }
        val r = Roteiro.montar(diario.foco, lugar, completo, diario.pessoal); val total = Roteiro.duracao(r)
        diario.ativa = id; saida = Saida.atual(this)
        j.put("inicio", id).put("modo", modo.name).put("foco", diario.foco.id).put("lugar", lugar?.chave ?: "").put("treinoMs", total * 1000L).put("fone", saida.fone).put("saida", saida.nome).put("rigor", diario.rigor.id).put("inicioH", conf.inicioH).put("som", conf.som.name).put("corte", diario.corte() ?: diario.rigor.cedo); if (conf.mudo) j.put("mudo", true); if (conf.canal != Canal.SOM) j.put("canal", conf.canal.name); if (conf.luzMuda) j.put("luzMuda", true); conf.teste?.let { j.put("teste", it.first).put("lado", it.second) }; olharSaida(); salvar()
        val t0 = SystemClock.elapsedRealtime()
        for (m in r) mao.postDelayed({ if (m.texto == null) tocar(1.0, (if (saida.fone) .05 else .12) * m.volume) else falar(m.texto!!, (if (saida.fone) .4 else .7) * m.volume) }, m.t * 1000L)
        if (saida.fone && diario.fundo) {
            runCatching { val p = if (diario.binaural) Binaural.pcm else Balanco.pcm; fundo = faixa(p, Balanco.TAXA, 2).apply { setLoopPoints(0, p.size / 2, -1); setVolume(0f); play() } }.onFailure { fundo = null }
            // Entra em 20 s, depois só diminui até sumir antes do fim.
            for (s in 0..total step 2) mao.postDelayed({ runCatching { fundo?.setVolume((.10 * minOf(1.0, s / 20.0) * (1 - s / (total * .85)).coerceAtLeast(0.0)).toFloat()) } }, s * 1000L)
        }
        mao.postDelayed({ inicioSono = t0 + total * 1000L; vigiar() }, total * 1000L)
    }

    // ---- sono ----
    private fun vigiar() {
        fase = Momento.SONO; runCatching { fundo?.release() }; fundo = null; voz?.stop(); coletor.fechar(); tinhaRelogio = relogioOk()
        getSystemService(SensorManager::class.java).let { s -> s.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { s.registerListener(this, it, 40_000, mao) } }
        when (modo) {
            Modo.SINAIS -> maestro = Maestro(conf.inicioH.toDouble(), diario.rigor, estilo = diario.estilo(true))
            Modo.COCHILO -> { maestro = Maestro(1 / 6.0, diario.rigor, semRelogioH = 2 / 3.0, tardeH = 99.0, estilo = diario.estilo(false)); detector = DetectorRem(inicioH = 6.0); despertador = diario.cochiloMin.let { Despertador((it - 10) / 60.0, (it + 20) / 60.0) } }
            Modo.MADRUGADA -> if (j.has("voltouH")) maestroDepois(j.getDouble("voltouH")) else despertador = diario.janelaH.let { Despertador(it, it + 1.25) }
        }
        proxima = SystemClock.elapsedRealtime() + 30_000; mao.postDelayed(::epoca, 30_000)
    }
    private fun epoca() {
        val h = horas()
        val (colchao, _) = coletor.fechar()
        val e = ultima.takeIf { relogioOk() }
        if ((e != null) != tinhaRelogio) { tinhaRelogio = e != null; marcar(if (tinhaRelogio) "relogioVoltou" else "relogioSaiu") }
        val l = Leitura(e?.atividade ?: colchao, if (modo == Modo.COCHILO) e?.let { detector?.epoca(it.atividade, it.batimento) } else e?.rem)
        val v = if (etapa == Etapa.DORMINDO && !conf.mudo) maestro?.passo(h, l) else null
        if (etapa == Etapa.CHAMANDO && tentativa > 1 && l.atividade > .10) reagiu()
        else if (etapa == Etapa.DORMINDO && despertador?.passo(h, l) == true) { despertador = null; etapa = Etapa.CHAMANDO; tentativa = 0; marcar("chamou"); chamar() }
        if (v != null) { tocar(v); toques++; if (diario.vibrar) manda(Recado.TOQUE) }
        if (etapa == Etapa.DORMINDO && maestro?.acordouDoSonho(h, l) == true && diario.vozAoAcordar) { marcar("voz"); mao.postDelayed({ falar(VOLTAR.getValue(diario.foco), if (saida.fone) .1 else .2) }, 12_000) }
        val a = j.optJSONArray("linha") ?: JSONArray().also { j.put("linha", it) }
        if (e != null) j.put("comRelogio", j.optInt("comRelogio") + 1)
        a.put(JSONArray().put(Math.round(h * 120).toInt() - 1).put(l.rem ?: -1.0).put(l.atividade).put(e?.batimento ?: -1.0).put(v ?: 0.0))
        if (a.length() % 10 == 0) salvar()
        if (h > 10.5) { stopSelf(); return }
        proxima += 30_000; mao.postDelayed(::epoca, maxOf(1L, proxima - SystemClock.elapsedRealtime()))
    }
    private fun horas() = (SystemClock.elapsedRealtime() - inicioSono) / 3_600_000.0

    // ---- madrugada e fim do cochilo ----
    /** Chama a cada 20 s: primeiro só a vibração do relógio, depois também uma voz baixa, sempre no mesmo volume. */
    private fun chamar() {
        if (etapa != Etapa.CHAMANDO) return
        if (++tentativa > 12) { marcar("semResposta"); if (modo == Modo.COCHILO) stopSelf() else voltar(); return }
        manda(Recado.ACORDA, minOf(3, diario.aviso + (tentativa - 1) / 4).toString().toByteArray())
        if (tentativa > 2 || !relogioOk()) { surdoAte = SystemClock.elapsedRealtime() + 8000; falar(tr("Desperte devagar, sem se mexer. Dê um toque no fone ou no relógio.", "Wake up slowly, without moving. Tap your earbud or your watch once."), if (saida.fone) .2 else .35) }
        mao.postDelayed(::chamar, filaMadrugada, 20_000)
    }
    private fun reagiu() {
        mao.removeCallbacksAndMessages(filaMadrugada); despertador = null; etapa = Etapa.DESPERTO; marcar("desperto"); voz?.stop()
        val alto = if (saida.fone) .28 else .45
        if (modo == Modo.COCHILO) { falar(tr("O cochilo acabou. Fique parado e lembre do que sonhou. Depois, conte no Limiar.", "The nap is over. Stay still and recall what you dreamed. Then tell Limiar."), alto); mao.postDelayed({ stopSelf() }, 15_000); return }
        val r = Roteiro.madrugada(diario.foco, Lugar.todos.firstOrNull { it.chave == j.optString("lugar") }, diario.vigilia, micLiberado, diario.pessoal)
        for (m in r) mao.postDelayed({
            if (m.texto == null) tocar(1.0, (if (saida.fone) .03 else .08) * m.volume) else falar(m.texto!!, alto * m.volume)
            if (m.grava > 0) gravar(4500, m.grava)
        }, filaMadrugada, m.t * 1000L)
        mao.postDelayed(::voltar, filaMadrugada, (r.last().t + 30) * 1000L)
    }
    private fun voltar() {
        mao.removeCallbacksAndMessages(filaMadrugada); fimDaNota(); voz?.stop(); etapa = Etapa.DORMINDO; despertador = null
        val h = horas(); j.put("voltouH", h); maestroDepois(h); marcar("voltou")
    }
    /** Depois da madrugada, 15 min de silêncio para adormecer. Sem relógio, 30 min. */
    private fun maestroDepois(h: Double) { maestro = Maestro(h + .25, diario.rigor, semRelogioH = h + .5, estilo = diario.estilo(true)) }
    private val VOLTAR = mapOf(Foco.LUCIDO to tr("Fique parado. Lembre do sonho e volte para ele. Agora você sabe que é um sonho.", "Stay still. Recall the dream and go back into it. Now you know it is a dream."), Foco.PROJECAO to tr("Fique parado. Sem mexer o corpo, sinta que você rola para o lado e flutua.", "Stay still. Without moving your body, feel yourself roll to the side and float."))
    private fun salvar() { if (id > 0) diario.gravar(id, j.put("toques", toques).put("despertares", maestro?.despertares ?: 0).put("falhas", falhas)) }

    // ---- teste rápido ----
    private fun testar() { mao.postDelayed({ falar(tr("Teste. Ouça o sinal.", "Test. Listen to the cue."), .5) }, 2500); mao.postDelayed(::repetir, 6500); mao.postDelayed({ stopSelf() }, 300_000) }
    private fun repetir() { tocar(1.0); manda(Recado.TOQUE); mao.postDelayed(::repetir, 9000) }

    override fun onMessageReceived(m: MessageEvent) { when (m.path) { Recado.EPOCA -> Epoca.ler(String(m.data))?.let(::recebe); Recado.MARCA -> mao.post { acordei() } } }
    private fun manda(p: String, dados: ByteArray = ByteArray(0)) = Wearable.getNodeClient(this).connectedNodes.addOnSuccessListener { it.forEach { n -> Wearable.getMessageClient(this).sendMessage(n.id, p, dados) } }
    override fun onSensorChanged(e: SensorEvent) { if (SystemClock.elapsedRealtime() < surdoAte) return; val g = SensorManager.GRAVITY_EARTH.toDouble(); coletor.aceleracao(e.timestamp / 1_000_000, e.values[0] / g, e.values[1] / g, e.values[2] / g) }
    override fun onAccuracyChanged(s: Sensor?, a: Int) = Unit

    override fun onDestroy() {
        val era = fase
        som.unregisterAudioDeviceCallback(aparelhos)
        mao.removeCallbacksAndMessages(null); linha.quitSafely(); runCatching { linha.join(800) }
        gravador?.let { runCatching { it.stop() }; it.release() }
        mascara?.let { m -> runCatching { m.apaga(); m.fecha() } }; mascara = null
        if (era == Momento.SONO) { j.put("fim", System.currentTimeMillis()); salvar() }
        if (era == Momento.TREINO) diario.arquivo(id).delete() // parou antes de dormir: não conta como noite
        if (era == Momento.SONO || era == Momento.TREINO) diario.ativa = 0
        if (era != Momento.NADA) manda(Recado.FIM) // o relógio para junto, também depois do teste
        fase = Momento.NADA; etapa = Etapa.DORMINDO; ultima = null
        getSystemService(SensorManager::class.java).unregisterListener(this); Wearable.getMessageClient(this).removeListener(this)
        sessao?.release(); voz?.shutdown(); runCatching { trilha?.release(); fundo?.release() }
        volumesAntes[saida.nome]?.let { v -> runCatching { som.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0) } }
        trava?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }
}
