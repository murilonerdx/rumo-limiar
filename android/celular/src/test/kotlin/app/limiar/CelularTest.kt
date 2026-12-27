package app.limiar

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.time.Duration
import kotlin.test.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CelularTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val d get() = Diario(app)
    private fun todos(v: View): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { todos(v.getChildAt(it)) } else emptyList()
    private fun Tela.textos() = todos(window.decorView).filterIsInstance<TextView>().map { it.text.toString() }
    private fun Tela.toca(s: String) = todos(window.decorView).filterIsInstance<Button>().first { it.text.startsWith(s) }.performClick()
    private fun foto(t: Tela, nome: String) {
        val r = (t.window.decorView.findViewById<ViewGroup>(android.R.id.content).getChildAt(0) as ScrollView)
        r.measure(View.MeasureSpec.makeMeasureSpec(780, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        val h = maxOf(1000, r.getChildAt(0).measuredHeight); r.measure(View.MeasureSpec.makeMeasureSpec(780, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)); r.layout(0, 0, 780, h)
        val b = Bitmap.createBitmap(780, h, Bitmap.Config.ARGB_8888); r.draw(Canvas(b)); File("build/fotos").mkdirs(); File("build/fotos/$nome.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    /** Avança o relógio da linha da noite. */
    private fun Noite.avanca(s: Long) { val h = Noite::class.java.getDeclaredField("linha").apply { isAccessible = true }.get(this) as android.os.HandlerThread; shadowOf(h.looper).idleFor(Duration.ofSeconds(s)) }
    private fun shadowOf(l: Looper): ShadowLooper = Shadows.shadowOf(l)

    @Test fun `noite inteira com relógio que cai e volta`() {
        val c = Robolectric.buildService(Noite::class.java, Intent().setAction("noite")).create(); val s = c.get(); c.startCommand(0, 1)
        assertEquals(Noite.Fase.TREINO, Noite.fase); assertTrue(d.ativa > 0); val id = d.ativa
        s.avanca(24 * 60); assertEquals(Noite.Fase.SONO, Noite.fase)
        var antes4 = 0; var com = 0
        for (i in 1..1080) { // 9 h
            if (i !in 600..640) Noite.recebe(Epoca(i, 0.0, 58.0, if (i % 180 > 130) .8 else .05, 70)) // sem relógio das 5 h às 5h20
            s.avanca(30); if (i < 470) antes4 = Noite.toques; com = Noite.toques
        }
        println("sinais $com"); assertEquals(0, antes4); assertTrue(com > 50)
        c.destroy(); assertEquals(Noite.Fase.NADA, Noite.fase); assertEquals(0, d.ativa)
        val j = d.ler(id)!!; val l = j.getJSONArray("linha"); assertTrue(l.length() in 1070..1081, "${l.length()}")
        for (k in 0 until l.length()) { val a = l.getJSONArray(k); if (a.getDouble(4) > 0) assertTrue(a.getInt(0) >= 479 && (a.getDouble(1) > .25)) }
        assertEquals(com, j.getInt("toques"))
    }
    @Test fun `sistema fecha o app e a noite continua`() {
        val a = Robolectric.buildService(Noite::class.java, Intent().setAction("noite")).create(); a.startCommand(0, 1); a.get().avanca(24 * 60 + 600); val id = d.ativa
        a.destroy(); d.ativa = id // simula queda sem encerramento
        val s = Robolectric.buildService(Noite::class.java).create().get(); s.onStartCommand(null, 0, 2); assertEquals(Noite.Fase.SONO, Noite.fase); s.avanca(600); s.onDestroy()
        assertTrue(d.ler(id)!!.getJSONArray("linha").length() >= 20)
    }
    @Test fun `parar no treino não cria noite`() {
        val c = Robolectric.buildService(Noite::class.java, Intent().setAction("noite")).create(); c.startCommand(0, 1); c.get().avanca(60); c.destroy(); assertTrue(d.noites().isEmpty())
    }
    @Test fun `telas, relato, ajuste de volume e pausa`() {
        val t = Robolectric.buildActivity(Tela::class.java).setup().get(); assertTrue(t.textos().any { "epilepsia" in it }); foto(t, "1-cuidado"); t.toca("Entendi")
        assertTrue(t.textos().any { it == "Começar a noite" })
        val id = System.currentTimeMillis() - 9 * 3600_000L; val l = JSONArray(); val det = DetectorRem()
        File("../nucleo/src/test/resources/noite_teste.csv").readLines().map { it.split(',') }.let { n -> val m = Maestro(.03, .12); n.forEachIndexed { i, x -> val p = det.epoca(x[0].toDouble(), x[1].toDoubleOrNull()); l.put(JSONArray().put(i).put(p ?: -1.0).put(x[0].toDouble()).put(58).put(m.passo(i / 120.0, Leitura(x[0].toDouble(), p)) ?: 0.0)) } }
        d.gravar(id, JSONObject().put("inicio", id).put("foco", "Sonho lúcido").put("lugar", "A cidade").put("toques", 205).put("comRelogio", 940).put("linha", l))
        t.inicio(); assertTrue(t.textos().any { it == "Contar como foi a noite" }); foto(t, "2-casa")
        val v = d.volume; t.toca("Contar como"); foto(t, "3-relato")
        todos(t.window.decorView).filterIsInstance<CheckBox>().filter { it.text.startsWith("Lembro") || it.text.startsWith("O sinal me") }.forEach { it.isChecked = true }
        todos(t.window.decorView).filterIsInstance<EditText>().first().setText("Uma rua com duas luas"); t.toca("Guardar"); foto(t, "4-noite")
        assertTrue(d.volume < v); assertTrue("duas luas" in d.resumo() && "O sinal me acordou" in d.resumo())
        t.relato(id); todos(t.window.decorView).filterIsInstance<CheckBox>().last().isChecked = true; t.toca("Guardar"); assertTrue(t.textos().any { it == "Pausa" }); assertTrue(d.pausaAte > System.currentTimeMillis() + 13 * 86_400_000L)
        t.inicio(); assertFalse(t.textos().any { it == "Começar a noite" })
    }
    @Test fun `mensagem do relógio ida e volta`() {
        val e = Epoca(3, .1234, 57.5, null, 80); assertEquals(e, Epoca.ler(e.texto())); assertNull(Epoca.ler("lixo")); assertNull(Epoca.ler("a;b;c;d;e"))
    }
}
