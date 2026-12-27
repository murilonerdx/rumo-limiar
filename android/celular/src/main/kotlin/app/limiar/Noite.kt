package app.limiar

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.hardware.*
import android.media.*
import android.os.*
import android.speech.tts.TextToSpeech
import com.google.android.gms.wearable.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/** Conduz a noite: treino falado, espera, sinais durante o REM. Funciona com a tela apagada. */
class Noite : Service(), SensorEventListener, MessageClient.OnMessageReceivedListener {
    enum class Fase { NADA, TREINO, SONO, TESTE }
    companion object {
        const val TESTE = "teste"
        @Volatile var fase = Fase.NADA
        @Volatile var ultima: Epoca? = null
        @Volatile private var chegou = 0L
        @Volatile var toques = 0
        fun relogioOk() = ultima != null && SystemClock.elapsedRealtime() - chegou < 100_000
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
    private var volumeAntes = -1
    private var id = 0L
    private var inicioSono = 0L
    private var proxima = 0L
    private var surdoAte = 0L
    private var falhas = 0
    private lateinit var maestro: Maestro
    private var j = JSONObject()
    private val linhaDoTempo = JSONArray()

    override fun onBind(i: Intent?) = null
    override fun onStartCommand(i: Intent?, f: Int, n: Int): Int {
        if (fase != Fase.NADA) return START_STICKY
        val teste = i?.action == TESTE
        val retoma = i == null && diario.ativa > 0
        if (i == null && !retoma) { stopSelf(); return START_NOT_STICKY }
        fase = if (teste) Fase.TESTE else if (retoma) Fase.SONO else Fase.TREINO
        toques = 0; frente()
        trava = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "limiar:noite").apply { acquire(12 * 3600_000L) }
        // Fixa o volume de mídia para o nível escolhido valer a noite toda. Devolve ao terminar.
        volumeAntes = som.getStreamVolume(AudioManager.STREAM_MUSIC)
        runCatching { som.setStreamVolume(AudioManager.STREAM_MUSIC, (som.getStreamMaxVolume(AudioManager.STREAM_MUSIC) * .6).toInt(), 0) }
        voz = TextToSpeech(this) { r -> if (r == TextToSpeech.SUCCESS) { voz?.language = Locale("pt", "BR"); voz?.setSpeechRate(.82f); voz?.setPitch(.95f); voz?.setAudioAttributes(ATR); vozPronta = true } }
        Wearable.getMessageClient(this).addListener(this)
        maestro = Maestro(diario.volume, (diario.volume * 4).coerceAtMost(.8))
        when {
            teste -> testar()
            retoma -> { id = diario.ativa; j = diario.ler(id) ?: JSONObject(); toques = j.optInt("toques"); val passou = System.currentTimeMillis() - id - j.optLong("treinoMs"); inicioSono = SystemClock.elapsedRealtime() - passou; vigiar() }
            else -> treinar()
        }
        return if (teste) START_NOT_STICKY else START_STICKY
    }
    private fun frente() {
        val c = "noite"
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(c, "Noite", NotificationManager.IMPORTANCE_LOW))
        val abre = PendingIntent.getActivity(this, 0, Intent(this, Tela::class.java), PendingIntent.FLAG_IMMUTABLE)
        val a = Notification.Builder(this, c).setSmallIcon(R.drawable.icone).setContentTitle("Limiar").setContentText("Noite em andamento. Toque para parar ou contar.").setContentIntent(abre).setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(1, a, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK) else startForeground(1, a)
    }

    // ---- som ----
    private val ATR = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    private fun tocar(v: Double) {
        surdoAte = SystemClock.elapsedRealtime() + 4000 // o próprio som não pode contar como movimento
        val p = Sinal.pcm
        // Uma falha de áudio não pode derrubar a noite: tenta de novo no próximo sinal.
        runCatching {
            trilha?.release(); trilha = null
            trilha = AudioTrack.Builder().setAudioAttributes(ATR)
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(Sinal.TAXA).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(p.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build().apply { write(p, 0, p.size); setVolume(v.toFloat()); play() }
        }.onFailure { falhas++ }
    }
    private fun falar(s: String, v: Double) { if (vozPronta) voz?.speak(s, TextToSpeech.QUEUE_ADD, Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, v.toFloat()) }, "f") }

    // ---- treino ----
    private fun treinar() {
        id = System.currentTimeMillis(); val lugar = diario.lugarDaNoite(); val completo = diario.noites().size < 2
        val r = Roteiro.montar(diario.foco, lugar, completo); val total = Roteiro.duracao(r)
        diario.ativa = id
        j.put("inicio", id).put("foco", diario.foco.nome).put("lugar", lugar?.nome ?: "").put("treinoMs", total * 1000L).put("volume", diario.volume); diario.gravar(id, j)
        val t0 = SystemClock.elapsedRealtime()
        for (m in r) mao.postAtTime({ if (m.texto == null) tocar(maxOf(diario.volume, .12 * m.volume)) else falar(m.texto!!, .7 * m.volume) }, SystemClock.uptimeMillis() + m.t * 1000L)
        mao.postDelayed({ inicioSono = t0 + total * 1000L; vigiar() }, total * 1000L)
    }

    // ---- sono ----
    private fun vigiar() {
        fase = Fase.SONO; voz?.stop()
        getSystemService(SensorManager::class.java).let { s -> s.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { s.registerListener(this, it, 40_000, mao) } }
        proxima = SystemClock.elapsedRealtime() + 30_000; mao.postDelayed(::epoca, 30_000)
    }
    private fun epoca() {
        val h = (SystemClock.elapsedRealtime() - inicioSono) / 3_600_000.0
        val (colchao, _) = coletor.fechar()
        val e = ultima.takeIf { relogioOk() }
        val v = maestro.passo(h, Leitura(e?.atividade ?: colchao, e?.rem))
        if (v != null) { tocar(v); toques++; if (diario.vibrar) manda(Recado.TOQUE) }
        linhaDoTempo.put(JSONArray().put((h * 120).toInt()).put(e?.rem ?: -1.0).put(e?.atividade ?: colchao).put(e?.batimento ?: -1.0).put(v ?: 0.0))
        if (linhaDoTempo.length() % 10 == 0) salvar()
        if (h > 10.5) { stopSelf(); return }
        proxima += 30_000; mao.postDelayed(::epoca, maxOf(1L, proxima - SystemClock.elapsedRealtime()))
    }
    private fun salvar() {
        val k = diario.ler(id) ?: j; val velha = k.optJSONArray("linha") ?: JSONArray(); val ja = if (velha.length() > 0) velha.getJSONArray(velha.length() - 1).getInt(0) else -1
        for (x in 0 until linhaDoTempo.length()) if (linhaDoTempo.getJSONArray(x).getInt(0) > ja) velha.put(linhaDoTempo.getJSONArray(x))
        k.put("linha", velha).put("toques", toques).put("despertares", maestro.despertares).put("falhas", falhas)
            .put("comRelogio", (0 until velha.length()).count { velha.getJSONArray(it).getDouble(1) >= 0 }); diario.gravar(id, k)
    }

    // ---- teste rápido ----
    private fun testar() {
        mao.postDelayed({ falar("Teste. Ouça o sinal no volume da noite.", .6) }, 2500)
        mao.postDelayed(::repetir, 7500)
        mao.postDelayed({ stopSelf() }, 180_000)
    }

    private fun repetir() { tocar(diario.volume); manda(Recado.TOQUE); mao.postDelayed(::repetir, 9000) }

    override fun onMessageReceived(m: MessageEvent) { if (m.path == Recado.EPOCA) Epoca.ler(String(m.data))?.let(::recebe) }
    private fun manda(p: String) = Wearable.getNodeClient(this).connectedNodes.addOnSuccessListener { it.forEach { n -> Wearable.getMessageClient(this).sendMessage(n.id, p, ByteArray(0)) } }
    override fun onSensorChanged(e: SensorEvent) { if (SystemClock.elapsedRealtime() < surdoAte) return; val g = SensorManager.GRAVITY_EARTH.toDouble(); coletor.aceleracao(e.timestamp / 1_000_000, e.values[0] / g, e.values[1] / g, e.values[2] / g) }
    override fun onAccuracyChanged(s: Sensor?, a: Int) = Unit

    override fun onDestroy() {
        val era = fase
        mao.removeCallbacksAndMessages(null)
        if (era == Fase.SONO) salvar()
        if (era == Fase.TREINO) diario.arquivo(id).delete() // parou antes de dormir: não conta como noite
        if (era == Fase.SONO || era == Fase.TREINO) { diario.ativa = 0; manda(Recado.FIM) }
        fase = Fase.NADA; ultima = null
        getSystemService(SensorManager::class.java).unregisterListener(this); Wearable.getMessageClient(this).removeListener(this)
        voz?.shutdown(); trilha?.release(); linha.quitSafely()
        if (volumeAntes >= 0) runCatching { som.setStreamVolume(AudioManager.STREAM_MUSIC, volumeAntes, 0) }
        trava?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }
}
