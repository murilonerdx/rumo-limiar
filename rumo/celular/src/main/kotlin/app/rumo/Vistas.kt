package app.rumo

import android.content.Context
import android.graphics.*
import android.view.View
import java.time.*
import kotlin.math.*

/** O céu do seu lugar, neste minuto: cor pela altura do Sol, Sol e Lua onde estão, estrelas e janelas acesas à noite. */
class Cena(c: Context) : View(c) {
    var cfg = Config(); var agora = System.currentTimeMillis(); var nome = ""; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val dp = resources.displayMetrics.density; private val sp = resources.displayMetrics.scaledDensity
    private val z get() = ZoneId.systemDefault()
    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(MeasureSpec.getSize(w), (270 * dp + 50 * (sp - dp)).toInt())
    private val tons = listOf(-18.0 to (0xFF070A18 to 0xFF141B3D), -8.0 to (0xFF101638 to 0xFF4A3A6B), -1.0 to (0xFF2C2B66 to 0xFFE8825A), 6.0 to (0xFF4A78B8 to 0xFFF6C58A), 20.0 to (0xFF2F7CC4 to 0xFFA8D8F0))
    override fun onDraw(k: Canvas) { val w = width.toFloat(); val h = height.toFloat(); val s = Ceu.sol(agora, cfg.lat, cfg.lon); val l = Ceu.posLua(agora, cfg.lat, cfg.lon); val i = tons.indexOfLast { it.first <= s.altura }.coerceIn(0, tons.size - 2); val f = ((s.altura - tons[i].first) / (tons[i + 1].first - tons[i].first)).coerceIn(0.0, 1.0).toFloat()
        val alto = Cores.mistura(tons[i].second.first.toInt(), tons[i + 1].second.first.toInt(), f); val baixo = Cores.mistura(tons[i].second.second.toInt(), tons[i + 1].second.second.toInt(), f); k.save(); k.clipPath(Path().apply { addRoundRect(0f, 0f, w, h, 28 * dp, 28 * dp, Path.Direction.CW) })
        p.style = Paint.Style.FILL; p.shader = LinearGradient(0f, 0f, 0f, h * .9f, alto, baixo, Shader.TileMode.CLAMP); k.drawRect(0f, 0f, w, h, p); p.shader = null
        val noite = ((-s.altura - 3) / 10).coerceIn(0.0, 1.0).toFloat(); val r = java.util.Random(7); if (noite > 0) repeat(90) { val x = r.nextFloat() * w; val y = r.nextFloat() * h * .66f; val t = r.nextFloat(); p.color = Color.argb((noite * (90 + 130 * t)).toInt(), 235, 240, 255); k.drawCircle(x, y, (.5f + t) * dp, p) }
        // Olhando para o norte no sul do mundo, o leste fica à direita; no norte do mundo, à esquerda.
        fun lugar(q: Posicao): Pair<Float, Float> { val a = Math.toRadians(q.azimute); val lado = (sin(a) * cos(Math.toRadians(q.altura))).toFloat() * if (cfg.lat < 0) 1 else -1; return w * (.5f + .4f * lado) to h * (.74f - .5f * (q.altura / 90).toFloat()) }
        if (l.altura > -3) { val (x, y) = lugar(l); Desenho.lua(k, x, y, 19 * dp, Ceu.angulo(agora), cfg.lat < 0, noite > .3f) }; if (s.altura > -4) { val (x, y) = lugar(s); Desenho.sol(k, x, y, 17 * dp) }
        val morro = Path().apply { moveTo(0f, h); lineTo(0f, h * .78f); cubicTo(w * .25f, h * .66f, w * .4f, h * .86f, w * .62f, h * .76f); cubicTo(w * .8f, h * .68f, w * .9f, h * .76f, w, h * .74f); lineTo(w, h); close() }; p.color = Cores.mistura(baixo, 0xFF0B0E1A.toInt(), .62f); k.drawPath(morro, p)
        val b = java.util.Random(11); var x = -6 * dp; val casa = Cores.mistura(baixo, 0xFF0B0E1A.toInt(), .84f); while (x < w) { val l0 = (16 + b.nextInt(20)) * dp; val a = (22 + b.nextInt(44)) * dp; p.color = casa; k.drawRect(x, h - a, x + l0, h, p); var y = h - a + 6 * dp; while (y < h - 6 * dp) { var j = x + 4 * dp; while (j < x + l0 - 5 * dp) { if (b.nextFloat() < .45f) { p.color = Color.argb((40 + 190 * noite).toInt(), 255, 205, 120); k.drawRect(j, y, j + 3 * dp, y + 4 * dp, p) }; j += 7 * dp }; y += 9 * dp }; x += l0 + 3 * dp }
        val q = Instant.ofEpochMilli(agora).atZone(z); val claro = Desenho.tinta(Color.WHITE, 50 * sp, false, false).apply { typeface = Typeface.create("sans-serif-light", Typeface.NORMAL); setShadowLayer(8 * dp, 0f, 1 * dp, 0x88000000.toInt()) }; val m = 22 * dp; var y = m + 14 * sp
        val t = Desenho.tinta(Color.WHITE, 15 * sp, true, false).apply { setShadowLayer(6 * dp, 0f, 1 * dp, 0xAA000000.toInt()) }; val sau = when (q.hour) { in 5..11 -> "Bom dia"; in 12..17 -> "Boa tarde"; else -> "Boa noite" } + if (cfg.nome.isEmpty()) "" else ", ${cfg.nome}"; Desenho.escreve(k, sau, m, y, w - 2 * m, t); y += 50 * sp; Desenho.escreve(k, "%02d:%02d".format(q.hour, q.minute), m, y, w * .5f, claro)
        val o = claro.measureText("%02d:%02d".format(q.hour, q.minute)).coerceAtMost(w * .5f); k.drawText(":%02d".format(q.second), m + o + 4 * dp, y, t); y += 22 * sp; Desenho.escreve(k, "${SEMANA[q.dayOfWeek.value]}, ${q.dayOfMonth} de ${MESES[q.monthValue - 1]}", m, y, w - 2 * m, t); y += 20 * sp; if (nome.isNotEmpty()) Desenho.escreve(k, nome, m, y, w - 2 * m, t.apply { typeface = Typeface.DEFAULT })
        k.restore(); contentDescription = "Céu agora. ${Ceu.nomeFase(agora)}. ${if (s.altura > 0) "Sol visível" else "Sol abaixo do horizonte"}." }
}
val SEMANA = listOf("", "Segunda-feira", "Terça-feira", "Quarta-feira", "Quinta-feira", "Sexta-feira", "Sábado", "Domingo"); val MESES = listOf("janeiro", "fevereiro", "março", "abril", "maio", "junho", "julho", "agosto", "setembro", "outubro", "novembro", "dezembro")

class VistaRosa(c: Context, private val alto: Int) : View(c) { var rumo: Double? = null; var alvo = 90.0; var cor = 0; var sol: Posicao? = null; var lua: Posicao? = null; var certo = false; private val dp = resources.displayMetrics.density
    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(MeasureSpec.getSize(w), (alto * dp).toInt()); override fun onDraw(k: Canvas) = Desenho.rosa(k, width / 2f, height / 2f, minOf(width, height) / 2f - 4 * dp, rumo ?: 0.0, alvo, cor, sol, lua, certo) }
class VistaLua(c: Context, private val alto: Int) : View(c) { var angulo = 0.0; var sul = true; private val dp = resources.displayMetrics.density
    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(MeasureSpec.getSize(w), (alto * dp).toInt()); override fun onDraw(k: Canvas) = Desenho.lua(k, width / 2f, height / 2f, minOf(width, height) * .32f, angulo, sul) }
class Anel(c: Context) : View(c) { var parte = 0f; var cor = 0; var grande = ""; var pequeno = ""; private val dp = resources.displayMetrics.density; private val sp = resources.displayMetrics.scaledDensity; private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(MeasureSpec.getSize(w), (190 * dp).toInt())
    override fun onDraw(k: Canvas) { val r = height / 2f - 12 * dp; val x = width / 2f; val y = height / 2f; val o = RectF(x - r, y - r, x + r, y + r); p.strokeWidth = 13 * dp; p.color = 0xFF2A335A.toInt(); k.drawArc(o, 0f, 360f, false, p); p.color = cor; if (parte > 0) k.drawArc(o, -90f, 360 * parte.coerceAtMost(1f), false, p)
        Desenho.escreve(k, grande, x, y + 6 * sp, r * 1.5f, Desenho.tinta(Cores.CLARO, 31 * sp, true)); Desenho.escreve(k, pequeno, x, y + 30 * sp, r * 1.5f, Desenho.tinta(Cores.FRACO, 14 * sp)) } }
/** Roda do céu. Tocar em um astro avisa quem usa a tela. */
class VistaRoda(c: Context) : View(c) { var mapa: Mapa24? = null; var cor = 0; var foco: Astro? = null
    override fun onMeasure(w: Int, h: Int) { val l = MeasureSpec.getSize(w); setMeasuredDimension(l, minOf(l, (460 * resources.displayMetrics.density).toInt())) }
    override fun onDraw(k: Canvas) { mapa?.let { Desenho.roda(k, width / 2f, height / 2f, minOf(width, height) / 2f - 2, it, cor, foco) } } }
class VistaHoras(c: Context) : View(c) { var horas = emptyList<HoraPlanetaria>(); var agora = 0L; var planeta = Planeta.SOL; var fim = ""; private val dp = resources.displayMetrics.density; private val sp = resources.displayMetrics.scaledDensity
    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(MeasureSpec.getSize(w), (210 * dp).toInt())
    override fun onDraw(k: Canvas) { val x = width / 2f; val y = height / 2f; val r = height / 2f - 4 * dp; Desenho.anelHoras(k, x, y, r, horas, agora); val c = Desenho.corDe(planeta); Glifos.astro(k, Astro.de(planeta), x, y - 26 * dp, 50 * dp, c); Desenho.escreve(k, "Hora ${Magia.doPlaneta(planeta)}", x, y + 26 * dp, r * 1.4f, Desenho.tinta(Cores.CLARO, 18 * sp, true)); Desenho.escreve(k, fim, x, y + 48 * dp, r * 1.2f, Desenho.tinta(Cores.FRACO, 14 * sp)) } }
class VistaGlifo(c: Context, private val a: Astro) : View(c) { override fun onDraw(k: Canvas) = Glifos.astro(k, a, width / 2f, height / 2f, minOf(width, height) * .72f, Desenho.corDe(a)) }
