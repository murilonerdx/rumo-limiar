package app.rumo

import android.app.*
import android.content.*
import android.media.*
import android.os.*
import com.google.android.gms.wearable.*
import java.time.ZoneId

class Rumo : Application() {
    override fun onCreate() { super.onCreate(); val n = getSystemService(NotificationManager::class.java)
        n.createNotificationChannel(NotificationChannel("avisos", Edicao.AVISOS, NotificationManager.IMPORTANCE_HIGH)); if (!Edicao.ASTRAL) n.createNotificationChannel(NotificationChannel("guarda", "Proteção e trajeto ligados", NotificationManager.IMPORTANCE_LOW)) }
}
/** Marca um alarme de cada vez: ao tocar, mostra o aviso e marca o próximo. */
class Despertador : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { if (i.action == TOCA) { val t = i.getStringExtra("titulo") ?: return; c.getSystemService(NotificationManager::class.java).notify(t.hashCode(), Notification.Builder(c, "avisos").setSmallIcon(R.drawable.aviso).setContentTitle(t).setContentText(i.getStringExtra("texto")).setAutoCancel(true).setContentIntent(abre(c)).build()) } else if (i.action == Intent.ACTION_BOOT_COMPLETED || i.action == Intent.ACTION_MY_PACKAGE_REPLACED) Guarda.ajusta(c)
        marca(c) }
    companion object { private const val TOCA = "app.rumo.TOCA"
        fun abre(c: Context): PendingIntent = PendingIntent.getActivity(c, 0, Intent(c, Tela::class.java), PendingIntent.FLAG_IMMUTABLE)
        fun marca(c: Context) { val a = c.getSystemService(AlarmManager::class.java); val l = Loja(c); val i = Intent(c, Despertador::class.java).setAction(TOCA); fun pi(f: Int) = PendingIntent.getBroadcast(c, 1, i, f or PendingIntent.FLAG_IMMUTABLE)
            val x = Avisos.proximo(System.currentTimeMillis(), l.config(), l.ponto(), ZoneId.systemDefault()); if (x == null) { pi(PendingIntent.FLAG_NO_CREATE)?.let(a::cancel); return }
            i.putExtra("titulo", x.titulo).putExtra("texto", x.texto); val p = pi(PendingIntent.FLAG_UPDATE_CURRENT)
            if (Build.VERSION.SDK_INT < 31 || a.canScheduleExactAlarms()) a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, x.quando, p) else a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, x.quando, p) } }
}
/** Recebe o ponto batido no relógio e os botões de SOS e de tocar o celular. */
class Ouvinte : WearableListenerService() {
    override fun onDataChanged(e: DataEventBuffer) { e.filter { it.type == DataEvent.TYPE_CHANGED }.forEach { x -> DataMapItem.fromDataItem(x.dataItem).dataMap.getString("t")?.let { Loja(this).recebe(x.dataItem.uri.path ?: "", it, false) } }; Despertador.marca(this) }
    override fun onMessageReceived(m: MessageEvent) { when (m.path) {
        "/rumo/sos" -> { val ok = Guarda.sos(this); Wearable.getMessageClient(this).sendMessage(m.sourceNodeId, if (ok) "/rumo/sos-ok" else "/rumo/sos-nao", ByteArray(0)) }
        "/rumo/codigo" -> { val c = Rastro.bonito(Rastro.limpa(String(m.data))); val i = Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "Meu código do SOS no Rumo: $c\nAbra o Rumo, Proteção, e digite este código para ver onde estou."), "Mandar o código"); getSystemService(NotificationManager::class.java).notify(77, Notification.Builder(this, "avisos").setSmallIcon(R.drawable.aviso).setContentTitle("Código do SOS do relógio").setContentText("Toque para mandar a quem você confia.").setAutoCancel(true).setContentIntent(PendingIntent.getActivity(this, 7, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)).build()) }
        "/rumo/carta" -> Rito.doRelogio(this, String(m.data))
        "/rumo/toca" -> { toca(applicationContext); Wearable.getMessageClient(this).sendMessage(m.sourceNodeId, "/rumo/toca-ok", ByteArray(0)) } } }
    companion object { private var som: Ringtone? = null
        fun toca(c: Context) { som?.stop(); val u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE); som = RingtoneManager.getRingtone(c, u)?.apply { audioAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build(); play() }; val r = som; Handler(Looper.getMainLooper()).postDelayed({ r?.stop() }, 25_000) }
        fun cala() { som?.stop(); som = null } }
}
