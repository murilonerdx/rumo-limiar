package app.rumo

import android.graphics.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.*
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.*
import kotlin.test.*
import org.w3c.dom.Element

/** Mostrador que calcula o céu sozinho. As contas testadas são as do próprio arquivo do mostrador. Depois de mudar, copie build/mapa para mapa/src/main/res/drawable-nodpi. */
@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @org.robolectric.annotation.Config(sdk = [33], qualifiers = "w225dp-h225dp-round-watch-xhdpi")
class MapaTest {
    private val res = File("../mapa/src/main/res"); private val texto = File(res, "raw/watchface.xml").readText(); private val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(res, "raw/watchface.xml")); private val z = ZoneId.of("America/Sao_Paulo")
    private val claro = 0xFFF2F4FF.toInt(); private val ambar = 0xFFF2A65A.toInt(); private val liso = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private fun Element.filhos() = (0 until childNodes.length).map { childNodes.item(it) }.filterIsInstance<Element>(); private fun todos(n: String) = doc.getElementsByTagName(n).let { l -> (0 until l.length).map { l.item(it) as Element } }
    private fun grupo(n: String) = todos("Group").first { it.getAttribute("name") == n }
    private fun giro(e: Element) = e.filhos().first { it.tagName == "Transform" }.getAttribute("value")

    /** Faz a conta como o relógio faz, só com os operadores que o mostrador usa. */
    private class Conta(val s: String, val dado: Map<String, Double>) { var i = 0
        fun faz(): Double { val v = escolha(); pula(); check(i == s.length) { "sobrou: ${s.drop(i).take(40)}" }; return v }
        private fun pula() { while (i < s.length && s[i] == ' ') i++ }
        private fun come(x: String): Boolean { pula(); return s.startsWith(x, i).also { if (it) i += x.length } }
        private fun escolha(): Double { val a = compara(); if (!come("?")) return a; val b = escolha(); check(come(":")); val c = escolha(); return if (a != 0.0) b else c }
        private fun compara(): Double { val a = soma(); return if (come(">=")) (if (a >= soma()) 1.0 else 0.0) else a }
        private fun soma(): Double { var a = vezes(); while (true) a = if (come("+")) a + vezes() else if (come("-")) a - vezes() else return a }
        private fun vezes(): Double { var a = valor(); while (true) a = if (come("*")) a * valor() else if (come("/")) a / valor() else if (come("%")) a % valor() else return a }
        private fun valor(): Double { pula(); if (come("-")) return -valor(); if (come("(")) return escolha().also { check(come(")")) }
            if (come("[")) { val f = s.indexOf(']', i); return dado.getValue(s.substring(i, f)).also { i = f + 1 } }
            val a = i; if (s[i].isLetter()) { while (s[i].isLetter()) i++; val n = s.substring(a, i); check(come("(")); val v = escolha(); check(come(")")); return when (n) { "sin" -> sin(v); "cos" -> cos(v); "atan" -> atan(v); "rad" -> Math.toRadians(v); "deg" -> Math.toDegrees(v); "abs" -> abs(v); "floor" -> floor(v); "round" -> round(v); else -> error(n) } }
            while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++; return s.substring(a, i).toDouble() } }
    private fun dados(q: ZonedDateTime) = mapOf("YEAR" to q.year.toDouble(), "DAY_OF_YEAR" to q.dayOfYear.toDouble(), "HOUR_0_23" to q.hour.toDouble(), "DAY_OF_WEEK" to q.dayOfWeek.value % 7 + 1.0)
    private fun conta(s: String, q: ZonedDateTime) = Conta(s, dados(q)).faz()
    /** Desenho escolhido pelas faixas de um grupo. */
    private fun figura(e: Element, q: ZonedDateTime): String { val c = e.filhos().first { it.tagName == "Condition" }; val ex = c.filhos().first().filhos().associate { it.getAttribute("name") to it.textContent }; val a = c.filhos().firstOrNull { it.tagName == "Compare" && conta(ex.getValue(it.getAttribute("expression")), q) != 0.0 } ?: c.filhos().last(); return (a.getElementsByTagName("Image").item(0) as Element).getAttribute("resource") }
    private val nomes = mapOf("sol" to Astro.SOL, "lua" to Astro.LUA, "mercurio" to Astro.MERCURIO, "venus" to Astro.VENUS, "marte" to Astro.MARTE, "jupiter" to Astro.JUPITER, "saturno" to Astro.SATURNO)
    private fun dif(a: Double, b: Double) = ((a - b) % 360 + 540) % 360 - 180
    private fun iluminada(q: ZonedDateTime) = conta(todos("Parameter").map { it.getAttribute("expression") }.first { it.startsWith("round(") }, q)

    @Test fun `ceu do mostrador bate com o do app`() { val pior = HashMap<String, Double>(); var q = ZonedDateTime.of(2026, 1, 1, 5, 0, 0, 0, z)
        while (q.year < 2036) { val ms = q.toInstant().toEpochMilli(); val sol = Astros.lon(Astro.SOL, ms)
            for ((n, a) in nomes) { val g = grupo("astro_$n"); val v = conta(giro(g), q); assertEquals(0.0, dif(v, -conta(giro(g.filhos().last()), q)), 1e-6); val certo = Astros.lon(a, ms); val e = abs(dif(270 - v, certo)); if ((n == "mercurio" || n == "venus") && abs(dif(certo, sol)) < 12) { assertTrue(e < 13, "$n $q $e"); continue }; pior[n] = max(pior[n] ?: 0.0, e) }
            val i = figura(grupo("lua"), q).drop(3).toInt(); val d = abs(dif(i * 360 / 29.53, Ceu.angulo(ms))); pior["fase"] = max(pior["fase"] ?: 0.0, d); pior["luz"] = max(pior["luz"] ?: 0.0, abs(iluminada(q) - Ceu.iluminada(ms) * 100))
            val lon = Astros.lon(Astro.LUA, ms); if (lon % 30 in 1.0..29.0) assertEquals((lon / 30).toInt(), figura(grupo("lua_agora"), q).drop(5).toInt(), "$q"); q = q.plusHours(53) }
        println("PIOR $pior"); assertTrue(pior.filterKeys { it in nomes }.values.all { it < 3 }, "$pior"); assertTrue(pior["fase"]!! < 18 && pior["luz"]!! < 2.5, "$pior") }

    private fun faz(w: Int, h: Int, f: (Canvas) -> Unit) = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { f(Canvas(it)) }
    private fun tinta(c: Int, traco: Float = 0f) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c; if (traco > 0) { style = Paint.Style.STROKE; strokeWidth = traco } }
    private val fogo = intArrayOf(0xFFFF9A7A.toInt(), 0xFF9CDB92.toInt(), 0xFFFFDC85.toInt(), 0xFF86C2FF.toInt())
    private fun marcas(l: List<String>, tam: Float, f: Typeface) = faz(450, 450) { k -> val p = tinta(claro).apply { textSize = tam; textAlign = Paint.Align.CENTER; typeface = f; setShadowLayer(5f, 0f, 1f, 0xE0000000.toInt()) }; l.forEachIndexed { i, s -> val a = Math.toRadians(i * 30.0 - 90); val c = Rect(); p.getTextBounds(s, 0, s.length, c); k.drawText(s, (225 + cos(a) * 138).toFloat(), (225 + sin(a) * 138).toFloat() - c.exactCenterY(), p) } }
    private fun figuras(): Map<String, Bitmap> { val m = LinkedHashMap<String, Bitmap>()
        m["ceu"] = faz(450, 450) { k -> val p = tinta(claro); p.shader = RadialGradient(225f, 130f, 330f, intArrayOf(0xFF2A3478.toInt(), 0xFF121945.toInt(), 0xFF05070F.toInt()), floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP); k.drawCircle(225f, 225f, 225f, p); p.shader = null
            val r = java.util.Random(11); repeat(80) { val a = r.nextDouble() * 2 * PI; val d = sqrt(r.nextDouble()) * 188; p.color = Color.WHITE; p.alpha = 40 + r.nextInt(130); k.drawCircle((225 + cos(a) * d).toFloat(), (225 + sin(a) * d).toFloat(), .7f + r.nextFloat() * 1.2f, p) }
            for (i in 0..11) { k.drawArc(RectF(16f, 16f, 434f, 434f), 180f - i * 30 - 29.4f, 28.8f, false, tinta(fogo[i % 4], 31f).apply { alpha = 75 }); val a = Math.toRadians(165.0 - i * 30); Glifos.signo(k, i, (225 + cos(a) * 209).toFloat(), (225 + sin(a) * 209).toFloat(), 27f, fogo[i % 4]) }
            k.drawCircle(225f, 225f, 193f, tinta(0xFF6C78B8.toInt(), 1.5f)); for (i in 0 until 60) { val a = Math.toRadians(i * 6.0); val g = i % 5 == 0; k.drawCircle((225 + cos(a) * 187).toFloat(), (225 + sin(a) * 187).toFloat(), if (g) 2.4f else 1.1f, tinta(if (g) claro else 0x90AAB4DC.toInt())) } }
        m["numeros"] = marcas((0..11).map { if (it == 0) "12" else "$it" }, 38f, Typeface.create("sans-serif-medium", Typeface.NORMAL)); m["romanos"] = marcas(listOf("XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI"), 31f, Typeface.create("serif", Typeface.BOLD))
        for (i in 0..28) m["lua%02d".format(i)] = faz(132, 132) { Desenho.lua(it, 66f, 66f, 63f, i * 360 / 29.53, true, false) }
        for ((n, a) in nomes) m["astro_$n"] = faz(68, 68) { k -> k.drawCircle(34f, 34f, 32f, tinta(0xFF0A0F26.toInt())); k.drawCircle(34f, 34f, 32f, tinta(Desenho.corDe(a), 2.5f)); Glifos.astro(k, a, 34f, 34f, 44f, Cores.mistura(Desenho.corDe(a), Color.WHITE, .2f)) }
        for (i in 0..11) m["signo%02d".format(i)] = faz(64, 64) { Glifos.signo(it, i, 32f, 32f, 54f, fogo[i % 4]) }; return m }
    private fun poe(b: Bitmap, f: File) { f.parentFile!!.mkdirs(); f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }

    @Test fun `figuras e fotos do mostrador com o mapa`() { val fig = figuras(); fig.forEach { (n, b) -> poe(b, File("build/mapa/$n.png")) }; val c = Config().apply { lat = -23.5613; lon = -46.6560 }; val l = if (Idioma.en) Locale.ENGLISH else Locale("pt", "BR")
        fun peca(n: String) = fig[n] ?: BitmapFactory.decodeFile("$res/drawable-nodpi/$n.png")!!
        fun monta(q: ZonedDateTime, app: Boolean, marca: String = "numeros", m: Int = 0, cor: Int = ambar) = faz(450, 450) { k -> val ms = q.toInstant().toEpochMilli(); k.drawBitmap(fig["ceu"]!!, 0f, 0f, null)
            for (n in Regex("name=\"astro_(\\w+)\"").findAll(texto).map { it.groupValues[1] }) { k.save(); val g = conta(giro(grupo("astro_$n")), q).toFloat(); k.rotate(g, 225f, 225f); k.rotate(-g, 225f, 50f); k.drawBitmap(fig["astro_$n"]!!, null, RectF(208f, 33f, 242f, 67f), liso); k.restore() }
            k.drawBitmap(fig[marca]!!, 0f, 0f, null); k.drawBitmap(fig[figura(grupo("lua"), q)]!!, null, RectF(181f, 106f, 269f, 194f), liso)
            for ((x, y) in listOf(143f to 225f, 307f to 225f, 225f to 307f)) { k.drawCircle(x, y, 41f, tinta(0xFF0A0F26.toInt())); k.drawCircle(x, y, 41f, tinta(0xFF2B345C.toInt(), 1.5f)) }
            fun t(s: String, x: Float, y: Float, tam: Float, f: Boolean = true) = Desenho.escreve(k, s, x, y, 76f, Desenho.tinta(if (f) claro else 0xFFAAB4DC.toInt(), tam, f))
            fun ic(n: String, x: Float, y: Float, d: Float) = k.drawBitmap(fig[n]!!, null, RectF(x - d / 2, y, x + d / 2, y + d), liso)
            if (app) { val h = Dados.horas(c, ms, z).first(); Glifos.astro(k, Astro.de(h.planeta), 143f, 210f, 34f, cor); t(tr("até ${Dados.hm(h.fim, z)}", "until ${Dados.hm(h.fim, z)}"), 143f, 248f, 17f); t("${Magia.mansao(ms, c.escola).numero}ª", 225f, 304f, 27f); t(tr("mansão", "mansion"), 225f, 329f, 17f, false) }
            else { ic(figura(grupo("dia"), q), 143f, 192f, 38f); t(q.format(java.time.format.DateTimeFormatter.ofPattern("EEE", l)), 143f, 249f, 18f); t("${q.dayOfMonth}", 225f, 306f, 32f); t(q.format(java.time.format.DateTimeFormatter.ofPattern("MMM", l)), 225f, 329f, 18f, false) }
            ic(figura(grupo("lua_agora"), q), 307f, 191f, 32f); t("${iluminada(q).toInt()}%", 307f, 247f, 22f); val h = q.hour % 12 + q.minute / 60f
            fun gira(f: String, comp: Int, g: Float, x: Int? = null) { k.save(); k.rotate(g, 225f, 225f); k.drawBitmap(peca(f), 203f, 225f - comp, Paint(liso).apply { x?.let { colorFilter = PorterDuffColorFilter(it, PorterDuff.Mode.SRC_IN) } }); k.restore() }
            gira("hora$m", 104, h * 30); gira("minuto$m", 160, q.minute * 6f); gira("segundo", 176, 216f, cor) }
        fun em(a: Int, m: Int, d: Int, h: Int, n: Int) = ZonedDateTime.of(a, m, d, h, n, 0, 0, z)
        val p = monta(em(2026, 12, 28, 10, 8), true); poe(p, File("build/mapa/preview.png")); val d = File("build/fotos/mapa${if (Idioma.en) "-en" else ""}"); poe(p, File(d, "1.png")); poe(monta(em(2026, 12, 28, 16, 17), false), File(d, "2.png")); poe(monta(em(2027, 6, 15, 13, 50), true, "romanos", 2, 0xFF63C7D8.toInt()), File(d, "3.png"))
        val usados = Regex("resource=\"([a-z]\\w*)\"").findAll(texto).map { it.groupValues[1] }.toSet(); val outros = setOf("hora0", "hora1", "hora2", "minuto0", "minuto1", "minuto2", "segundo"); assertEquals(fig.keys + outros, usados)
        val rotulos = todos("*").map { it.getAttribute("displayName") }.filter { it.isNotEmpty() }.toSet(); for (v in listOf("values", "values-pt")) for (n in rotulos) assertTrue("name=\"$n\"" in File(res, "$v/textos.xml").readText(), "$v $n")
        val man = File("src/main/AndroidManifest.xml").readText(); for (n in Regex("app\\.rumo/app\\.rumo\\.(\\w+)").findAll(texto).map { it.groupValues[1] }) assertTrue(".$n\"" in man, n); assertTrue("app.rumo.mapa" in man) }
    @Test fun `mostrador em ingles`() = Ingles2.roda { `figuras e fotos do mostrador com o mapa`() }
}
