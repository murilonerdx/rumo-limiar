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
}
