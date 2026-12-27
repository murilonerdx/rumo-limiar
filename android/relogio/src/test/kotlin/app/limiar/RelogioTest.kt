package app.limiar

import android.Manifest
import android.app.Application
import android.content.Intent
import android.graphics.*
import android.view.*
import android.widget.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.*
import java.io.File
import java.time.Duration
import kotlin.test.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w225dp-h225dp-round-watch-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RelogioTest {
    private fun todos(v: View): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { todos(v.getChildAt(it)) } else emptyList()
    @Test fun `vigia lê uma noite de épocas e para sozinho`() {
        val c = Robolectric.buildService(Vigia::class.java, Intent()).create(); val s = c.get(); c.startCommand(0, 1); assertTrue(Vigia.ativo)
        val h = Vigia::class.java.getDeclaredField("linha").apply { isAccessible = true }.get(s) as android.os.HandlerThread
        val col = Vigia::class.java.getDeclaredField("coletor").apply { isAccessible = true }.get(s) as Coletor
        for (i in 1..960) { for (k in 0 until 750) col.aceleracao(i * 30000L + k * 40, 0.0, 0.0, 1.0); col.batimento(55.0 + i % 3); Shadows.shadowOf(h.looper).idleFor(Duration.ofSeconds(30)) }
        val e = Vigia.ultima!!; println(e); assertEquals(960, e.n); assertEquals(0.0, e.atividade); assertNotNull(e.rem)
        c.destroy(); assertFalse(Vigia.ativo)
    }
    @Test fun `tela pede permissão e começa`() {
        val t = Robolectric.buildActivity(TelaRelogio::class.java).setup().get(); val b = todos(t.window.decorView).filterIsInstance<Button>().last(); assertEquals("Começar", b.text)
        b.performClick(); assertNull(Shadows.shadowOf(t).nextStartedService)
        Shadows.shadowOf(RuntimeEnvironment.getApplication() as Application).grantPermissions(Manifest.permission.BODY_SENSORS); b.performClick(); assertEquals(Vigia::class.java.name, Shadows.shadowOf(t).nextStartedService.component!!.className)
        val r = t.window.decorView.findViewById<ViewGroup>(android.R.id.content).getChildAt(0); val q = View.MeasureSpec.makeMeasureSpec(450, View.MeasureSpec.EXACTLY); r.measure(q, q); r.layout(0, 0, 450, 450)
        val m = Bitmap.createBitmap(450, 450, Bitmap.Config.ARGB_8888); Canvas(m).apply { drawColor(Color.BLACK) }.let { r.draw(it) }; File("build/fotos").mkdirs(); File("build/fotos/relogio.png").outputStream().use { m.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun `aviso vibra na força pedida e não conta como movimento`() {
        val c = Robolectric.buildService(Vigia::class.java, Intent()).create(); val s = c.get(); c.startCommand(0, 1); val v = Shadows.shadowOf(s.getSystemService(android.os.Vibrator::class.java)); s.acorda(9); assertTrue(v.isVibrating)
        val surdo = Vigia::class.java.getDeclaredField("surdoAte").apply { isAccessible = true }.getLong(s); assertTrue(surdo > android.os.SystemClock.elapsedRealtime()); c.destroy()
    }

    private fun TelaRelogio.b(s: String) = todos(window.decorView).filterIsInstance<Button>().first { it.text == s && it.visibility == View.VISIBLE }
    @Test fun `parar pede dois toques`() {
        val c = Robolectric.buildService(Vigia::class.java, Intent()).create(); c.startCommand(0, 1); val t = Robolectric.buildActivity(TelaRelogio::class.java).setup().get(); val app = Shadows.shadowOf(RuntimeEnvironment.getApplication() as Application)
        t.b("Parar").performClick(); assertNull(app.nextStoppedService); android.os.SystemClock.sleep(5000); t.b("Toque de novo").performClick(); assertNull(app.nextStoppedService, "passou o tempo: pede de novo"); t.b("Toque de novo").performClick(); assertNotNull(app.nextStoppedService); c.destroy()
    }
    @Test fun `cabe em relógio pequeno, grande e com letra grande`() {
        for ((nome, w, letra) in listOf(Triple("pequeno", 192, 1f), Triple("letra", 192, 1.3f), Triple("grande", 225, 1f), Triple("ultra", 240, 1f))) for (modo in listOf("parado", "noite", "longe")) {
            RuntimeEnvironment.setQualifiers("w${w}dp-h${w}dp-round-watch-xhdpi"); RuntimeEnvironment.setFontScale(letra)
            Vigia.ativo = modo != "parado"; Vigia.ultima = if (modo == "parado") null else Epoca(560, 0.0, if (modo == "noite") 58.0 else 61.0, .5, 70); Vigia.entregue = modo == "noite"
            val t = Robolectric.buildActivity(TelaRelogio::class.java).setup().get(); val r = t.window.decorView; val q = View.MeasureSpec.makeMeasureSpec(w * 2, View.MeasureSpec.EXACTLY); r.measure(q, q); r.layout(0, 0, w * 2, w * 2)
            val rola = todos(r).filterIsInstance<ScrollView>().first(); println("$nome $modo: conteúdo ${rola.getChildAt(0).height} de ${rola.height}")
            for (v in todos(r).filterIsInstance<TextView>().filter { it.visibility == View.VISIBLE }) { val l = v.layout!!; assertTrue(l.height <= v.height - v.compoundPaddingTop - v.compoundPaddingBottom + 2, "$nome $modo ${v.text}"); for (i in 0 until l.lineCount) assertTrue(l.getLineMax(i) <= v.width - v.compoundPaddingLeft - v.compoundPaddingRight + 2, "$nome $modo ${v.text}") }
            val m = Bitmap.createBitmap(w * 2, w * 2, Bitmap.Config.ARGB_8888); val k = Canvas(m); k.clipPath(Path().apply { addCircle(w * 1f, w * 1f, w * 1f, Path.Direction.CW) }); r.draw(k); File("build/fotos").mkdirs(); File("build/fotos/r-$nome-$modo.png").outputStream().use { m.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        Vigia.ativo = false; Vigia.ultima = null; Vigia.entregue = false
    }

    @Test fun `o celular começa o relógio`() {
        val app = RuntimeEnvironment.getApplication() as Application; val i = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(Recado.COMECAR)).addCategory(Intent.CATEGORY_BROWSABLE)
        assertEquals(TelaRelogio::class.java.name, app.packageManager.resolveActivity(i, 0)?.activityInfo?.name)
        val a = Robolectric.buildActivity(TelaRelogio::class.java, i).setup().get(); assertNull(Shadows.shadowOf(a).nextStartedService, "sem permissão, só pede")
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.BODY_SENSORS); val b = Robolectric.buildActivity(TelaRelogio::class.java).setup(); assertNull(Shadows.shadowOf(app).nextStartedService, "aberto pela pessoa, espera o toque")
        b.newIntent(i); assertEquals(Vigia::class.java.name, Shadows.shadowOf(app).nextStartedService.component!!.className)
    }

    @Test fun `o celular tambem escolhe o idioma do relogio`() {
        try {
            val i = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(Recado.COMECAR + "?idioma=2")).addCategory(Intent.CATEGORY_BROWSABLE); assertNotNull(RuntimeEnvironment.getApplication().packageManager.resolveActivity(i, 0))
            val t = Robolectric.buildActivity(TelaRelogio::class.java, i).setup().get(); assertEquals("Start", todos(t.window.decorView).filterIsInstance<Button>().last().text)
        } finally { Idioma.escolha = 0 }
    }
}
