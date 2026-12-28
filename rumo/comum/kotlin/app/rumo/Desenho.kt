package app.rumo

import android.graphics.*
import kotlin.math.*

object Cores { val DESTAQUES get() = listOf(tr("Amanhecer", "Dawn") to 0xFFF2A65A.toInt(), tr("Lilás", "Lilac") to 0xFFB79CF2.toInt(), tr("Mar", "Sea") to 0xFF5CC8C2.toInt(), tr("Rosa", "Rose") to 0xFFF08FB0.toInt(), tr("Folha", "Leaf") to 0xFF93C86A.toInt())
    const val CLARO = 0xFFE8ECFF.toInt(); const val FRACO = 0xFF9AA5CC.toInt(); const val FUNDO = 0xFF0B0E1A.toInt(); const val CARTAO = 0xFF161C33.toInt(); const val SOL = 0xFFFFD36B.toInt(); const val LUA = 0xFFD5DCF5.toInt()
    fun destaque(c: Config) = DESTAQUES[c.cor.coerceIn(0, DESTAQUES.size - 1)].second
    fun mistura(a: Int, b: Int, f: Float): Int { fun k(s: Int) = (((a shr s) and 255) * (1 - f) + ((b shr s) and 255) * f).toInt() shl s
        return k(24) or k(16) or k(8) or k(0) } }
object Desenho {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    fun tinta(cor: Int, tam: Float = 0f, forte: Boolean = false, centro: Boolean = true) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cor; textSize = tam; textAlign = if (centro) Paint.Align.CENTER else Paint.Align.LEFT; typeface = Typeface.create("sans-serif${if (forte) "-medium" else ""}", Typeface.NORMAL) }
    /** Escreve encolhendo o que não couber na largura. */
    fun escreve(k: Canvas, t: String, x: Float, y: Float, larg: Float, q: Paint) { val s = q.textSize; val w = q.measureText(t); if (w > larg) q.textSize = s * larg / w; k.drawText(t, x, y, q); q.textSize = s }
    /** Lua com a fase de agora. No hemisfério sul o lado aceso é o contrário do norte. */
    fun lua(k: Canvas, x: Float, y: Float, r: Float, angulo: Double, sul: Boolean, brilho: Boolean = true) { p.style = Paint.Style.FILL
        if (brilho) { p.alpha = 255; p.shader = RadialGradient(x, y, r * 1.9f, intArrayOf(0x55D5DCF5, 0x00D5DCF5), floatArrayOf(.45f, 1f), Shader.TileMode.CLAMP); k.drawCircle(x, y, r * 1.9f, p); p.shader = null }
        p.color = 0xFF232A47.toInt(); k.drawCircle(x, y, r, p); val a = Path(); val c = cos(Math.toRadians(angulo)).toFloat() * r; val cresce = angulo < 180; val o = RectF(x - r, y - r, x + r, y + r)
        a.arcTo(o, -90f, 180f, true); val e = RectF(x - abs(c), y - r, x + abs(c), y + r); a.arcTo(e, 90f, if (c > 0) -180f else 180f); a.close()
        k.save(); if (cresce == sul) k.scale(-1f, 1f, x, y); p.color = Cores.LUA; k.drawPath(a, p); k.clipPath(a); if (cresce == sul) k.scale(-1f, 1f, x, y); p.color = 0x22404A70; for ((dx, dy, s) in MARES) k.drawCircle(x + dx * r, y + dy * r, s * r, p); k.restore() }
    private val MARES = listOf(Triple(-.35f, -.3f, .28f), Triple(.2f, -.42f, .2f), Triple(.38f, -.05f, .17f), Triple(-.45f, .2f, .22f), Triple(.05f, .55f, .13f))
    fun sol(k: Canvas, x: Float, y: Float, r: Float) { p.style = Paint.Style.FILL; p.alpha = 255; p.shader = RadialGradient(x, y, r * 3.2f, intArrayOf(0x99FFD36B.toInt(), 0x00FFD36B), null, Shader.TileMode.CLAMP); k.drawCircle(x, y, r * 3.2f, p); p.shader = null; p.color = Cores.SOL; k.drawCircle(x, y, r, p) }

    /** Rosa dos ventos. [rumo] é para onde o topo do aparelho aponta. Sol e Lua entram na direção real em que estão. */
    fun rosa(k: Canvas, x: Float, y: Float, r: Float, rumo: Double, alvo: Double, cor: Int, sol: Posicao?, lua: Posicao?, certo: Boolean) {
        p.alpha = 255; p.shader = RadialGradient(x, y, r, intArrayOf(Cores.mistura(0xFF1C2442.toInt(), cor, if (certo) .35f else .06f), 0xFF0E1326.toInt()), null, Shader.TileMode.CLAMP); p.style = Paint.Style.FILL; k.drawCircle(x, y, r, p); p.shader = null
        k.save(); k.rotate(-rumo.toFloat(), x, y); p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND
        for (g in 0 until 360 step 5) { val g45 = g % 45 == 0; p.color = if (g45) Cores.CLARO else 0xFF46507A.toInt(); p.strokeWidth = r * if (g45) .016f else .008f; k.save(); k.rotate(g.toFloat(), x, y); k.drawLine(x, y - r * .97f, x, y - r * if (g45) .89f else .93f, p); k.restore() }
        p.style = Paint.Style.FILL; val t = tinta(Cores.CLARO, r * .17f, true)
        for ((g, n) in listOf(0f to "N", 90f to tr("L", "E"), 180f to "S", 270f to tr("O", "W"))) { val a = Math.toRadians(g - 90.0); val px = x + cos(a).toFloat() * r * .74f; val py = y + sin(a).toFloat() * r * .74f; t.color = if (n == "N") 0xFFFF7A7A.toInt() else if (n == "L") cor else Cores.CLARO; k.save(); k.rotate(rumo.toFloat(), px, py); k.drawText(n, px, py + r * .06f, t); k.restore() }
        fun astro(q: Posicao, s: Boolean) { if (q.altura < -1) return; val a = Math.toRadians(q.azimute - 90); val px = x + cos(a).toFloat() * r * .52f; val py = y + sin(a).toFloat() * r * .52f; if (s) sol(k, px, py, r * .05f) else { p.color = Cores.LUA; k.drawCircle(px, py, r * .045f, p) } }
        sol?.let { astro(it, true) }; lua?.let { astro(it, false) }
        k.rotate(alvo.toFloat(), x, y); val s = Path().apply { moveTo(x, y - r * .62f); lineTo(x + r * .13f, y + r * .08f); lineTo(x, y - r * .02f); lineTo(x - r * .13f, y + r * .08f); close() }; p.color = cor; k.drawPath(s, p); k.restore()
        p.color = Cores.CLARO; k.drawPath(Path().apply { moveTo(x, y - r * .86f); lineTo(x - r * .045f, y - r * 1.0f); lineTo(x + r * .045f, y - r * 1.0f); close() }, p) }

    fun corDe(q: Planeta) = when (q) { Planeta.SATURNO -> 0xFF9A93A8.toInt(); Planeta.JUPITER -> 0xFF6FA8FF.toInt(); Planeta.MARTE -> 0xFFFF6B5E.toInt(); Planeta.SOL -> Cores.SOL; Planeta.VENUS -> 0xFF7FD48A.toInt(); Planeta.MERCURIO -> 0xFFC79BFF.toInt(); Planeta.LUA -> Cores.LUA }
    fun corDe(q: Astro) = q.planeta?.let(::corDe) ?: when (q) { Astro.URANO -> 0xFF63D8D8.toInt(); Astro.NETUNO -> 0xFF7D8CFF.toInt(); Astro.PLUTAO -> 0xFFC2705A.toInt(); else -> Cores.FRACO }
    private val ELEM = intArrayOf(0xFFFF8A65.toInt(), 0xFF9CCC7A.toInt(), 0xFFFFD98A.toInt(), 0xFF6FB6FF.toInt()); private val ASPECTO = mapOf(Aspecto.SEXTIL to 0xFF5CC8C2.toInt(), Aspecto.TRIGONO to 0xFF5C9DF2.toInt(), Aspecto.QUADRATURA to 0xFFE0655C.toInt(), Aspecto.OPOSICAO to 0xFFD9824A.toInt())
    /** Chama calma: balança devagar, sem piscar. [y] é a base e [h] a altura. */
    fun chama(k: Canvas, x: Float, y: Float, h: Float, t: Double, p: Paint) { val vento = (sin(t * .9) * .05 + sin(t * .37) * .04).toFloat() * h; val a = h * (1 + .025f * sin(t * .7).toFloat())
        fun gota(e: Float, f: Float) = Path().apply { moveTo(x, y); cubicTo(x - h * .34f * e, y - a * .08f, x - h * .24f * e, y - a * .5f * f, x + vento * f, y - a * f); cubicTo(x + h * .24f * e, y - a * .5f * f, x + h * .34f * e, y - a * .08f, x, y); close() }
        p.alpha = 255; p.shader = LinearGradient(x, y - a, x, y, intArrayOf(0xFFFF9A3C.toInt(), 0xFFFFC65A.toInt(), 0xFFE8793A.toInt()), null, Shader.TileMode.CLAMP); k.drawPath(gota(1f, 1f), p); p.alpha = 255; p.shader = LinearGradient(x, y - a * .65f, x, y, 0xFFFFF3C4.toInt(), 0x88FFD98A.toInt(), Shader.TileMode.CLAMP); k.drawPath(gota(.55f, .62f), p); p.shader = null }
    /** Roda do mapa: ascendente à esquerda, signos em sentido anti-horário. [foco] destaca um astro e seus aspectos. */
    fun roda(k: Canvas, x: Float, y: Float, r: Float, m: Mapa24, cor: Int, foco: Astro?, miolo: Float = 0f, arco: Pair<Double, Double>? = null) { fun em(g: Double, d: Float): PointF { val a = Math.toRadians(180 - (g - m.asc)); return PointF(x + cos(a).toFloat() * d, y + sin(a).toFloat() * d) }
        p.style = Paint.Style.FILL; p.alpha = 255; p.shader = RadialGradient(x, y, r, intArrayOf(0xFF1D2547.toInt(), 0xFF0E1326.toInt()), null, Shader.TileMode.CLAMP); k.drawCircle(x, y, r, p); p.shader = null
        val f = r * .81f; p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.BUTT
        for (i in 0..11) { val a = (180 - (i * 30 - m.asc)).toFloat(); p.color = (ELEM[i % 4] and 0xFFFFFF) or 0x38000000; p.strokeWidth = r - f; val q = (r + f) / 2; k.drawArc(RectF(x - q, y - q, x + q, y + q), a, -29.2f, false, p); val g = em(i * 30 + 15.0, q); Glifos.signo(k, i, g.x, g.y, r * .115f, ELEM[i % 4])
            p.strokeWidth = r * .005f; p.color = 0x55FFFFFF; val s = em(i * 30.0, r); val e = em(i * 30.0, r * .46f); k.drawLine(s.x, s.y, e.x, e.y, p) }
        if (arco != null) { val a = (180 - (arco.first - m.asc)).toFloat(); val q = (r + r * .46f) / 2; p.color = 0x66FFF1C8; p.strokeWidth = r * .54f; k.drawArc(RectF(x - q, y - q, x + q, y + q), a, -arco.second.toFloat(), false, p) }
        p.color = 0x40FFFFFF; p.strokeWidth = r * .006f; k.drawCircle(x, y, r * .46f, p)
        for (c in m.contatos) { val q = ASPECTO[c.tipo] ?: continue; val meu = foco == null || c.a == foco || c.b == foco; val a = em(m.astros.first { it.astro == c.a }.lon, r * .46f); val b = em(m.astros.first { it.astro == c.b }.lon, r * .46f); p.color = (q and 0xFFFFFF) or (if (meu) 0xD0000000.toInt() else 0x28000000); p.strokeWidth = r * if (meu) .011f else .006f; k.drawLine(a.x, a.y, b.x, b.y, p) }
        if (miolo > 0) { p.style = Paint.Style.FILL; p.color = 0xE60E1326.toInt(); k.drawCircle(x, y, r * miolo, p); p.style = Paint.Style.STROKE }
        for ((g, n) in listOf(m.asc to "ASC", m.meio to "MC")) { val a = em(g, f); val b = em(g, r * .46f); p.color = cor; p.strokeWidth = r * .014f; k.drawLine(a.x, a.y, b.x, b.y, p); val o = em(g + if (n == "ASC") 7.0 else 6.0, r * .56f); k.drawText(n, o.x, o.y + r * .02f, tinta(cor, r * .062f, true)) }
        val l = m.astros.sortedBy { it.lon }; val v = afasta(l, 12.5)
        l.forEachIndexed { i, a -> val t = em(a.lon, f); val t2 = em(a.lon, f - r * .04f); val c = corDe(a.astro); p.style = Paint.Style.STROKE; p.color = c; p.strokeWidth = r * .012f; k.drawLine(t.x, t.y, t2.x, t2.y, p); val g = em(v[i], r * .66f); if (a.astro == foco) { p.style = Paint.Style.FILL; p.color = 0x44FFFFFF; k.drawCircle(g.x, g.y, r * .085f, p) }; Glifos.astro(k, a.astro, g.x, g.y, r * .105f, c); if (a.retro) k.drawText("R", g.x + r * .072f, g.y + r * .065f, tinta(0xFFFF9A8A.toInt(), r * .055f, true)) } }
    /** Céu estrelado com o mapa de agora na borda e o meio livre, para o mostrador e a tela inicial. */
    fun fundoMapa(k: Canvas, x: Float, y: Float, r: Float, m: Mapa24, cor: Int) { fun em(g: Double, d: Float): PointF { val a = Math.toRadians(180 - (g - m.asc)); return PointF(x + cos(a).toFloat() * d, y + sin(a).toFloat() * d) }
        p.style = Paint.Style.FILL; p.alpha = 255; p.shader = RadialGradient(x, y - r * .35f, r * 1.4f, intArrayOf(0xFF232B66.toInt(), 0xFF10163A.toInt(), 0xFF05070F.toInt()), floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP); k.drawCircle(x, y, r, p); p.shader = null
        val s = java.util.Random(11); repeat(70) { val a = s.nextDouble() * 2 * PI; val q = sqrt(s.nextDouble()) * r * .84; p.color = Color.WHITE; p.alpha = 30 + s.nextInt(120); k.drawCircle((x + cos(a) * q).toFloat(), (y + sin(a) * q).toFloat(), r * (.003f + s.nextFloat() * .005f), p) }
        val f = r * .85f; val q = (r + f) / 2; p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.BUTT; p.color = 0xB0060919.toInt(); p.strokeWidth = r - f; k.drawCircle(x, y, q, p)
        for (i in 0..11) { val b = em(i * 30.0, r); val c = em(i * 30.0, f); p.color = 0x50C9D2F5; p.strokeWidth = r * .006f; k.drawLine(b.x, b.y, c.x, c.y, p); val g = em(i * 30 + 15.0, q); Glifos.signo(k, i, g.x, g.y, r * .105f, mistura(ELEM[i % 4], 0xFFDDE3FA.toInt(), .25f)) }
        p.color = cor; p.alpha = 170; p.strokeWidth = r * .008f; k.drawCircle(x, y, f, p); val d = r * .6f; p.color = 0x30C9D2F5; p.strokeWidth = r * .005f; k.drawCircle(x, y, d, p)
        for (c in m.contatos) { val t = ASPECTO[c.tipo] ?: continue; val a = em(m.astros.first { it.astro == c.a }.lon, d); val b = em(m.astros.first { it.astro == c.b }.lon, d); p.color = (t and 0xFFFFFF) or 0x48000000; p.strokeWidth = r * .007f; k.drawLine(a.x, a.y, b.x, b.y, p) }
        for (g in listOf(m.asc, m.meio)) { val a = em(g, f - r * .055f); val b = em(g - 2.2, f); val c = em(g + 2.2, f); p.style = Paint.Style.FILL; p.color = cor; k.drawPath(Path().apply { moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); close() }, p) }
        val l = m.astros.sortedBy { it.lon }; val v = afasta(l, 11.0); l.forEachIndexed { i, a -> val t = em(a.lon, f); val u = em(a.lon, f - r * .035f); val c = corDe(a.astro); p.style = Paint.Style.STROKE; p.color = c; p.strokeWidth = r * .014f; k.drawLine(t.x, t.y, u.x, u.y, p); val g = em(v[i], r * .73f); Glifos.astro(k, a.astro, g.x, g.y, r * .12f, mistura(c, Color.WHITE, .15f)) }; p.alpha = 255 }
    /** Separa os símbolos que ficariam um em cima do outro. */
    private fun afasta(l: List<Lugarceu>, min: Double): DoubleArray { val v = l.map { it.lon }.toDoubleArray(); repeat(60) { for (i in v.indices) { val j = (i + 1) % v.size; val d = Ceu.volta(v[j] - v[i]).let { if (it > 180) it - 360 else it }; if (d < min) { val e = (min - d) / 4; v[i] -= e; v[j] += e } } }; return v }
    /** Anel com as 24 horas planetárias do dia. A de agora fica em destaque e o topo é o nascer do sol. */
    fun anelHoras(k: Canvas, x: Float, y: Float, r: Float, l: List<HoraPlanetaria>, agora: Long, fino: Float = 1f) { if (l.isEmpty()) return; val a0 = l.first().ini; val tudo = (l.last().fim - a0).toFloat(); p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.BUTT
        for (h in l) { val s = agora >= h.ini && agora < h.fim; val e = r * fino * if (s) .12f else .06f; p.strokeWidth = e; p.color = corDe(h.planeta).let { if (s) it else mistura(it, if (h.dia) 0xFF2A3156.toInt() else 0xFF0E1326.toInt(), .55f) }; val q = r - e / 2; k.drawArc(RectF(x - q, y - q, x + q, y + q), -90 + 360 * (h.ini - a0) / tudo, 360 * (h.fim - h.ini) / tudo - 1.4f, false, p) }
        val g = Math.toRadians(-90 + 360.0 * (agora - a0) / tudo); p.style = Paint.Style.FILL; p.color = Color.WHITE; k.drawCircle(x + cos(g).toFloat() * r * (1 - .16f * fino), y + sin(g).toFloat() * r * (1 - .16f * fino), r * .022f, p) }
    private fun mistura(a: Int, b: Int, f: Float) = Cores.mistura(a, b, f)
    private val tons = listOf(-18.0 to (0xFF070A18 to 0xFF141B3D), -8.0 to (0xFF101638 to 0xFF4A3A6B), -1.0 to (0xFF2C2B66 to 0xFFE8825A), 6.0 to (0xFF4A78B8 to 0xFFF6C58A), 20.0 to (0xFF2F7CC4 to 0xFFA8D8F0))
    /** O céu do lugar neste minuto: cor pela altura do Sol, Sol e Lua onde estão, estrelas e janelas acesas à noite. */
    fun paisagem(k: Canvas, w: Float, h: Float, agora: Long, lat: Double, lon: Double, dp: Float) { val s = Ceu.sol(agora, lat, lon); val l = Ceu.posLua(agora, lat, lon); val i = tons.indexOfLast { it.first <= s.altura }.coerceIn(0, tons.size - 2); val f = ((s.altura - tons[i].first) / (tons[i + 1].first - tons[i].first)).coerceIn(0.0, 1.0).toFloat()
        val alto = Cores.mistura(tons[i].second.first.toInt(), tons[i + 1].second.first.toInt(), f); val baixo = Cores.mistura(tons[i].second.second.toInt(), tons[i + 1].second.second.toInt(), f); 
        p.style = Paint.Style.FILL; p.alpha = 255; p.shader = LinearGradient(0f, 0f, 0f, h * .9f, alto, baixo, Shader.TileMode.CLAMP); k.drawRect(0f, 0f, w, h, p); p.shader = null
        val noite = ((-s.altura - 3) / 10).coerceIn(0.0, 1.0).toFloat(); val r = java.util.Random(7); if (noite > 0) repeat(90) { val x = r.nextFloat() * w; val y = r.nextFloat() * h * .66f; val t = r.nextFloat(); p.color = Color.argb((noite * (90 + 130 * t)).toInt(), 235, 240, 255); k.drawCircle(x, y, (.5f + t) * dp, p) }
        // Olhando para o norte no sul do mundo, o leste fica à direita; no norte do mundo, à esquerda.
        fun lugar(q: Posicao): Pair<Float, Float> { val a = Math.toRadians(q.azimute); val lado = (sin(a) * cos(Math.toRadians(q.altura))).toFloat() * if (lat < 0) 1 else -1; return w * (.5f + .4f * lado) to h * (.74f - .5f * (q.altura / 90).toFloat()) }
        if (l.altura > -3) { val (x, y) = lugar(l); Desenho.lua(k, x, y, 19 * dp, Ceu.angulo(agora), lat < 0, noite > .3f) }; if (s.altura > -4) { val (x, y) = lugar(s); Desenho.sol(k, x, y, 17 * dp) }
        val morro = Path().apply { moveTo(0f, h); lineTo(0f, h * .78f); cubicTo(w * .25f, h * .66f, w * .4f, h * .86f, w * .62f, h * .76f); cubicTo(w * .8f, h * .68f, w * .9f, h * .76f, w, h * .74f); lineTo(w, h); close() }; p.color = Cores.mistura(baixo, 0xFF0B0E1A.toInt(), .62f); k.drawPath(morro, p)
        val b = java.util.Random(11); var x = -6 * dp; val casa = Cores.mistura(baixo, 0xFF0B0E1A.toInt(), .84f); while (x < w) { val l0 = (16 + b.nextInt(20)) * dp; val a = (22 + b.nextInt(44)) * dp; p.color = casa; k.drawRect(x, h - a, x + l0, h, p); var y = h - a + 6 * dp; while (y < h - 6 * dp) { var j = x + 4 * dp; while (j < x + l0 - 5 * dp) { if (b.nextFloat() < .45f) { p.color = Color.argb((40 + 190 * noite).toInt(), 255, 205, 120); k.drawRect(j, y, j + 3 * dp, y + 4 * dp, p) }; j += 7 * dp }; y += 9 * dp }; x += l0 + 3 * dp }
    }
}
