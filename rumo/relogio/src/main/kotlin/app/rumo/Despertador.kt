package app.rumo

import android.app.*
import android.content.*
import android.os.Build
import java.time.ZoneId

/** Avisos do próprio relógio: um alarme de cada vez, que ao tocar marca o próximo. */
class Despertador : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { val t = i.getStringExtra("titulo"); if ((i.action == TOCA || i.action == RITUAL) && t != null) { val n = c.getSystemService(NotificationManager::class.java); canais(c)
            n.notify(t.hashCode(), Notification.Builder(c, "avisos").setSmallIcon(R.drawable.aviso).setContentTitle(t).setContentText(i.getStringExtra("texto")).setAutoCancel(true).setContentIntent(abre(c)).build()) }; if (i.action != RITUAL) marca(c) }
    companion object { fun canais(c: Context) { val n = c.getSystemService(NotificationManager::class.java); n.createNotificationChannel(NotificationChannel("avisos", Edicao.AVISOS, NotificationManager.IMPORTANCE_HIGH)); if (!Edicao.ASTRAL) n.createNotificationChannel(NotificationChannel("guarda", tr("SOS ligado", "SOS is on"), NotificationManager.IMPORTANCE_LOW)) }
         fun abre(c: Context): PendingIntent = PendingIntent.getActivity(c, 0, Intent(c, TelaRelogio::class.java), PendingIntent.FLAG_IMMUTABLE)
        private const val TOCA = "app.rumo.TOCA"; private const val RITUAL = "app.rumo.RITUAL"
        /** Aviso do fim do ritual com a tela apagada. Nulo cancela. */
        fun ritual(c: Context, fim: Long?) { val a = c.getSystemService(AlarmManager::class.java); val p = PendingIntent.getBroadcast(c, 2, Intent(c, Despertador::class.java).setAction(RITUAL).putExtra("titulo", tr("Ritual completo", "Ritual complete")).putExtra("texto", tr("O tempo que você escolheu terminou.", "The time you chose is over.")), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT); if (fim == null) a.cancel(p) else if (Build.VERSION.SDK_INT < 31 || a.canScheduleExactAlarms()) a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, fim, p) else a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, fim, p) }
        fun marca(c: Context) { val a = c.getSystemService(AlarmManager::class.java); val l = Loja(c); val i = Intent(c, Despertador::class.java).setAction(TOCA); fun pi(f: Int) = PendingIntent.getBroadcast(c, 1, i, f or PendingIntent.FLAG_IMMUTABLE)
            val x = if (l.avisaAqui) Avisos.proximo(System.currentTimeMillis(), l.config(), l.ponto(), ZoneId.systemDefault()) else l.config().lembretes.filter { it.quando > System.currentTimeMillis() }.minByOrNull { it.quando }?.let { Aviso(it.quando, it.titulo, tr("Este é o momento que você escolheu.", "This is the moment you chose.")) }; if (x == null) { pi(PendingIntent.FLAG_NO_CREATE)?.let { a.cancel(it); it.cancel() }; return }
            i.putExtra("titulo", x.titulo).putExtra("texto", x.texto); val p = pi(PendingIntent.FLAG_UPDATE_CURRENT); if (Build.VERSION.SDK_INT < 31 || a.canScheduleExactAlarms()) a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, x.quando, p) else a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, x.quando, p) } }
}
