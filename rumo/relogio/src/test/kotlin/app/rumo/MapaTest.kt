package app.rumo

import android.graphics.*
import androidx.wear.watchface.complications.data.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.*
import kotlin.math.*
import kotlin.test.*

/** Mostrador com o mapa ao vivo. Depois de mudar, copie build/mapa para mapa/src/main/res/drawable-nodpi. */
@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @org.robolectric.annotation.Config(sdk = [33], qualifiers = "w225dp-h225dp-round-watch-xhdpi")
class MapaTest {
    private val res = File("../mapa/src/main/res"); private fun fig(n: String) = BitmapFactory.decodeFile("$res/drawable-nodpi/$n.png")!!
    private fun poe(b: Bitmap, f: File) { f.parentFile!!.mkdirs(); f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    @Test fun `mostrador com o mapa ao vivo`() {
        val marcas = Bitmap.createBitmap(450, 450, Bitmap.Config.ARGB_8888); val km = Canvas(marcas); val q = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
        for (i in 0 until 60) { val a = Math.toRadians(i * 6.0 - 90); val h = i % 5 == 0; q.color = if (h) 0xFFF2F4FF.toInt() else 0x70AAB4DC; q.strokeWidth = if (i % 15 == 0) 6f else if (h) 4f else 1.6f; val r0 = if (h) 129f else 137f; km.drawLine((225 + cos(a) * r0).toFloat(), (225 + sin(a) * r0).toFloat(), (225 + cos(a) * 141).toFloat(), (225 + sin(a) * 141).toFloat(), q) }
        poe(marcas, File("build/mapa/marcas.png"))
        val z = ZoneId.of("America/Sao_Paulo"); val c = Config().apply { lat = -23.5613; lon = -46.6560 }; val s = Robolectric.buildService(DadoMapa::class.java).create().get()
        for ((n, d, hora) in listOf(Triple("1", LocalDate.of(2026, 12, 28), 10 + 8 / 60f), Triple("2", LocalDate.of(2027, 6, 15), 15.52f), Triple("3", LocalDate.of(2027, 9, 21), 20.75f))) { val ms = d.atStartOfDay(z).toInstant().toEpochMilli() + (hora * 3_600_000).toLong(); val b = s.figura(c, ms).copy(Bitmap.Config.ARGB_8888, true); val k = Canvas(b); val liso = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG); val ambar = 0xFFF2A65A.toInt()
            fun t(x: String, px: Float, y: Float, tam: Float, cor: Int, f: Boolean = true) = Desenho.escreve(k, x, px, y, 70f, Desenho.tinta(cor, tam, f))
            k.drawBitmap(marcas, 0f, 0f, null); k.drawBitmap(fig("lua%02d".format((Ceu.angulo(ms) / 360 * 29.53).toInt() % 29)), null, RectF(186f, 98f, 264f, 176f), liso); for ((x, y) in listOf(137f to 225f, 313f to 225f, 225f to 313f)) k.drawCircle(x, y, 39f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xD0080C20.toInt() })
            val h = Dados.horas(c, ms, z).first(); Glifos.astro(k, Astro.de(h.planeta), 137f, 209f, 28f, ambar); t(tr("até ${Dados.hm(h.fim, z)}", "until ${Dados.hm(h.fim, z)}"), 137f, 244f, 15f, 0xFFF2F4FF.toInt())
            t("${(Ceu.iluminada(ms) * 100).toInt()}%", 313f, 223f, 24f, 0xFFF2F4FF.toInt()); t(Ceu.signo(Astros.lon(Astro.LUA, ms, c.escola)).let { if (it.length > 7) it.take(6) + "." else it }, 313f, 244f, 15f, 0xFFAAB4DC.toInt(), false); t("${Magia.mansao(ms, c.escola).numero}ª", 225f, 311f, 24f, 0xFFF2F4FF.toInt()); t(tr("mansão", "mansion"), 225f, 332f, 15f, 0xFFAAB4DC.toInt(), false)
            fun gira(f: String, comp: Int, g: Float, cor: Int? = null) { k.save(); k.rotate(g, 225f, 225f); k.drawBitmap(fig(f), 203f, 225f - comp, Paint(liso).apply { cor?.let { colorFilter = PorterDuffColorFilter(it, PorterDuff.Mode.SRC_IN) } }); k.restore() }
            gira("hora0", 104, hora * 30); gira("minuto0", 160, hora % 1 * 360); gira("segundo", 176, 216f, ambar); if (n == "1") poe(b, File("build/mapa/preview.png")); poe(b, File("build/fotos/mapa${if (Idioma.en) "-en" else ""}/$n.png")) }
        val xml = File(res, "raw/watchface.xml").readText(); for (n in Regex("resource=\"([a-z]\\w*)\"").findAll(xml).map { it.groupValues[1] }.toSet()) assertTrue(File(res, "drawable-nodpi/$n.png").exists(), n)
        val nomes = Regex("displayName=\"(\\w+)\"").findAll(xml).map { it.groupValues[1] }.toSet(); for (p in listOf("values", "values-pt")) for (n in nomes) assertTrue("name=\"$n\"" in File(res, "$p/textos.xml").readText(), "$p $n")
        val man = File("src/main/AndroidManifest.xml").readText(); for (n in Regex("app\\.rumo/app\\.rumo\\.(\\w+)").findAll(xml).map { it.groupValues[1] }) assertTrue(".$n\"" in man, n)
    }
    @Test fun `mapa vai como imagem leve`() { val s = Robolectric.buildService(DadoMapa::class.java).create().get(); val d = assertNotNull(s.getPreviewData(ComplicationType.PHOTO_IMAGE)) as PhotoImageComplicationData; assertNotNull(d.tapAction); assertNull(s.getPreviewData(ComplicationType.SHORT_TEXT)); val n = java.io.ByteArrayOutputStream().also { s.figura(Config(), 1_800_000_000_000).compress(Bitmap.CompressFormat.PNG, 100, it) }.size(); assertTrue(n < 400_000, "$n bytes") }
    @Test fun `mostrador em ingles`() = Ingles2.roda { `mostrador com o mapa ao vivo`() }
}
