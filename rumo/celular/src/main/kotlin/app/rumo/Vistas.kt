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
    override fun onDraw(k: Canvas) { val w = width.toFloat(); val h = height.toFloat(); k.save(); k.clipPath(Path().apply { addRoundRect(0f, 0f, w, h, 28 * dp, 28 * dp, Path.Direction.CW) })
        Desenho.paisagem(k, w, h, agora, cfg.lat, cfg.lon, dp); val s = Ceu.sol(agora, cfg.lat, cfg.lon)
        val q = Instant.ofEpochMilli(agora).atZone(z); val claro = Desenho.tinta(Color.WHITE, 50 * sp, false, false).apply { typeface = Typeface.create("sans-serif-light", Typeface.NORMAL); setShadowLayer(8 * dp, 0f, 1 * dp, 0x88000000.toInt()) }; val m = 22 * dp; var y = m + 14 * sp
        val t = Desenho.tinta(Color.WHITE, 15 * sp, true, false).apply { setShadowLayer(6 * dp, 0f, 1 * dp, 0xAA000000.toInt()) }; val sau = when (q.hour) { in 5..11 -> tr("Bom dia", "Good morning"); in 12..17 -> tr("Boa tarde", "Good afternoon"); else -> tr("Boa noite", "Good evening") } + if (cfg.nome.isEmpty()) "" else ", ${cfg.nome}"; Desenho.escreve(k, sau, m, y, w - 2 * m, t); y += 50 * sp; Desenho.escreve(k, "%02d:%02d".format(q.hour, q.minute), m, y, w * .5f, claro)
        val o = claro.measureText("%02d:%02d".format(q.hour, q.minute)).coerceAtMost(w * .5f); k.drawText(":%02d".format(q.second), m + o + 4 * dp, y, t); y += 22 * sp; Desenho.escreve(k, tr("${SEMANA[q.dayOfWeek.value]}, ${q.dayOfMonth} de ${MESES[q.monthValue - 1]}", "${SEMANA[q.dayOfWeek.value]}, ${MESES[q.monthValue - 1]} ${q.dayOfMonth}"), m, y, w - 2 * m, t); y += 20 * sp; if (nome.isNotEmpty()) Desenho.escreve(k, nome, m, y, w - 2 * m, t.apply { typeface = Typeface.DEFAULT })
        k.restore(); contentDescription = tr("Céu agora. ${Ceu.nomeFase(agora)}. ${if (s.altura > 0) "Sol visível" else "Sol abaixo do horizonte"}.", "Sky now. ${Ceu.nomeFase(agora)}. ${if (s.altura > 0) "Sun visible" else "Sun below the horizon"}.") }
}
val SEMANA get() = listOf("", tr("Segunda-feira", "Monday"), tr("Terça-feira", "Tuesday"), tr("Quarta-feira", "Wednesday"), tr("Quinta-feira", "Thursday"), tr("Sexta-feira", "Friday"), tr("Sábado", "Saturday"), tr("Domingo", "Sunday")); val MESES get() = listOf(tr("janeiro", "January"), tr("fevereiro", "February"), tr("março", "March"), tr("abril", "April"), tr("maio", "May"), tr("junho", "June"), tr("julho", "July"), tr("agosto", "August"), tr("setembro", "September"), tr("outubro", "October"), tr("novembro", "November"), tr("dezembro", "December"))

class VistaRosa(c: Context, private val alto: Int) : View(c) { var rumo: Double? = null; var alvo = 90.0; var cor = 0; var sol: Posicao? = null; var lua: Posicao? = null; var certo = false; private val dp = resources.displayMetrics.density
    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(MeasureSpec.getSize(w), (alto * dp).toInt()); override fun onDraw(k: Canvas) = Desenho.rosa(k, width / 2f, height / 2f, minOf(width, height) / 2f - 4 * dp, rumo ?: 0.0, alvo, cor, sol, lua, certo) }
class VistaLua(c: Context, private val alto: Int) : View(c) { var angulo = 0.0; var sul = true; private val dp = resources.displayMetrics.density
    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(MeasureSpec.getSize(w), (alto * dp).toInt()); override fun onDraw(k: Canvas) = Desenho.lua(k, width / 2f, height / 2f, minOf(width, height) * .32f, angulo, sul) }
class Anel(c: Context) : View(c) { var parte = 0f; var cor = 0; var grande = ""; var pequeno = ""; private val dp = resources.displayMetrics.density; private val sp = resources.displayMetrics.scaledDensity; private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(MeasureSpec.getSize(w), (190 * dp).toInt())
    override fun onDraw(k: Canvas) { val r = height / 2f - 12 * dp; val x = width / 2f; val y = height / 2f; val o = RectF(x - r, y - r, x + r, y + r); p.strokeWidth = 13 * dp; p.color = 0xFF2A335A.toInt(); k.drawArc(o, 0f, 360f, false, p); p.color = cor; if (parte > 0) k.drawArc(o, -90f, 360 * parte.coerceAtMost(1f), false, p)
        Desenho.escreve(k, grande, x, y + 6 * sp, r * 1.5f, Desenho.tinta(Cores.CLARO, 31 * sp, true)); Desenho.escreve(k, pequeno, x, y + 30 * sp, r * 1.5f, Desenho.tinta(Cores.FRACO, 14 * sp)) } }
/** Roda do céu. Tocar em um astro avisa quem usa a tela. */
class VistaRoda(c: Context) : View(c) { var mapa: Mapa24? = null; var cor = 0; var foco: Astro? = null; var arco: Pair<Double, Double>? = null
    override fun onMeasure(w: Int, h: Int) { val l = MeasureSpec.getSize(w); setMeasuredDimension(l, minOf(l, (460 * resources.displayMetrics.density).toInt())) }
    override fun onDraw(k: Canvas) { mapa?.let { Desenho.roda(k, width / 2f, height / 2f, minOf(width, height) / 2f - 2, it, cor, foco, arco = arco) } } }
class VistaHoras(c: Context) : View(c) { var horas = emptyList<HoraPlanetaria>(); var agora = 0L; var planeta = Planeta.SOL; var fim = ""; private val dp = resources.displayMetrics.density; private val sp = resources.displayMetrics.scaledDensity
    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(MeasureSpec.getSize(w), (210 * dp).toInt())
    override fun onDraw(k: Canvas) { val x = width / 2f; val y = height / 2f; val r = height / 2f - 4 * dp; Desenho.anelHoras(k, x, y, r, horas, agora); val c = Desenho.corDe(planeta); Glifos.astro(k, Astro.de(planeta), x, y - 26 * dp, 50 * dp, c); Desenho.escreve(k, tr("Hora ${Magia.doPlaneta(planeta)}", "Hour ${Magia.doPlaneta(planeta)}"), x, y + 26 * dp, r * 1.4f, Desenho.tinta(Cores.CLARO, 18 * sp, true)); Desenho.escreve(k, fim, x, y + 48 * dp, r * 1.2f, Desenho.tinta(Cores.FRACO, 14 * sp)) } }
class VistaGlifo(c: Context, private val a: Astro) : View(c) { override fun onDraw(k: Canvas) = Glifos.astro(k, a, width / 2f, height / 2f, minOf(width, height) * .72f, Desenho.corDe(a)) }
