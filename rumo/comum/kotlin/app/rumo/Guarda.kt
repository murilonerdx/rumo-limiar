package app.rumo

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.*
import android.location.Location
import android.os.*
import org.json.*
import java.io.*
import java.net.*
import java.time.*
import java.util.concurrent.Executors

/**
 * Guarda o trajeto neste aparelho e, se a pessoa ligou a proteção, manda a posição cifrada para o servidor.
 * Sempre com uma notificação visível: este app não serve para seguir alguém sem a pessoa saber.
 */
class Guarda : Service() {
    private lateinit var onde: Onde; private val mao = Handler(Looper.getMainLooper()); private val fila = Executors.newSingleThreadExecutor()
    override fun onBind(i: Intent?) = null
    override fun onCreate() { super.onCreate(); onde = Onde(this) }
    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int { val p = prefs(this); if (!precisa(this) || !onde.pode()) { ativo = false; stopSelf(); return START_NOT_STICKY }
        val sos = p.getBoolean("sos", false); val n = Notification.Builder(this, "guarda").setSmallIcon(R.drawable.aviso).setOngoing(true).setContentIntent(Despertador.abre(this)).setContentTitle(if (sos) tr("SOS ligado", "SOS is on") else if (p.contains("codigo")) tr("Proteção ligada", "Protection is on") else tr("Gravando seu trajeto", "Recording your route")).setContentText(if (p.contains("codigo")) tr("Sua posição vai cifrada para quem tem o código.", "Your position goes encrypted to whoever has the code.") else tr("Fica só neste aparelho.", "Stays only on this device.")).build()
        try { if (Build.VERSION.SDK_INT >= 29) startForeground(2, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION) else startForeground(2, n) } catch (e: Exception) { ativo = false; stopSelf(); return START_NOT_STICKY }
        ativo = true; onde.liga(if (sos) 15_000 else 120_000, if (sos) 0f else 40f, ::chegou); mao.removeCallbacksAndMessages(null); mao.post(pulso); return START_STICKY }
    override fun onDestroy() { ativo = false; onde.desliga(); mao.removeCallbacksAndMessages(null); fila.shutdown(); super.onDestroy() }
    private val pulso = object : Runnable { override fun run() { if (!fila.isShutdown) fila.execute { envia(this@Guarda) }; mao.postDelayed(this, 60_000) } }
    private var ultimo = 0L
    private fun chegou(l: Location) { val p = prefs(this); val sos = p.getBoolean("sos", false); val agora = System.currentTimeMillis(); if (agora - ultimo < if (sos) 10_000 else 60_000) return; ultimo = agora
        val b = getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY); val m = Marca(agora, l.latitude, l.longitude, l.accuracy.toInt(), b.coerceIn(-1, 100), sos); val c = p.getString("codigo", null)
        fila.execute { if (p.getBoolean("trajeto", false)) grava(this, m); if (c != null) { poe(this, Rastro(c).fecha(m)); envia(this) } } }

    companion object {
        @Volatile var ativo = false; @Volatile var ultimoEnvio = 0L; @Volatile var erro: String? = null
        fun prefs(c: Context): SharedPreferences = c.getSharedPreferences("guarda", Context.MODE_PRIVATE)
        fun protegido(c: Context) = prefs(c).contains("codigo"); fun precisa(c: Context) = protegido(c) && prefs(c).let { it.getBoolean("continuo", true) || it.getBoolean("sos", false) } || prefs(c).getBoolean("trajeto", false)
        fun sempre(c: Context) = Build.VERSION.SDK_INT < 29 || c.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED
        fun ajusta(c: Context) { val i = Intent(c, Guarda::class.java); try { if (precisa(c)) c.startForegroundService(i) else c.stopService(i) } catch (e: Exception) { } }
        /** Liga o SOS: posição a cada 15 segundos. Só vale com a proteção já ligada. */
        fun sos(c: Context, liga: Boolean = true): Boolean { if (!protegido(c)) return false; prefs(c).edit().putBoolean("sos", liga).commit(); ajusta(c); return true }
        fun liga(c: Context) { val r = Rastro.novo(); val e = Rastro.chaveEscrita(); chama("rumo_cria", JSONObject().put("p_le", r.leitura).put("p_escreve", e)); prefs(c).edit().putString("codigo", r.codigo).putString("escrita", e).putBoolean("sos", false).commit(); arq(c).delete() }
        /** Apaga também no servidor. Sem internet, a proteção continua ligada. */
        fun desliga(c: Context) { prefs(c).getString("escrita", null)?.let { chama("rumo_apaga", JSONObject().put("p_escreve", it)) }; prefs(c).edit().remove("codigo").remove("escrita").remove("sos").remove("continuo").commit(); arq(c).delete() }

        private fun arq(c: Context) = File(c.filesDir, "fila.txt")
        /** Sem internet as posições esperam na fila, até 600. */
        @Synchronized fun poe(c: Context, s: String) { val a = arq(c); a.appendText(s + "\n"); val l = a.readLines(); if (l.size > 600) a.writeText(l.takeLast(600).joinToString("\n", postfix = "\n")) }
        @Synchronized fun envia(c: Context) { val k = prefs(c).getString("escrita", null) ?: return; val a = arq(c); try { while (a.exists()) { val l = a.readLines().filter { it.isNotBlank() }; if (l.isEmpty()) break; val v = l.take(50); chama("rumo_envia", JSONObject().put("p_escreve", k).put("p_dados", JSONArray(v))); a.writeText(l.drop(v.size).joinToString("") { it + "\n" }); ultimoEnvio = System.currentTimeMillis() }; erro = null } catch (e: Falha) { if (e.message == "sem_rastro" && !refez) { refez = true; if (recria(c)) return envia(c) }; erro = e.message } finally { refez = false } }
        private var refez = false
        /** O servidor esquece códigos parados há 30 dias. O mesmo código volta a valer na hora do aperto. */
        private fun recria(c: Context) = try { val p = prefs(c); chama("rumo_cria", JSONObject().put("p_le", Rastro(p.getString("codigo", "")!!).leitura).put("p_escreve", p.getString("escrita", ""))); true } catch (e: Exception) { false }
        class Falha(m: String) : Exception(m)
        /** Leva o pedido ao servidor e devolve o código e o texto. Os testes trocam por um servidor de mentira. */
        internal var via: (String, String) -> Pair<Int, String> = ::rede
        private fun rede(f: String, corpo: String): Pair<Int, String> { if (BuildConfig.NUVEM_URL.isEmpty()) return 404 to ""; return (URL("${BuildConfig.NUVEM_URL}/rest/v1/rpc/$f").openConnection() as HttpURLConnection).run { try { requestMethod = "POST"; connectTimeout = 12_000; readTimeout = 20_000; doOutput = true; setRequestProperty("apikey", BuildConfig.NUVEM_CHAVE); setRequestProperty("Content-Type", "application/json"); outputStream.use { it.write(corpo.toByteArray()) }; responseCode to ((if (responseCode < 400) inputStream else errorStream)?.use { String(it.readBytes()) } ?: "") } finally { disconnect() } } }
        fun chama(f: String, corpo: JSONObject): String { val (n, s) = try { via(f, corpo.toString()) } catch (e: IOException) { throw Falha("rede") }; if (n == 404) throw Falha("sem_servidor"); if (n >= 400) throw Falha(runCatching { JSONObject(s).getString("message") }.getOrDefault("http $n")); return s }
        fun explica(m: String?) = when (m) { "rede" -> tr("Sem internet agora. Tente de novo.", "No internet right now. Try again."); "sem_servidor" -> tr("O servidor da proteção ainda não foi ativado.", "The protection server has not been activated yet."); "sem_rastro" -> tr("Código não encontrado. A proteção pode ter sido desligada.", "Code not found. Protection may have been turned off."); "cheio" -> tr("O servidor está cheio agora.", "The server is full right now."); else -> tr("Não consegui falar com o servidor.", "I couldn't reach the server.") }
        /** Posições de quem passou o código, da mais antiga à mais nova. */
        fun acompanha(codigo: String): List<Marca> { val r = Rastro(codigo); val l = ArrayList<Marca>(); var d = 0L; while (true) { val a = JSONArray(chama("rumo_ve", JSONObject().put("p_le", r.leitura).put("p_desde", d))); for (i in 0 until a.length()) { val x = a.getJSONArray(i); d = x.getLong(0); r.abre(x.getString(1))?.let(l::add) }; if (a.length() < 1000) return l.sortedBy { it.quando } } }

        private fun dia(c: Context, d: LocalDate) = File(File(c.filesDir, "trajeto").apply { mkdirs() }, "$d.csv")
        private fun grava(c: Context, m: Marca) { val d = Instant.ofEpochMilli(m.quando).atZone(ZoneId.systemDefault()).toLocalDate(); dia(c, d).appendText("${m.quando},${m.lat},${m.lon},${m.precisao}\n"); File(c.filesDir, "trajeto").listFiles()?.filter { it.name < "${d.minusDays(30)}" }?.forEach { it.delete() } }
        fun trajeto(c: Context, d: LocalDate): List<Marca> = try { dia(c, d).takeIf { it.exists() }?.readLines()?.mapNotNull { l -> val x = l.split(','); if (x.size < 4) null else Marca(x[0].toLong(), x[1].toDouble(), x[2].toDouble(), x[3].toInt(), -1, false) }?.filter { it.precisao < 150 } ?: emptyList() } catch (e: NumberFormatException) { emptyList() }
        fun apagaTrajetos(c: Context) { File(c.filesDir, "trajeto").deleteRecursively() }
    }
}
