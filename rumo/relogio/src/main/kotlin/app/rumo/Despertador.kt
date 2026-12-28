package app.rumo

import android.app.*
import android.content.*
import android.os.Build
import java.time.ZoneId

/** Avisos do próprio relógio: um alarme de cada vez, que ao tocar marca o próximo. */
class Despertador : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { val t = i.getStringExtra("titulo"); if (i.action == TOCA && t != null) { val n = c.getSystemService(NotificationManager::class.java); n.createNotificationChannel(NotificationChannel("avisos", "Avisos de trabalho, lua e rituais", NotificationManager.IMPORTANCE_HIGH))
            n.notify(t.hashCode(), Notification.Builder(c, "avisos").setSmallIcon(R.drawable.icone).setContentTitle(t).setContentText(i.getStringExtra("texto")).setAutoCancel(true).setContentIntent(PendingIntent.getActivity(c, 0, Intent(c, TelaRelogio::class.java), PendingIntent.FLAG_IMMUTABLE)).build()) }; marca(c) }
    companion object { private const val TOCA = "app.rumo.TOCA"
        fun marca(c: Context) { val a = c.getSystemService(AlarmManager::class.java); val l = Loja(c); val i = Intent(c, Despertador::class.java).setAction(TOCA); fun pi(f: Int) = PendingIntent.getBroadcast(c, 1, i, f or PendingIntent.FLAG_IMMUTABLE)
            val x = if (l.avisaAqui) Avisos.proximo(System.currentTimeMillis(), l.config(), l.ponto(), ZoneId.systemDefault()) else null; if (x == null) { pi(PendingIntent.FLAG_NO_CREATE)?.let { a.cancel(it); it.cancel() }; return }
            i.putExtra("titulo", x.titulo).putExtra("texto", x.texto); val p = pi(PendingIntent.FLAG_UPDATE_CURRENT); if (Build.VERSION.SDK_INT < 31 || a.canScheduleExactAlarms()) a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, x.quando, p) else a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, x.quando, p) } }
}
