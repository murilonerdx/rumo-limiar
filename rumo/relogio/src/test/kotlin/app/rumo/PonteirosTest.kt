package app.rumo

import android.graphics.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.*
import kotlin.test.*

/** Figuras do mostrador de ponteiros. Depois de mudar, copie build/ponteiros para ponteiros/src/main/res/drawable-nodpi. */
@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @org.robolectric.annotation.Config(sdk = [33], qualifiers = "w225dp-h225dp-round-watch-xhdpi")
class PonteirosTest {
    private val claro = 0xFFF2F4FF.toInt(); private val fraco = 0xFFAAB4DC.toInt()
    private fun tinta(c: Int, traco: Float = 0f) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c; if (traco > 0) { style = Paint.Style.STROKE; strokeWidth = traco; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND } }
    private fun faz(w: Int, h: Int, f: (Canvas) -> Unit) = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { f(Canvas(it)) }
    private fun raio(k: Canvas, graus: Double, r0: Float, r1: Float, p: Paint) { val a = Math.toRadians(graus - 90); k.drawLine((225 + cos(a) * r0).toFloat(), (225 + sin(a) * r0).toFloat(), (225 + cos(a) * r1).toFloat(), (225 + sin(a) * r1).toFloat(), p) }
    private fun minutos(k: Canvas) { for (i in 0 until 60) raio(k, i * 6.0, if (i % 5 == 0) 208f else 213f, 220f, tinta(if (i % 5 == 0) 0xFF8791C4.toInt() else 0xFF465082.toInt(), if (i % 5 == 0) 3f else 1.6f)) }
    private fun ceu(centro: Int, meio: Int, estrelas: Int, f: (Canvas) -> Unit) = faz(450, 450) { k -> val p = Paint(Paint.ANTI_ALIAS_FLAG); p.shader = RadialGradient(225f, 110f, 350f, intArrayOf(centro, meio, 0xFF03050C.toInt()), floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP); k.drawCircle(225f, 225f, 225f, p); p.shader = null
        val r = java.util.Random(11); repeat(estrelas) { val a = r.nextDouble() * 2 * PI; val q = sqrt(r.nextDouble()) * 190; p.color = Color.WHITE; p.alpha = 40 + r.nextInt(130); k.drawCircle((225 + cos(a) * q).toFloat(), (225 + sin(a) * q).toFloat(), .7f + r.nextFloat() * 1.3f, p) }; f(k) }
    /** Contorno escuro para o ponteiro aparecer sobre qualquer fundo. */
    private fun mao(comp: Int, cauda: Int, f: Path.(Float) -> Unit) = faz(44, comp + cauda) { k -> val y = comp.toFloat(); val c = Path().apply { f(y) }; k.drawPath(c, tinta(0xFF05070F.toInt(), 5f)); k.drawPath(c, tinta(claro)) }
    private fun Path.poli(vararg v: Float) { moveTo(v[0], v[1]); for (i in 2 until v.size step 2) lineTo(v[i], v[i + 1]); close() }

    @Test fun `fotos em ingles`() = Ingles2.roda { `figuras e fotos do mostrador de ponteiros`() }
    @Test fun `figuras e fotos do mostrador de ponteiros`() {
        val d = File("build/ponteiros").apply { mkdirs() }; val fig = LinkedHashMap<String, Bitmap>()
        for (i in 0..28) fig["lua%02d".format(i)] = faz(117, 117) { Desenho.lua(it, 58.5f, 58.5f, 55f, i * 360 / 29.53, true, false) }
        fig["fundo_noite"] = ceu(0xFF1D2759.toInt(), 0xFF0B1028.toInt(), 90) { minutos(it) }
        fig["fundo_aurora"] = ceu(0xFF1B5560.toInt(), 0xFF2A1B4E.toInt(), 90) { minutos(it) }
        fig["fundo_signos"] = ceu(0xFF1D2759.toInt(), 0xFF0B1028.toInt(), 60) { k -> val fogo = intArrayOf(0xFFE8896F.toInt(), 0xFF8FCB8A.toInt(), 0xFFF0CF7A.toInt(), 0xFF7DB5F0.toInt())
            for (i in 0..11) { k.drawArc(RectF(18f, 18f, 432f, 432f), -105f + i * 30 + .6f, 28.8f, false, tinta(fogo[i % 4], 32f).apply { strokeCap = Paint.Cap.BUTT; alpha = 60 }); val a = Math.toRadians(i * 30.0 - 90); Glifos.signo(k, i, (225 + cos(a) * 207).toFloat(), (225 + sin(a) * 207).toFloat(), 24f, fogo[i % 4]) }; k.drawCircle(225f, 225f, 190f, tinta(0xFF465082.toInt(), 1.5f)) }
        fig["marcas_tracos"] = faz(450, 450) { k -> for (i in 0..11) raio(k, i * 30.0, if (i % 3 == 0) 154f else 164f, 180f, tinta(claro, if (i % 3 == 0) 8f else 5f)) }
        val romanos = listOf("XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI")
        fun marcas(l: List<String>, letra: Paint) = faz(450, 450) { k -> l.forEachIndexed { i, s -> val a = Math.toRadians(i * 30.0 - 90); val c = Rect(); letra.getTextBounds(s, 0, s.length, c); k.drawText(s, (225 + cos(a) * 165).toFloat(), (225 + sin(a) * 165).toFloat() - c.exactCenterY(), letra) } }
        fig["marcas_romanos"] = marcas(romanos, tinta(claro).apply { textSize = 30f; textAlign = Paint.Align.CENTER; typeface = Typeface.create("serif", Typeface.NORMAL) })
        fig["marcas_numeros"] = marcas((0..11).map { if (it == 0) "12" else "$it" }, tinta(claro).apply { textSize = 34f; textAlign = Paint.Align.CENTER; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) })
        fig["hora0"] = mao(104, 26) { y -> poli(22f, 4f, 30f, y * .45f, 26f, y + 18, 18f, y + 18, 14f, y * .45f) }; fig["minuto0"] = mao(160, 26) { y -> poli(22f, 4f, 28f, y * .5f, 25f, y + 18, 19f, y + 18, 16f, y * .5f) }
        fig["hora1"] = mao(104, 26) { y -> addRoundRect(19.5f, 4f, 24.5f, y + 18, 2.5f, 2.5f, Path.Direction.CW) }; fig["minuto1"] = mao(160, 26) { y -> addRoundRect(20.2f, 4f, 23.8f, y + 18, 1.8f, 1.8f, Path.Direction.CW) }
        fig["hora2"] = mao(104, 26) { y -> addRoundRect(15f, 4f, 29f, y + 12, 7f, 7f, Path.Direction.CW) }; fig["minuto2"] = mao(160, 26) { y -> addRoundRect(17f, 4f, 27f, y + 12, 5f, 5f, Path.Direction.CW) }
        fig["segundo"] = faz(44, 216) { k -> k.drawLine(22f, 3f, 22f, 214f, tinta(Color.WHITE, 2.6f)); k.drawCircle(22f, 176f, 8f, tinta(Color.WHITE)) }
        fun monta(cor: Int, fundo: String?, marca: String, m: Int, luaNo: Int = 12, h: Float = 10 + 8 / 60f, seg: Boolean = true) = faz(450, 450) { k -> k.clipPath(Path().apply { addCircle(225f, 225f, 225f, Path.Direction.CW) }); k.drawColor(Color.BLACK); fundo?.let { k.drawBitmap(fig[it]!!, 0f, 0f, null) }; k.drawBitmap(fig[marca]!!, 0f, 0f, null); val liso = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG); k.drawBitmap(fig["lua%02d".format(luaNo)]!!, null, RectF(186f, 98f, 264f, 176f), liso)
            fun t(s: String, x: Float, y: Float, tam: Float, c: Int, f: Boolean = true) = k.drawText(s, x, y, Desenho.tinta(c, tam, f))
        for ((x, y) in listOf(137f to 225f, 313f to 225f, 225f to 313f)) k.drawCircle(x, y, 39f, tinta(0xB0060A18.toInt()))
            t("6204", 137f, 223f, 24f, claro); t(tr("passos", "steps"), 137f, 244f, 15f, fraco, false); t("11", 225f, 311f, 24f, claro); t(tr("seg", "Mon"), 225f, 332f, 15f, fraco, false); val o = RectF(278f, 190f, 348f, 260f); k.drawArc(o, 0f, 360f, false, tinta(0xFF2B345C.toInt(), 5f)); k.drawArc(o, -90f, 288f, false, tinta(cor, 5f)); t("80", 313f, 233f, 22f, claro)
            fun gira(n: String, comp: Int, g: Float, c: Int? = null) { k.save(); k.rotate(g, 225f, 225f); k.drawBitmap(fig[n]!!, 203f, 225f - comp, Paint(liso).apply { c?.let { colorFilter = PorterDuffColorFilter(it, PorterDuff.Mode.SRC_IN) } }); k.restore() }
            gira("hora$m", 104, h * 30); gira("minuto$m", 160, h % 1 * 360); if (seg) gira("segundo", 176, 216f, cor) }
        val ambar = 0xFFF2A65A.toInt(); fig["preview"] = monta(ambar, "fundo_noite", "marcas_tracos", 0)
        fig.forEach { (n, b) -> File(d, "$n.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 95, it) } }
        val f = File("build/fotos/ponteiros${if (Idioma.en) "-en" else ""}").apply { mkdirs() }
        mapOf("1" to fig["preview"]!!, "2" to monta(ambar, "fundo_signos", "marcas_romanos", 0, 20), "3" to monta(0xFF63C7D8.toInt(), "fundo_aurora", "marcas_numeros", 2, 5), "4" to monta(0xFFE25C55.toInt(), null, "marcas_tracos", 1, 15), "5" to monta(0xFFB79BFF.toInt(), "fundo_noite", "marcas_romanos", 1, 24), "6" to monta(0xFF7FD48A.toInt(), "fundo_signos", "marcas_tracos", 2, 8)).forEach { (n, b) -> File(f, "$n.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 95, it) } }
        // Todo desenho citado no mostrador existe, e todo desenho criado é usado.
        val xml = File("../ponteiros/src/main/res/raw/watchface.xml").readText(); val usados = Regex("resource=\"([a-z]\\w*)\"").findAll(xml).map { it.groupValues[1] }.toSet(); assertEquals(fig.keys - "preview", usados)
    }
}
