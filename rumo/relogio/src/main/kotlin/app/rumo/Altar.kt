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
        // Com o app no celular, a carta aparece lá com o significado.
        v.saiu = { i, inv -> Loja.mensagem(this, "/rumo/carta", "${i * 2 + if (inv) 1 else 0}".toByteArray()) {} }
        if (v.modo == "dia") { val hoje = LocalDate.now(); val p = loja.cartaDoDia.split(':'); if (p.size == 3 && p[0] == "$hoje") v.carta(p[1].toInt(), p[2] == "1") else { v.sorteia(); loja.cartaDoDia = "$hoje:${v.sorteada}:${if (v.inversa) 1 else 0}" } } else if (v.modo != "vela" && v.modo != "apontar") v.sorteia()
        if (v.modo == "vela") { val f = s?.getLong("ini", 0) ?: 0; if (f > 0) v.ini = f else { v.ini = System.currentTimeMillis(); v.treme(longArrayOf(0, 400)) }; window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) } }
    override fun onSaveInstanceState(o: Bundle) { super.onSaveInstanceState(o); o.putLong("ini", v.ini) }
    override fun onStart() { super.onStart(); if (v.modo == "vela") Despertador.ritual(this, null) }
    /** Com a tela fechada quem avisa o fim é um alarme. Voltar atrás encerra o ritual. */
    override fun onStop() { super.onStop(); if (v.modo == "vela" && !isFinishing && v.falta() > 0) Despertador.ritual(this, v.ini + v.dura) }
    private val sensores by lazy { getSystemService(SensorManager::class.java) }
    override fun onResume() { super.onResume(); if (v.modo == "apontar") { v.decl = GeomagneticField(v.cfg.lat.toFloat(), v.cfg.lon.toFloat(), 0f, System.currentTimeMillis()).declination.toDouble(); window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); val s = sensores.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR); if (s == null) v.semSensor = true else sensores.registerListener(v, s, SensorManager.SENSOR_DELAY_UI) } }
    override fun onPause() { super.onPause(); if (v.modo == "apontar") sensores.unregisterListener(v) }
}

class AltarVista(c: Context, internal val cfg: Config, internal val modo: String) : View(c), SensorEventListener {
    private val z = ZoneId.systemDefault(); private val cor = Cores.destaque(cfg); private val p = Paint(Paint.ANTI_ALIAS_FLAG); var treme: (LongArray) -> Unit = {}; var anota: () -> Unit = {}; var saiu: (Int, Boolean) -> Unit = { _, _ -> }
    init { setBackgroundColor(Color.BLACK); isFocusable = true }
    private fun t(k: Canvas, s: String, y: Float, tam: Float, c: Int = Cores.CLARO, forte: Boolean = false, larg: Float = 0f) { val h = height.toFloat(); val r = h / 2; val m = abs(y * h - tam * h / 3 - r) + tam * h / 2; Desenho.escreve(k, s, width / 2f, y * h, if (larg > 0) larg * h else 2 * sqrt(max(0f, r * r - m * m)) * .9f, Desenho.tinta(c, tam * h, forte)) }
    /** Quebra o texto em até duas linhas. */
    private fun duas(k: Canvas, s: String, y: Float, tam: Float, c: Int) { val q = Desenho.tinta(c, tam * height); if (q.measureText(s) < width * .66f || ' ' !in s) { t(k, s, y, tam, c); return }; val meio = s.length / 2; val i = s.indices.filter { s[it] == ' ' }.minBy { abs(it - meio) }; t(k, s.take(i), y, tam, c); t(k, s.drop(i + 1), y + tam * 1.15f, tam, c) }

    // Vela
    internal var ini = 0L; internal val dura = cfg.minutosRitual * 60_000L; private var meio = false; private var fim = false; internal var agoraTeste: Long? = null
    private fun agora() = agoraTeste ?: System.currentTimeMillis(); internal fun falta() = ini + dura - agora()
    private fun vela(k: Canvas, w: Float, h: Float) { val f = falta(); val feito = (1 - f / dura.toFloat()).coerceIn(0f, 1f); val acabou = f <= 0
        // Quem volta depois da metade não sente a vibração do meio atrasada.
        if (!meio && feito >= .5f) { meio = true; if (feito < .52f) treme(longArrayOf(0, 200, 200, 200)) }; if (acabou && !fim) { fim = true; treme(longArrayOf(0, 500, 250, 500, 250, 700)); (context as? Activity)?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); announceForAccessibility(tr("Ritual completo", "Ritual complete")) }
        val s = SystemClock.uptimeMillis() / 1000.0; val topo = h * (.5f + .12f * feito)
        if (!acabou) { p.style = Paint.Style.FILL; p.alpha = 255; p.shader = RadialGradient(w / 2, topo - h * .1f, h * .42f, 0x55FFA23C, 0, Shader.TileMode.CLAMP); k.drawCircle(w / 2, topo - h * .1f, h * .42f, p); p.shader = null }
        p.style = Paint.Style.FILL; p.alpha = 255; p.shader = LinearGradient(w * .42f, 0f, w * .58f, 0f, intArrayOf(0xFFB9A88C.toInt(), 0xFFF4E8D0.toInt(), 0xFFA8967A.toInt()), null, Shader.TileMode.CLAMP); k.drawRoundRect(w * .43f, topo, w * .57f, h * .74f, h * .02f, h * .02f, p); p.shader = null; p.color = 0xFF3B2A1C.toInt(); k.drawRect(w * .496f, topo - h * .03f, w * .504f, topo, p); if (!acabou) Desenho.chama(k, w / 2, topo - h * .015f, h * .22f, s, p)
        p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeWidth = h * .018f; val o = RectF(h * .03f, h * .03f, w - h * .03f, h * .97f); p.color = 0xFF242C4E.toInt(); k.drawArc(o, 0f, 360f, false, p); p.color = cor; if (feito > 0) k.drawArc(o, -90f, 360 * feito, false, p)
        if (acabou) { t(k, tr("Ritual completo", "Ritual complete"), .3f, .085f, cor, true); t(k, tr("toque para anotar", "tap to write"), .84f, .058f, Cores.FRACO) } else { val m = ceil(f / 60000.0).toInt(); t(k, if (m <= 1) tr("último minuto", "last minute") else "$m min", .84f, .07f, Cores.CLARO, true); val hp = Ceu.horaAgora(agora(), z, cfg.lat, cfg.lon); if (hp != null) t(k, tr("hora ${Magia.doPlaneta(hp.planeta)}", "hour ${Magia.doPlaneta(hp.planeta)}"), .16f, .052f, Cores.FRACO); postInvalidateDelayed(50) } }

    // Apontar: o topo do relógio é a seta.
    internal var decl = 0.0; internal var semSensor = false; private var fraca = false; private var m: FloatArray? = null; private var alvo = -1; private var visto: Astro? = null
    override fun onSensorChanged(e: SensorEvent) { val r = FloatArray(9); SensorManager.getRotationMatrixFromVector(r, e.values); gira(r) }
    override fun onAccuracyChanged(s: Sensor, a: Int) { fraca = a <= SensorManager.SENSOR_STATUS_ACCURACY_LOW }
    internal fun gira(r: FloatArray) { val a = m; m = if (a == null) r else FloatArray(9) { a[it] + (r[it] - a[it]) * .3f }; postInvalidateOnAnimation() }
    /** Ângulos do astro a partir da ponta do relógio: quanto para a direita e quanto para cima, em graus. */
    internal fun desvio(q: Posicao): Pair<Double, Double> { val r = m!!; val az = Math.toRadians(q.azimute - decl); val al = Math.toRadians(q.altura); val x = cos(al) * sin(az); val y = cos(al) * cos(az); val w = sin(al); val a = r[0] * x + r[3] * y + r[6] * w; val b = r[1] * x + r[4] * y + r[7] * w; val c = r[2] * x + r[5] * y + r[8] * w; val g = Math.toDegrees(acos(b.coerceIn(-1.0, 1.0))); val n = hypot(a, c).coerceAtLeast(1e-6); return a / n * g to c / n * g }
    private fun apontar(k: Canvas, w: Float, h: Float) { if (semSensor) { t(k, tr("Este relógio não tem", "This watch has no"), .48f, .07f); t(k, tr("sensor de direção", "direction sensor"), .56f, .07f); return }; if (m == null) { t(k, tr("Mova o pulso", "Move your wrist"), .52f, .08f); return }
        val ms = agora(); val l = Astro.CLASSICOS.map { it to Astros.posicao(it, ms, cfg.lat, cfg.lon) }; val alto = l.filter { it.second.altura > 0 }; val esc = h * .4f / 35f; p.style = Paint.Style.STROKE; p.strokeWidth = h * .004f; p.color = 0x55FFFFFF; for (g in listOf(10f, 20f, 30f)) k.drawCircle(w / 2, h / 2, g * esc, p)
        for ((a, q) in alto) { val (x, y) = desvio(q); if (hypot(x, y) < 38) { val px = w / 2 + x.toFloat() * esc; val py = h / 2 - y.toFloat() * esc; p.style = Paint.Style.FILL; p.color = Desenho.corDe(a); k.drawCircle(px, py, h * .017f, p); Glifos.astro(k, a, px, py - h * .055f, h * .075f, Desenho.corDe(a)) } }
        p.style = Paint.Style.STROKE; p.strokeWidth = h * .008f; p.color = cor; k.drawCircle(w / 2, h / 2, h * .035f, p); k.drawPath(Path().apply { moveTo(w / 2 - h * .03f, h * .06f); lineTo(w / 2, h * .025f); lineTo(w / 2 + h * .03f, h * .06f) }, p)
        val perto = alto.minByOrNull { val (x, y) = desvio(it.second); hypot(x, y) }; val foco = if (alvo >= 0) alto.getOrNull(alvo) else perto; if (alvo >= alto.size) alvo = -1; p.style = Paint.Style.FILL; p.color = 0xCC000000.toInt(); k.drawRect(0f, h * .73f, w, h, p)
        if (foco == null) { t(k, tr("Nenhum planeta no céu", "No planet in the sky"), .82f, .058f); return }; val (x, y) = desvio(foco.second); val d = hypot(x, y); val certo = d < 7; if (certo && visto != foco.first) { visto = foco.first; treme(longArrayOf(0, 60)) } else if (d > 12) visto = null
        if (!certo) { k.save(); k.rotate(Math.toDegrees(atan2(x, y)).toFloat(), w / 2, h / 2); p.color = cor; k.drawPath(Path().apply { moveTo(w / 2, h * .1f); lineTo(w / 2 + h * .04f, h * .17f); lineTo(w / 2 - h * .04f, h * .17f); close() }, p); k.restore() }
        t(k, foco.first.nome, .8f, .08f, Desenho.corDe(foco.first), true); t(k, if (foco.first == Astro.SOL) tr("não olhe direto para o Sol", "don't look at the Sun") else if (fraca) tr("gire o pulso em 8", "turn wrist in an 8") else if (certo) tr("bem aí, ${foco.second.altura.toInt()}° de altura", "right there, ${foco.second.altura.toInt()}° high") else tr("a ${d.toInt()}°, siga a seta", "${d.toInt()}° away, follow it"), .87f, .052f, Cores.FRACO); t(k, if (alvo < 0) tr("toque: escolher", "tap: choose") else tr("toque: próximo", "tap: next"), .93f, .042f, Cores.FRACO) }

    // Oráculo
    internal var sorteada = 0; internal var inversa = false; private var desde = 0L
    internal fun carta(i: Int, inv: Boolean) { sorteada = i; inversa = inv; aberto = false; desde = -60_000 }
    internal fun sorteia() { aberto = false; val s = Praticas.sorte; inversa = s.nextInt(4) == 0; sorteada = s.nextInt(when (modo) { "runa" -> Oraculo.RUNAS.size; "pendulo" -> 5; else -> Oraculo.CARTAS.size }); desde = SystemClock.uptimeMillis(); if (modo == "carta" || modo == "dia") saiu(sorteada, inversa); invalidate() }
    /** 0 a 1 em 0,9 s, ou 4 s no pêndulo. */
    private fun entra(): Float { val n = if (modo == "pendulo") 4000f else 900f; val f = ((SystemClock.uptimeMillis() - desde) / n).coerceIn(0f, 1f); if (f < 1) postInvalidateOnAnimation(); return f }
    /** Aberto mostra o significado; fechado, o desenho original em tamanho grande. */
    internal var aberto = false; private var arte: Bitmap? = null; private var arteDe = -1
    private fun desenho(): Bitmap { if (arteDe != sorteada) { arte = context.assets.open("taro/%02d.webp".format(sorteada)).use { BitmapFactory.decodeStream(it) }; arteDe = sorteada }; return arte!! }
    private fun cartas(k: Canvas, w: Float, h: Float) { val c = Oraculo.CARTAS[sorteada]; if (aberto) { significado(k, w, h, c); return }
        val f = entra(); val e = RectF(w / 2 - h * .198f, h * .055f, w / 2 + h * .198f, h * .735f); val canto = h * .018f; k.save(); k.scale(abs(cos(PI * (1 - f))).toFloat().coerceAtLeast(.02f), 1f, w / 2, h / 2)
        if (f >= .5f) { if (inversa) k.rotate(180f, e.centerX(), e.centerY()); k.clipPath(Path().apply { addRoundRect(e, canto, canto, Path.Direction.CW) }); p.style = Paint.Style.FILL; p.shader = null; p.color = Color.WHITE; p.isFilterBitmap = true; k.drawBitmap(desenho(), null, e, p) }
        else { p.style = Paint.Style.FILL; p.alpha = 255; p.shader = LinearGradient(0f, e.top, 0f, e.bottom, 0xFF2A3470.toInt(), 0xFF141A3C.toInt(), Shader.TileMode.CLAMP); k.drawRoundRect(e, canto, canto, p); p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = h * .006f; p.color = cor; val m = h * .016f; k.drawRoundRect(e.left + m, e.top + m, e.right - m, e.bottom - m, canto, canto, p) }; k.restore()
        if (f >= 1) { t(k, c.nome, .82f, .066f, cor, true); t(k, if (inversa) tr("invertida, toque: significado", "reversed, tap: meaning") else tr("toque: significado", "tap: meaning"), .9f, .046f, Cores.FRACO) } }
    /** Menor letra usada no texto do significado, em fração da tela. */
    internal var letra = 0f; private set
    private fun significado(k: Canvas, w: Float, h: Float, c: Carta) { val l = Taro.LEITURAS[sorteada]; val chave = if (inversa) Taro.chaveInversa(sorteada) else c.chave; val livro = if (inversa) l.invertida else l.direita; t(k, c.nome, if (inversa) .165f else .2f, .068f, cor, true); if (inversa) t(k, tr("invertida", "reversed"), .23f, .05f, cor)
        fun bloco(s: String, tam: Float, cc: Int) = android.text.StaticLayout.Builder.obtain(s, 0, s.length, android.text.TextPaint(Desenho.tinta(cc, tam * h, centro = false)), (h * .78f).toInt()).setAlignment(android.text.Layout.Alignment.ALIGN_CENTER).setBreakStrategy(android.text.Layout.BREAK_STRATEGY_BALANCED).build()
        // Nas menores invertidas as palavras já são o texto do livro.
        letra = .078f; var a = bloco(chave, letra, Cores.CLARO); var b: android.text.StaticLayout? = null; while (true) { a = bloco(chave, letra, Cores.CLARO); b = if (chave == livro.trimEnd('.').replaceFirstChar(Char::lowercase)) null else bloco(livro, letra * .88f, Cores.FRACO); if (a.height + (b?.height ?: 0) <= h * .53f || letra < .04f) break; letra -= .002f }
        val tudo = a.height + (b?.let { it.height + h * .03f } ?: 0f); k.save(); k.translate(w / 2 - h * .39f, h * .535f - tudo / 2); a.draw(k); b?.let { k.translate(0f, a.height + h * .03f); it.draw(k) }; k.restore(); t(k, if (modo == "dia") tr("toque: ver a carta", "tap: see the card") else tr("toque: outra carta", "tap: another card"), .9f, .046f, Cores.FRACO) }
    private fun runas(k: Canvas, w: Float, h: Float) { val r = Oraculo.RUNAS[sorteada]; val f = entra(); p.style = Paint.Style.FILL; p.alpha = 255; p.shader = RadialGradient(w * .45f, h * .27f, h * .3f, 0xFF8E8A82.toInt(), 0xFF4A4742.toInt(), Shader.TileMode.CLAMP); k.drawOval(w * .34f, h * .1f, w * .66f, h * .57f, p); p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = h * .017f; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND; p.color = cor; p.alpha = (255 * f).toInt(); val u = h * .035f
        for (s in r.traco.split(';')) k.drawPath(Path().apply { s.trim().split(' ').forEachIndexed { i, q -> val (a, b) = q.split(',').map(String::toFloat); val x = w / 2 + (a - 2) * u; val y = h * .335f + (b - 4) * u; if (i == 0) moveTo(x, y) else lineTo(x, y) } }, p); p.alpha = 255
        if (f >= 1) { t(k, r.nome, .67f, .08f, cor, true); duas(k, r.chave, .745f, .056f, Cores.CLARO); t(k, tr("toque: outra runa", "tap: another rune"), .9f, .044f, Cores.FRACO) } }
    private fun pendulo(k: Canvas, w: Float, h: Float) { val f = entra(); val r = if (sorteada < 2) 0 else if (sorteada < 4) 1 else 2; val s = (SystemClock.uptimeMillis() - desde) / 1000.0; val v = min(1.0, s / 3) * h * .11; val a = sin(s * 2.2) * v; val x = w / 2 + (if (r == 0) 0.0 else a).toFloat(); val y = h * .45f + (if (r == 0) a else if (r == 2) cos(s * 2.2) * v else 0.0).toFloat() * .8f; p.style = Paint.Style.STROKE; p.strokeWidth = h * .005f; p.color = Cores.FRACO; k.drawLine(w / 2, h * .06f, x, y, p); p.style = Paint.Style.FILL; p.alpha = 255; p.shader = LinearGradient(x - h * .05f, y, x + h * .05f, y, 0xFFE9DEFF.toInt(), 0xFF7B62C9.toInt(), Shader.TileMode.CLAMP); k.drawPath(Path().apply { moveTo(x - h * .045f, y); lineTo(x, y - h * .03f); lineTo(x + h * .045f, y); lineTo(x, y + h * .12f); close() }, p); p.shader = null
        if (f >= 1) { t(k, Oraculo.PENDULO[r], .76f, .085f, cor, true); t(k, tr("toque: de novo", "tap: again"), .86f, .05f, Cores.FRACO) } else t(k, tr("Pense na pergunta", "Think of the question"), .78f, .065f, Cores.CLARO); if (s < 12) postInvalidateOnAnimation(); }

    internal fun toca() { when (modo) { "vela" -> if (falta() <= 0) anota(); "apontar" -> { alvo++; invalidate() }; "dia" -> { aberto = !aberto; invalidate() }; "carta" -> if (aberto) sorteia() else { aberto = true; invalidate() }; else -> sorteia() }; performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) }
    @android.annotation.SuppressLint("ClickableViewAccessibility") override fun onTouchEvent(e: MotionEvent): Boolean { if (e.action == MotionEvent.ACTION_DOWN) { x0 = e.x; y0 = e.y } else if (e.action == MotionEvent.ACTION_UP && hypot(e.x - x0, e.y - y0) < 30) performClick(); return true }
    private var x0 = 0f; private var y0 = 0f; override fun performClick(): Boolean { super.performClick(); toca(); return true }
    override fun onDraw(k: Canvas) { val w = width.toFloat(); val h = height.toFloat(); when (modo) { "vela" -> vela(k, w, h); "apontar" -> apontar(k, w, h); "runa" -> runas(k, w, h); "pendulo" -> pendulo(k, w, h); else -> cartas(k, w, h) }
        contentDescription = when (modo) { "vela" -> tr("Vela acesa, faltam ${max(0, falta() / 60000)} minutos", "Candle lit, ${max(0, falta() / 60000)} minutes left"); "apontar" -> tr("Apontar para o céu", "Point at the sky"); "runa" -> Oraculo.RUNAS[sorteada].let { "${it.nome}: ${it.chave}" }; "pendulo" -> tr("Pêndulo", "Pendulum"); else -> Oraculo.CARTAS[sorteada].let { tr("${it.nome}${if (inversa) ", invertida: ${Taro.chaveInversa(sorteada)}" else ": ${it.chave}"}", "${it.nome}${if (inversa) ", reversed: ${Taro.chaveInversa(sorteada)}" else ": ${it.chave}"}") } } }
}
