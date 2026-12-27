package app.limiar

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.hardware.*
import android.os.*
import com.google.android.gms.wearable.*

/** Lê movimento e batimento a noite toda e manda ao celular a chance de REM a cada 30 s. */
class Vigia : Service(), SensorEventListener, MessageClient.OnMessageReceivedListener {
    companion object { @Volatile var ultima: Epoca? = null; @Volatile var ativo = false; @Volatile var entregue = false }

    private val linha = HandlerThread("vigia").apply { start() }
    private val mao = Handler(linha.looper)
    private val coletor = Coletor()
    private val detector = DetectorRem()
    private val sensores by lazy { getSystemService(SensorManager::class.java) }
    private var trava: PowerManager.WakeLock? = null
    private var n = 0
    private var inicio = 0L
    private var surdoAte = 0L

    override fun onBind(i: Intent?) = null
    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        Idioma.escolha = getSharedPreferences("limiar", 0).getInt("idioma", 0)
        if (ativo) return START_NOT_STICKY
        val c = "vigia"
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(c, tr("Noite", "Night"), NotificationManager.IMPORTANCE_LOW))
        val abre = PendingIntent.getActivity(this, 0, Intent(this, TelaRelogio::class.java), PendingIntent.FLAG_IMMUTABLE)
        val aviso = Notification.Builder(this, c).setSmallIcon(R.drawable.icone).setContentTitle("Limiar").setContentText(tr("Acompanhando o sono", "Tracking your sleep")).setContentIntent(abre).setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, aviso, ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH) else startForeground(1, aviso)
        ativo = true
        trava = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "limiar:noite").apply { acquire(11 * 3600_000L) }
        sensores.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { sensores.registerListener(this, it, 40_000, mao) }
        sensores.getDefaultSensor(Sensor.TYPE_HEART_RATE)?.let { sensores.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL, mao) }
        Wearable.getMessageClient(this).addListener(this)
        inicio = SystemClock.elapsedRealtime(); mao.postDelayed(::epoca, 30_000)
        return START_NOT_STICKY
    }
    override fun onSensorChanged(e: SensorEvent) {
        if (e.sensor.type == Sensor.TYPE_HEART_RATE) { if (e.accuracy != SensorManager.SENSOR_STATUS_NO_CONTACT && e.accuracy != SensorManager.SENSOR_STATUS_UNRELIABLE) coletor.batimento(e.values[0].toDouble()) }
        else if (SystemClock.elapsedRealtime() >= surdoAte) { val g = SensorManager.GRAVITY_EARTH.toDouble(); coletor.aceleracao(e.timestamp / 1_000_000, e.values[0] / g, e.values[1] / g, e.values[2] / g) }
    }
    override fun onAccuracyChanged(s: Sensor?, a: Int) = Unit

    private fun epoca() {
        val (a, b) = coletor.fechar()
        val e = Epoca(++n, a, b, detector.epoca(a, b), getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY))
        ultima = e
        Wearable.getNodeClient(this).connectedNodes.addOnSuccessListener { nos ->
            if (nos.isEmpty()) entregue = false
            nos.forEach { Wearable.getMessageClient(this).sendMessage(it.id, Recado.EPOCA, e.texto().toByteArray()).addOnCompleteListener { r -> entregue = r.isSuccessful } }
        }
        if (n >= 1320) { stopSelf(); return }
        mao.postDelayed(::epoca, maxOf(1L, inicio + (n + 1) * 30_000L - SystemClock.elapsedRealtime()))
    }
    override fun onMessageReceived(m: MessageEvent) {
        when (m.path) {
            Recado.ACORDA -> acorda(String(m.data).toIntOrNull() ?: 1)
            Recado.TOQUE -> { surdoAte = SystemClock.elapsedRealtime() + 2000; getSystemService(Vibrator::class.java).vibrate(VibrationEffect.createWaveform(longArrayOf(0, 90, 520, 90, 520, 90), intArrayOf(0, 45, 0, 60, 0, 75), -1)) }
            Recado.FIM -> stopSelf()
        }
    }
    /** Pulsos longos e suaves. Tipo alarme, para o modo dormir não bloquear. A própria vibração não conta como movimento. */
    @Suppress("DEPRECATION") internal fun acorda(forca: Int) {
        surdoAte = SystemClock.elapsedRealtime() + 5000; val f = listOf(80, 150, 255)[forca.coerceIn(1, 3) - 1]
        getSystemService(Vibrator::class.java).vibrate(VibrationEffect.createWaveform(longArrayOf(0, 500, 500, 500, 500, 700), intArrayOf(0, f, 0, f, 0, f), -1), android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_ALARM).build())
    }
    override fun onDestroy() {
        ativo = false; ultima = null; entregue = false
        sensores.unregisterListener(this); Wearable.getMessageClient(this).removeListener(this)
        mao.removeCallbacksAndMessages(null); linha.quitSafely(); trava?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }
}
