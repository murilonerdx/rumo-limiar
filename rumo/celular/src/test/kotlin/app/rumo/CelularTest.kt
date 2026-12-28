package app.rumo

import android.Manifest
import android.app.*
import android.content.*
import android.graphics.*
import android.view.*
import android.widget.*
import org.json.*
import org.junit.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.*
import kotlin.test.*

@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @org.robolectric.annotation.Config(sdk = [34])
class CelularTest {
    /** Os testes nunca falam com o servidor de verdade. */
    @Before fun antes() { Mapa.falso = true; Guarda.via = { _, _ -> 404 to "" } }
    private fun todos(v: View): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { todos(v.getChildAt(it)) } else emptyList()
    private fun confere(nome: String, w: Int, h: Int, letra: Float) { RuntimeEnvironment.setQualifiers("w${w}dp-h${h}dp-xhdpi"); RuntimeEnvironment.setFontScale(letra); val app = RuntimeEnvironment.getApplication(); val l = Loja(app)
        l.guarda(Config().apply { pronto = true; this.nome = "Murilo"; lat = -23.5613; lon = -46.6560; cidade = "Bela Vista, São Paulo"; gps = false; nasceu = "1995-05-10T14:30"; nasceuLat = -23.55; nasceuLon = -46.63; nasceuCidade = "São Paulo"; ferias = LocalDate.now().plusDays(40); rituais = listOf(Ritual("Banho de ervas", 1, 5)) }, false); l.guarda(Ponto().apply { val o = LocalDate.now().minusDays(1); poe(LocalDate.now(), listOf(0), 1); poe(o, listOf(480, 720, 780, 1055), 1); poe(o.minusDays(1), listOf(480, 720), 1) }, false)
        val t = Robolectric.buildActivity(Tela::class.java).setup().get(); val erros = ArrayList<String>(); Tela::class.java.getDeclaredField("perto").apply { isAccessible = true }.set(t, File("../nucleo/src/test/resources/paulista.pbf").readBytes().let { b -> val (x, y) = Lugares.quadro(-23.5613, -46.6560); Lugares.perto(listOf(Lugares.le(b, x, y)), -23.5613, -46.6560, 1500.0, setOf(Tipo.METRO, Tipo.COMER)) })
        val pri = { n: String -> Tela::class.java.getDeclaredMethod(n).apply { isAccessible = true }.invoke(t); Unit }
        for ((n, f) in listOf<Pair<String, () -> Unit>>("comeco" to { pri("comeco") }, "agora" to { t.abrir(0) }, "mapa" to { t.abrir(1) }, *(0..3).map { i -> "ceu$i" to { Tela::class.java.getDeclaredField("secao").apply { isAccessible = true }.set(t, i); t.cfg.escola = Escola.entries[i % 3]; t.abrir(2) } }.toTypedArray(), "trabalho" to { t.abrir(3) }, "ajustes" to { t.abrir(4) }, "horario" to { pri("ajusteTrabalho") }, "protecao" to { t.protecao() }, "protecao-on" to { Guarda.prefs(app).edit().putString("codigo", Rastro.novo().codigo).putString("escrita", "x").commit(); t.protecao(); Guarda.prefs(app).edit().clear().commit() })) { f(); val r = t.window.decorView; val W = w * 2; val H = h * 2; fun m(x: Int) = View.MeasureSpec.makeMeasureSpec(x, View.MeasureSpec.EXACTLY)
            r.measure(m(W), m(H)); r.layout(0, 0, W, H); for (v in todos(r).filterIsInstance<TextView>()) { val y = v.layout ?: continue; if (v is EditText || v.text.isEmpty() || v.text == "Mapa") continue; if (y.height > v.height - v.compoundPaddingTop - v.compoundPaddingBottom + 2) erros += "$n: altura: ${v.text}"; if ((0 until y.lineCount).any { y.getEllipsisCount(it) > 0 || y.getLineMax(it) > v.width - v.compoundPaddingLeft - v.compoundPaddingRight + 2 }) erros += "$n: largura: ${v.text}" }
            val s = todos(r).filterIsInstance<ScrollView>().firstOrNull(); val alto = if (n == "mapa" || s == null) H else minOf(9000, H + maxOf(0, s.getChildAt(0).height - s.height)); if (alto > H) { r.measure(m(W), m(alto)); r.layout(0, 0, W, alto) }; val b = Bitmap.createBitmap(W, alto, Bitmap.Config.ARGB_8888); r.draw(Canvas(b)); File("build/fotos").mkdirs(); File("build/fotos/$nome-$n.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 90, it) } }
        assertTrue(erros.isEmpty(), erros.joinToString("\n")) }
    @Test fun `celular comum`() = confere("comum", 390, 844, 1f)
    @Test fun `celular pequeno com letra grande`() = confere("pequeno", 320, 640, 1.5f)
    private fun toca(t: Activity, s: String) = todos(t.window.decorView).filterIsInstance<TextView>().first { it.text.startsWith(s) }.performClick()
    @Test fun `primeiro uso e ponto`() { val t = Robolectric.buildActivity(Tela::class.java).setup().get(); toca(t, "Começar"); assertTrue(Loja(t).config().pronto); t.abrir(3); toca(t, "Bater"); assertEquals(1, Loja(t).ponto().dias().size); toca(t, "Bater"); assertEquals(1, Loja(t).ponto().batidas(Loja(t).ponto().dias()[0]).size); assertNotNull(shadowOf(t.getSystemService(AlarmManager::class.java)).peekNextScheduledAlarm()) }
    @Test fun `aviso toca e marca o proximo`() { val c = RuntimeEnvironment.getApplication(); Despertador.marca(c); val a = shadowOf(c.getSystemService(AlarmManager::class.java)); val i = shadowOf(a.peekNextScheduledAlarm()!!.operation).savedIntent; Despertador().onReceive(c, i); assertEquals(1, shadowOf(c.getSystemService(NotificationManager::class.java)).size()); assertEquals(1, a.scheduledAlarms.size)
        Loja(c).guarda(Config().apply { avisaTrabalho = false; avisaLua = false }, false); Despertador.marca(c); assertEquals(0, a.scheduledAlarms.size) }
    /** Servidor de mentira com as mesmas funções. O SQL de verdade é testado em servidor/testar.sh. */
    @Test fun `protecao manda cifrado e o codigo abre`() { val c = RuntimeEnvironment.getApplication(); var le = ""; var es = ""; val dados = ArrayList<String>(); var fora = false; val corpos = StringBuilder(); val antes = Guarda.via
        Guarda.via = { f, b -> corpos.append(b); val j = JSONObject(b); if (fora) 500 to "{\"message\":\"caiu\"}" else when (f) { "rumo_cria" -> { le = j.getString("p_le"); es = j.getString("p_escreve"); 204 to "" }; "rumo_envia" -> { assertEquals(es, j.getString("p_escreve")); j.getJSONArray("p_dados").let { a -> for (i in 0 until a.length()) dados += a.getString(i) }; 200 to "1" }; "rumo_ve" -> if (j.getString("p_le") == le) 200 to JSONArray(dados.mapIndexed { i, d -> JSONArray().put(i + 1).put(d) }.drop(j.getInt("p_desde"))).toString() else 400 to "{\"message\":\"sem_rastro\"}"; "rumo_apaga" -> { le = "x"; 204 to "" }; else -> 404 to "{}" } }
        try { assertFalse(Guarda.sos(c)); Guarda.liga(c); val cod = Guarda.prefs(c).getString("codigo", "")!!; assertTrue(Guarda.sos(c)); fun m(i: Int) = Marca(1000L * i, (-23561300 + i * 100) / 1e6, -46.656, 9, 50, true)
            Guarda.poe(c, Rastro(cod).fecha(m(1))); Guarda.envia(c); fora = true; for (i in 2..70) Guarda.poe(c, Rastro(cod).fecha(m(i))); Guarda.envia(c); assertEquals("caiu", Guarda.erro); fora = false; Guarda.envia(c); assertNull(Guarda.erro); val l = Guarda.acompanha(Rastro.bonito(cod)); assertEquals(70, l.size); assertEquals(m(70), l.last()); assertFalse(cod in corpos); assertFalse("23.56" in corpos)
            assertFailsWith<Guarda.Companion.Falha> { Guarda.acompanha(Rastro.novo().codigo) }; fora = true; assertFails { Guarda.desliga(c) }; assertTrue(Guarda.protegido(c)); fora = false; Guarda.desliga(c); assertFalse(Guarda.protegido(c)); assertFails { Guarda.acompanha(cod) } } finally { Guarda.via = antes }
        assertEquals("sem_servidor", assertFailsWith<Guarda.Companion.Falha> { Guarda.liga(c) }.message); assertFalse(Guarda.protegido(c)) }
    @Test fun `guarda grava o trajeto do dia`() { val c = RuntimeEnvironment.getApplication(); shadowOf(c).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION); Guarda.prefs(c).edit().putBoolean("trajeto", true).commit(); val g = Robolectric.buildService(Guarda::class.java).create(); g.get().onStartCommand(Intent(), 0, 1); assertTrue(Guarda.ativo); assertNotNull(shadowOf(g.get()).lastForegroundNotification)
        val f = Guarda::class.java.getDeclaredMethod("chegou", android.location.Location::class.java).apply { isAccessible = true }; f.invoke(g.get(), android.location.Location("gps").apply { latitude = -23.5; longitude = -46.6; accuracy = 8f }); Thread.sleep(400); assertEquals(1, Guarda.trajeto(c, LocalDate.now()).size); g.destroy(); assertFalse(Guarda.ativo); Guarda.apagaTrajetos(c); assertEquals(0, Guarda.trajeto(c, LocalDate.now()).size) }
}
