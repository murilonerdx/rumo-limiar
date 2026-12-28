package app.rumo

import android.app.Activity
import android.content.*
import android.graphics.*
import android.hardware.*
import android.os.*
import android.view.*
import java.time.*
import kotlin.math.*

/** Telas desenhadas: a vela do modo ritual, o apontador do céu e o oráculo. */
class Altar : Activity() {
    internal lateinit var v: AltarVista; private lateinit var loja: Loja
    override fun onCreate(s: Bundle?) { super.onCreate(s); loja = Loja(this); v = AltarVista(this, loja.config(), intent.getStringExtra("t") ?: "vela"); setContentView(v)
        v.treme = { getSystemService(Vibrator::class.java).vibrate(VibrationEffect.createWaveform(it, -1)) }; v.anota = { startActivity(Intent(this, Praticas::class.java).putExtra("t", "diario")); finish() }
        if (v.modo == "dia") { val hoje = LocalDate.now(); val p = loja.cartaDoDia.split(':'); if (p.size == 3 && p[0] == "$hoje") v.carta(p[1].toInt(), p[2] == "1") else { v.sorteia(); loja.cartaDoDia = "$hoje:${v.sorteada}:${if (v.inversa) 1 else 0}" } } else if (v.modo != "vela" && v.modo != "apontar") v.sorteia()
        if (v.modo == "vela") { val f = s?.getLong("ini", 0) ?: 0; if (f > 0) v.ini = f else { v.ini = System.currentTimeMillis(); v.treme(longArrayOf(0, 400)) }; window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) } }
    override fun onSaveInstanceState(o: Bundle) { super.onSaveInstanceState(o); o.putLong("ini", v.ini) }
    override fun onStart() { super.onStart(); if (v.modo == "vela") Despertador.ritual(this, null) }
    /** Com a tela fechada quem avisa o fim é um alarme. Voltar atrás encerra o ritual. */
    override fun onStop() { super.onStop(); if (v.modo == "vela" && !isFinishing && v.falta() > 0) Despertador.ritual(this, v.ini + v.dura) }
    private val sensores by lazy { getSystemService(SensorManager::class.java) }
    override fun onResume() { super.onResume(); if (v.modo == "apontar") { v.decl = GeomagneticField(v.cfg.lat.toFloat(), v.cfg.lon.toFloat(), 0f, System.currentTimeMillis()).declination.toDouble(); window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); val s = sensores.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR); if (s == null) v.semSensor = true else sensores.registerListener(v, s, SensorManager.SENSOR_DELAY_UI) } }
    override fun onPause() { super.onPause(); if (v.modo == "apontar") sensores.unregisterListener(v) }
    companion object {
        /** Chama calma: balança devagar, sem piscar. [y] é a base e [h] a altura. */
        fun chama(k: Canvas, x: Float, y: Float, h: Float, t: Double, p: Paint) { val vento = (sin(t * .9) * .05 + sin(t * .37) * .04).toFloat() * h; val a = h * (1 + .025f * sin(t * .7).toFloat())
            fun gota(e: Float, f: Float) = Path().apply { moveTo(x, y); cubicTo(x - h * .34f * e, y - a * .08f, x - h * .24f * e, y - a * .5f * f, x + vento * f, y - a * f); cubicTo(x + h * .24f * e, y - a * .5f * f, x + h * .34f * e, y - a * .08f, x, y); close() }
            p.shader = LinearGradient(x, y - a, x, y, intArrayOf(0xFFFF9A3C.toInt(), 0xFFFFC65A.toInt(), 0xFFE8793A.toInt()), null, Shader.TileMode.CLAMP); k.drawPath(gota(1f, 1f), p); p.shader = LinearGradient(x, y - a * .65f, x, y, 0xFFFFF3C4.toInt(), 0x88FFD98A.toInt(), Shader.TileMode.CLAMP); k.drawPath(gota(.55f, .62f), p); p.shader = null }
    }
}

class AltarVista(c: Context, internal val cfg: Config, internal val modo: String) : View(c), SensorEventListener {
    private val z = ZoneId.systemDefault(); private val cor = Cores.destaque(cfg); private val p = Paint(Paint.ANTI_ALIAS_FLAG); var treme: (LongArray) -> Unit = {}; var anota: () -> Unit = {}
    init { setBackgroundColor(Color.BLACK); isFocusable = true }
    private fun t(k: Canvas, s: String, y: Float, tam: Float, c: Int = Cores.CLARO, forte: Boolean = false, larg: Float = 0f) { val h = height.toFloat(); val r = h / 2; val m = abs(y * h - tam * h / 3 - r) + tam * h / 2; Desenho.escreve(k, s, width / 2f, y * h, if (larg > 0) larg * h else 2 * sqrt(max(0f, r * r - m * m)) * .9f, Desenho.tinta(c, tam * h, forte)) }
    /** Quebra o texto em até duas linhas. */
    private fun duas(k: Canvas, s: String, y: Float, tam: Float, c: Int) { val q = Desenho.tinta(c, tam * height); if (q.measureText(s) < width * .66f || ' ' !in s) { t(k, s, y, tam, c); return }; val meio = s.length / 2; val i = s.indices.filter { s[it] == ' ' }.minBy { abs(it - meio) }; t(k, s.take(i), y, tam, c); t(k, s.drop(i + 1), y + tam * 1.15f, tam, c) }

    // Vela
    internal var ini = 0L; internal val dura = cfg.minutosRitual * 60_000L; private var meio = false; private var fim = false; internal var agoraTeste: Long? = null
    private fun agora() = agoraTeste ?: System.currentTimeMillis(); internal fun falta() = ini + dura - agora()
    private fun vela(k: Canvas, w: Float, h: Float) { val f = falta(); val feito = (1 - f / dura.toFloat()).coerceIn(0f, 1f); val acabou = f <= 0
        // Quem volta depois da metade não sente a vibração do meio atrasada.
        if (!meio && feito >= .5f) { meio = true; if (feito < .52f) treme(longArrayOf(0, 200, 200, 200)) }; if (acabou && !fim) { fim = true; treme(longArrayOf(0, 500, 250, 500, 250, 700)); (context as? Activity)?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); announceForAccessibility("Ritual completo") }
        val s = SystemClock.uptimeMillis() / 1000.0; val topo = h * (.5f + .12f * feito)
        if (!acabou) { p.style = Paint.Style.FILL; p.shader = RadialGradient(w / 2, topo - h * .1f, h * .42f, 0x55FFA23C, 0, Shader.TileMode.CLAMP); k.drawCircle(w / 2, topo - h * .1f, h * .42f, p); p.shader = null }
        p.style = Paint.Style.FILL; p.shader = LinearGradient(w * .42f, 0f, w * .58f, 0f, intArrayOf(0xFFB9A88C.toInt(), 0xFFF4E8D0.toInt(), 0xFFA8967A.toInt()), null, Shader.TileMode.CLAMP); k.drawRoundRect(w * .43f, topo, w * .57f, h * .74f, h * .02f, h * .02f, p); p.shader = null; p.color = 0xFF3B2A1C.toInt(); k.drawRect(w * .496f, topo - h * .03f, w * .504f, topo, p); if (!acabou) Altar.chama(k, w / 2, topo - h * .015f, h * .22f, s, p)
        p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeWidth = h * .018f; val o = RectF(h * .03f, h * .03f, w - h * .03f, h * .97f); p.color = 0xFF242C4E.toInt(); k.drawArc(o, 0f, 360f, false, p); p.color = cor; if (feito > 0) k.drawArc(o, -90f, 360 * feito, false, p)
        if (acabou) { t(k, "Ritual completo", .3f, .085f, cor, true); t(k, "toque para anotar", .84f, .058f, Cores.FRACO) } else { val m = ceil(f / 60000.0).toInt(); t(k, if (m <= 1) "último minuto" else "$m min", .84f, .07f, Cores.CLARO, true); val hp = Ceu.horaAgora(agora(), z, cfg.lat, cfg.lon); if (hp != null) t(k, "hora ${Magia.doPlaneta(hp.planeta)}", .16f, .052f, Cores.FRACO); postInvalidateDelayed(50) } }

    // Apontar: o topo do relógio é a seta.
    internal var decl = 0.0; internal var semSensor = false; private var fraca = false; private var m: FloatArray? = null; private var alvo = -1; private var visto: Astro? = null
    override fun onSensorChanged(e: SensorEvent) { val r = FloatArray(9); SensorManager.getRotationMatrixFromVector(r, e.values); gira(r) }
    override fun onAccuracyChanged(s: Sensor, a: Int) { fraca = a <= SensorManager.SENSOR_STATUS_ACCURACY_LOW }
    internal fun gira(r: FloatArray) { val a = m; m = if (a == null) r else FloatArray(9) { a[it] + (r[it] - a[it]) * .3f }; postInvalidateOnAnimation() }
    /** Ângulos do astro a partir da ponta do relógio: quanto para a direita e quanto para cima, em graus. */
    internal fun desvio(q: Posicao): Pair<Double, Double> { val r = m!!; val az = Math.toRadians(q.azimute - decl); val al = Math.toRadians(q.altura); val x = cos(al) * sin(az); val y = cos(al) * cos(az); val w = sin(al); val a = r[0] * x + r[3] * y + r[6] * w; val b = r[1] * x + r[4] * y + r[7] * w; val c = r[2] * x + r[5] * y + r[8] * w; val g = Math.toDegrees(acos(b.coerceIn(-1.0, 1.0))); val n = hypot(a, c).coerceAtLeast(1e-6); return a / n * g to c / n * g }
    private fun apontar(k: Canvas, w: Float, h: Float) { if (semSensor) { t(k, "Este relógio não tem", .48f, .07f); t(k, "sensor de direção", .56f, .07f); return }; if (m == null) { t(k, "Mova o pulso", .52f, .08f); return }
        val ms = agora(); val l = Astro.CLASSICOS.map { it to Astros.posicao(it, ms, cfg.lat, cfg.lon) }; val alto = l.filter { it.second.altura > 0 }; val esc = h * .4f / 35f; p.style = Paint.Style.STROKE; p.strokeWidth = h * .004f; p.color = 0x55FFFFFF; for (g in listOf(10f, 20f, 30f)) k.drawCircle(w / 2, h / 2, g * esc, p)
        for ((a, q) in alto) { val (x, y) = desvio(q); if (hypot(x, y) < 38) { val px = w / 2 + x.toFloat() * esc; val py = h / 2 - y.toFloat() * esc; p.style = Paint.Style.FILL; p.color = Desenho.corDe(a); k.drawCircle(px, py, h * .017f, p); Glifos.astro(k, a, px, py - h * .055f, h * .075f, Desenho.corDe(a)) } }
        p.style = Paint.Style.STROKE; p.strokeWidth = h * .008f; p.color = cor; k.drawCircle(w / 2, h / 2, h * .035f, p); k.drawPath(Path().apply { moveTo(w / 2 - h * .03f, h * .06f); lineTo(w / 2, h * .025f); lineTo(w / 2 + h * .03f, h * .06f) }, p)
        val perto = alto.minByOrNull { val (x, y) = desvio(it.second); hypot(x, y) }; val foco = if (alvo >= 0) alto.getOrNull(alvo) else perto; if (alvo >= alto.size) alvo = -1; p.style = Paint.Style.FILL; p.color = 0xCC000000.toInt(); k.drawRect(0f, h * .73f, w, h, p)
        if (foco == null) { t(k, "Nenhum planeta no céu", .82f, .058f); return }; val (x, y) = desvio(foco.second); val d = hypot(x, y); val certo = d < 7; if (certo && visto != foco.first) { visto = foco.first; treme(longArrayOf(0, 60)) } else if (d > 12) visto = null
        if (!certo) { k.save(); k.rotate(Math.toDegrees(atan2(x, y)).toFloat(), w / 2, h / 2); p.color = cor; k.drawPath(Path().apply { moveTo(w / 2, h * .1f); lineTo(w / 2 + h * .04f, h * .17f); lineTo(w / 2 - h * .04f, h * .17f); close() }, p); k.restore() }
        t(k, foco.first.nome, .8f, .08f, Desenho.corDe(foco.first), true); t(k, if (foco.first == Astro.SOL) "não olhe direto para o Sol" else if (fraca) "gire o pulso em 8" else if (certo) "bem aí, ${foco.second.altura.toInt()}° de altura" else "a ${d.toInt()}°, siga a seta", .87f, .052f, Cores.FRACO); t(k, if (alvo < 0) "toque: escolher" else "toque: próximo", .93f, .042f, Cores.FRACO) }

    // Oráculo
    internal var sorteada = 0; internal var inversa = false; private var desde = 0L
    internal fun carta(i: Int, inv: Boolean) { sorteada = i; inversa = inv; desde = -60_000 }
    internal fun sorteia() { val s = Praticas.sorte; inversa = s.nextInt(4) == 0; sorteada = s.nextInt(when (modo) { "runa" -> Oraculo.RUNAS.size; "pendulo" -> 5; else -> Oraculo.CARTAS.size }); desde = SystemClock.uptimeMillis(); invalidate() }
    /** 0 a 1 em 0,9 s, ou 4 s no pêndulo. */
    private fun entra(): Float { val n = if (modo == "pendulo") 4000f else 900f; val f = ((SystemClock.uptimeMillis() - desde) / n).coerceIn(0f, 1f); if (f < 1) postInvalidateOnAnimation(); return f }
    private fun cartas(k: Canvas, w: Float, h: Float) { val c = Oraculo.CARTAS[sorteada]; val f = entra(); k.save(); val e = RectF(w * .355f, h * .1f, w * .645f, h * .56f); k.scale(abs(cos(PI * (1 - f))).toFloat().coerceAtLeast(.02f), 1f, w / 2, h / 2); val frente = f >= .5f
        p.style = Paint.Style.FILL; p.shader = LinearGradient(0f, e.top, 0f, e.bottom, if (frente) 0xFFF6EBD2.toInt() else 0xFF2A3470.toInt(), if (frente) 0xFFE2CFA6.toInt() else 0xFF141A3C.toInt(), Shader.TileMode.CLAMP); k.drawRoundRect(e, h * .02f, h * .02f, p); p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = h * .006f; p.color = if (frente) 0xFF7A5A2C.toInt() else cor; k.drawRoundRect(e.left + h * .014f, e.top + h * .014f, e.right - h * .014f, e.bottom - h * .014f, h * .014f, h * .014f, p)
        if (frente) { if (inversa) k.rotate(180f, e.centerX(), e.centerY()); val tinta = 0xFF3A2A18.toInt(); if (c.naipe == 0) { t(k, c.roma, .185f, .06f, tinta, true, .22f); simbolo(k, Oraculo.LIGA[c.numero], w / 2, h * .33f, h * .15f); t(k, c.nome, .525f, .036f, tinta, false, .23f) } else { t(k, when (c.numero) { 1 -> "Ás"; in 2..10 -> "${c.numero}"; else -> c.nome.substringBefore(' ') }, .185f, .055f, tinta, true, .22f); pontos(k, c, w / 2, h * .36f, h) } }; k.restore()
        if (f >= 1) { t(k, c.nome + if (inversa) ", invertida" else "", .655f, .068f, cor, true); if (inversa && c.naipe > 0) { t(k, c.chave, .735f, .052f); t(k, c.inverso, .8f, .046f, Cores.FRACO) } else duas(k, if (inversa) c.inverso else c.chave, .735f, .054f, Cores.CLARO); t(k, if (modo == "dia") Oraculo.tema(c) else "toque: outra carta", .9f, .044f, Cores.FRACO) } }
    private fun simbolo(k: Canvas, s: String, x: Float, y: Float, r: Float) { val n = s.drop(1).toInt(); when (s[0]) { 'p' -> Glifos.astro(k, Astro.CLASSICOS[n], x, y, r * 1.1f, 0xFF7A3B1E.toInt()); 's' -> Glifos.signo(k, n, x, y, r * 1.1f, 0xFF2F3F7D.toInt()); else -> { val cima = n == 0 || n == 2; val d = if (cima) -1 else 1; p.style = Paint.Style.STROKE; p.strokeWidth = r * .09f; p.strokeJoin = Paint.Join.ROUND; p.color = listOf(0xFFB5432A, 0xFF5B6B2E, 0xFFB08A2E, 0xFF2F6F9B)[n].toInt(); k.drawPath(Path().apply { moveTo(x, y + d * r * .55f); lineTo(x - r * .6f, y - d * r * .45f); lineTo(x + r * .6f, y - d * r * .45f); close() }, p); if (n == 1 || n == 2) k.drawLine(x - r * .42f, y + d * r * .08f, x + r * .42f, y + d * r * .08f, p) } } }
    /** Os símbolos do naipe na quantidade da carta; as figuras levam um só, grande. */
    private fun pontos(k: Canvas, c: Carta, x: Float, y: Float, h: Float) { val n = if (c.numero > 10) 1 else c.numero; if (n == 1) { naipe(k, c.naipe, x, y, h * .15f); return }; val linhas = (n + 1) / 2; for (i in 0 until n) { val l = i / 2; val so = n % 2 == 1 && i == n - 1; naipe(k, c.naipe, if (so) x else x + (if (i % 2 == 0) -1 else 1) * h * .062f, y + (l - (linhas - 1) / 2f) * h * .29f / linhas.coerceAtLeast(3), h * if (n > 6) .05f else .066f) } }
    private fun naipe(k: Canvas, n: Int, x: Float, y: Float, r: Float) { p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeWidth = r * .13f; when (n) {
        1 -> { p.color = 0xFFB5432A.toInt(); k.drawLine(x - r * .25f, y + r * .5f, x + r * .25f, y - r * .5f, p); k.drawLine(x, y, x + r * .3f, y + r * .02f, p); k.drawLine(x + r * .08f, y - r * .15f, x - r * .2f, y - r * .25f, p) }
        2 -> { p.color = 0xFF2F6F9B.toInt(); k.drawArc(RectF(x - r * .38f, y - r * .75f, x + r * .38f, y + r * .1f), 0f, 180f, true, p); k.drawLine(x, y + r * .1f, x, y + r * .45f, p); k.drawLine(x - r * .25f, y + r * .48f, x + r * .25f, y + r * .48f, p) }
        3 -> { p.color = 0xFF55607F.toInt(); k.drawLine(x, y - r * .55f, x, y + r * .5f, p); k.drawLine(x - r * .28f, y + r * .2f, x + r * .28f, y + r * .2f, p) }
        else -> { p.color = 0xFFB08A2E.toInt(); k.drawCircle(x, y, r * .45f, p); k.drawPath(Path().apply { for (i in 0..5) { val a = -PI / 2 + i * 4 * PI / 5; val px = x + (cos(a) * r * .36).toFloat(); val py = y + (sin(a) * r * .36).toFloat(); if (i == 0) moveTo(px, py) else lineTo(px, py) } }, p.apply { strokeWidth = r * .06f }) } } }
    private fun runas(k: Canvas, w: Float, h: Float) { val r = Oraculo.RUNAS[sorteada]; val f = entra(); p.style = Paint.Style.FILL; p.shader = RadialGradient(w * .45f, h * .27f, h * .3f, 0xFF8E8A82.toInt(), 0xFF4A4742.toInt(), Shader.TileMode.CLAMP); k.drawOval(w * .34f, h * .1f, w * .66f, h * .57f, p); p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = h * .017f; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND; p.color = cor; p.alpha = (255 * f).toInt(); val u = h * .035f
        for (s in r.traco.split(';')) k.drawPath(Path().apply { s.trim().split(' ').forEachIndexed { i, q -> val (a, b) = q.split(',').map(String::toFloat); val x = w / 2 + (a - 2) * u; val y = h * .335f + (b - 4) * u; if (i == 0) moveTo(x, y) else lineTo(x, y) } }, p); p.alpha = 255
        if (f >= 1) { t(k, r.nome, .67f, .08f, cor, true); duas(k, r.chave, .745f, .056f, Cores.CLARO); t(k, "toque: outra runa", .9f, .044f, Cores.FRACO) } }
    private fun pendulo(k: Canvas, w: Float, h: Float) { val f = entra(); val r = if (sorteada < 2) 0 else if (sorteada < 4) 1 else 2; val s = (SystemClock.uptimeMillis() - desde) / 1000.0; val v = min(1.0, s / 3) * h * .11; val a = sin(s * 2.2) * v; val x = w / 2 + (if (r == 0) 0.0 else a).toFloat(); val y = h * .45f + (if (r == 0) a else if (r == 2) cos(s * 2.2) * v else 0.0).toFloat() * .8f; p.style = Paint.Style.STROKE; p.strokeWidth = h * .005f; p.color = Cores.FRACO; k.drawLine(w / 2, h * .06f, x, y, p); p.style = Paint.Style.FILL; p.shader = LinearGradient(x - h * .05f, y, x + h * .05f, y, 0xFFE9DEFF.toInt(), 0xFF7B62C9.toInt(), Shader.TileMode.CLAMP); k.drawPath(Path().apply { moveTo(x - h * .045f, y); lineTo(x, y - h * .03f); lineTo(x + h * .045f, y); lineTo(x, y + h * .12f); close() }, p); p.shader = null
        if (f >= 1) { t(k, Oraculo.PENDULO[r], .76f, .085f, cor, true); t(k, "toque: de novo", .86f, .05f, Cores.FRACO) } else t(k, "Pense na pergunta", .78f, .065f, Cores.CLARO); if (s < 12) postInvalidateOnAnimation(); }

    internal fun toca() { when (modo) { "vela" -> if (falta() <= 0) anota(); "apontar" -> { alvo++; invalidate() }; "dia" -> {}; else -> sorteia() }; performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) }
    @android.annotation.SuppressLint("ClickableViewAccessibility") override fun onTouchEvent(e: MotionEvent): Boolean { if (e.action == MotionEvent.ACTION_DOWN) { x0 = e.x; y0 = e.y } else if (e.action == MotionEvent.ACTION_UP && hypot(e.x - x0, e.y - y0) < 30) performClick(); return true }
    private var x0 = 0f; private var y0 = 0f; override fun performClick(): Boolean { super.performClick(); toca(); return true }
    override fun onDraw(k: Canvas) { val w = width.toFloat(); val h = height.toFloat(); when (modo) { "vela" -> vela(k, w, h); "apontar" -> apontar(k, w, h); "runa" -> runas(k, w, h); "pendulo" -> pendulo(k, w, h); else -> cartas(k, w, h) }
        contentDescription = when (modo) { "vela" -> "Vela acesa, faltam ${max(0, falta() / 60000)} minutos"; "apontar" -> "Apontar para o céu"; "runa" -> Oraculo.RUNAS[sorteada].let { "${it.nome}: ${it.chave}" }; "pendulo" -> "Pêndulo"; else -> Oraculo.CARTAS[sorteada].let { "${it.nome}${if (inversa) ", invertida: ${it.inverso}" else ": ${it.chave}"}" } } }
}
