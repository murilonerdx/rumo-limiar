package app.rumo

import android.graphics.*
import kotlin.math.*

object Cores { val DESTAQUES = listOf("Amanhecer" to 0xFFF2A65A.toInt(), "Lilás" to 0xFFB79CF2.toInt(), "Mar" to 0xFF5CC8C2.toInt(), "Rosa" to 0xFFF08FB0.toInt(), "Folha" to 0xFF93C86A.toInt())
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
        if (brilho) { p.shader = RadialGradient(x, y, r * 1.9f, intArrayOf(0x55D5DCF5, 0x00D5DCF5), floatArrayOf(.45f, 1f), Shader.TileMode.CLAMP); k.drawCircle(x, y, r * 1.9f, p); p.shader = null }
        p.color = 0xFF232A47.toInt(); k.drawCircle(x, y, r, p); val a = Path(); val c = cos(Math.toRadians(angulo)).toFloat() * r; val cresce = angulo < 180; val o = RectF(x - r, y - r, x + r, y + r)
        a.arcTo(o, -90f, 180f, true); val e = RectF(x - abs(c), y - r, x + abs(c), y + r); a.arcTo(e, 90f, if (c > 0) -180f else 180f); a.close()
        k.save(); if (cresce == sul) k.scale(-1f, 1f, x, y); p.color = Cores.LUA; k.drawPath(a, p); k.clipPath(a); if (cresce == sul) k.scale(-1f, 1f, x, y); p.color = 0x22404A70; for ((dx, dy, s) in MARES) k.drawCircle(x + dx * r, y + dy * r, s * r, p); k.restore() }
    private val MARES = listOf(Triple(-.35f, -.3f, .28f), Triple(.2f, -.42f, .2f), Triple(.38f, -.05f, .17f), Triple(-.45f, .2f, .22f), Triple(.05f, .55f, .13f))
    fun sol(k: Canvas, x: Float, y: Float, r: Float) { p.style = Paint.Style.FILL; p.shader = RadialGradient(x, y, r * 3.2f, intArrayOf(0x99FFD36B.toInt(), 0x00FFD36B), null, Shader.TileMode.CLAMP); k.drawCircle(x, y, r * 3.2f, p); p.shader = null; p.color = Cores.SOL; k.drawCircle(x, y, r, p) }

    /** Rosa dos ventos. [rumo] é para onde o topo do aparelho aponta. Sol e Lua entram na direção real em que estão. */
    fun rosa(k: Canvas, x: Float, y: Float, r: Float, rumo: Double, alvo: Double, cor: Int, sol: Posicao?, lua: Posicao?, certo: Boolean) {
        p.shader = RadialGradient(x, y, r, intArrayOf(Cores.mistura(0xFF1C2442.toInt(), cor, if (certo) .35f else .06f), 0xFF0E1326.toInt()), null, Shader.TileMode.CLAMP); p.style = Paint.Style.FILL; k.drawCircle(x, y, r, p); p.shader = null
        k.save(); k.rotate(-rumo.toFloat(), x, y); p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND
        for (g in 0 until 360 step 5) { val g45 = g % 45 == 0; p.color = if (g45) Cores.CLARO else 0xFF46507A.toInt(); p.strokeWidth = r * if (g45) .016f else .008f; k.save(); k.rotate(g.toFloat(), x, y); k.drawLine(x, y - r * .97f, x, y - r * if (g45) .89f else .93f, p); k.restore() }
        p.style = Paint.Style.FILL; val t = tinta(Cores.CLARO, r * .17f, true)
        for ((g, n) in listOf(0f to "N", 90f to "L", 180f to "S", 270f to "O")) { val a = Math.toRadians(g - 90.0); val px = x + cos(a).toFloat() * r * .74f; val py = y + sin(a).toFloat() * r * .74f; t.color = if (n == "N") 0xFFFF7A7A.toInt() else if (n == "L") cor else Cores.CLARO; k.save(); k.rotate(rumo.toFloat(), px, py); k.drawText(n, px, py + r * .06f, t); k.restore() }
        fun astro(q: Posicao, s: Boolean) { if (q.altura < -1) return; val a = Math.toRadians(q.azimute - 90); val px = x + cos(a).toFloat() * r * .52f; val py = y + sin(a).toFloat() * r * .52f; if (s) sol(k, px, py, r * .05f) else { p.color = Cores.LUA; k.drawCircle(px, py, r * .045f, p) } }
        sol?.let { astro(it, true) }; lua?.let { astro(it, false) }
        k.rotate(alvo.toFloat(), x, y); val s = Path().apply { moveTo(x, y - r * .62f); lineTo(x + r * .13f, y + r * .08f); lineTo(x, y - r * .02f); lineTo(x - r * .13f, y + r * .08f); close() }; p.color = cor; k.drawPath(s, p); k.restore()
        p.color = Cores.CLARO; k.drawPath(Path().apply { moveTo(x, y - r * .86f); lineTo(x - r * .045f, y - r * 1.0f); lineTo(x + r * .045f, y - r * 1.0f); close() }, p) }
}
