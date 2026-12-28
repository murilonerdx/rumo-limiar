package app.rumo

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.*
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.*
import java.time.*

/** Base das telas em lista. Cada tela é uma abertura nova da mesma classe, então deslizar para a direita volta. */
abstract class Lista : Activity() {
    protected lateinit var loja: Loja; internal lateinit var cfg: Config; protected lateinit var lista: LinearLayout; protected lateinit var rolo: ScrollView; protected var tela = ""; protected var onde: Onde? = null; protected var y = 0
    protected fun px(x: Int) = (x * resources.displayMetrics.density).toInt(); protected val cor get() = Cores.destaque(cfg); protected val z get() = ZoneId.systemDefault()
    override fun onCreate(s: Bundle?) { super.onCreate(s); loja = Loja(this); tela = intent.getStringExtra("t") ?: "" }
    override fun onResume() { super.onResume(); monta() }
    override fun onPause() { super.onPause(); onde?.desliga(); Dados.atualiza(this) }
    override fun onRequestPermissionsResult(c: Int, p: Array<out String>, r: IntArray) = monta()
    protected fun vai(t: String) = startActivity(Intent(this, javaClass).putExtra("t", t))
    /** Guarda e redesenha no mesmo ponto da lista. */
    protected fun muda(f: () -> Unit) { f(); loja.guardaNoRelogio(cfg); Despertador.marca(this); monta() }

    protected fun titulo(t: String) = lista.addView(TextView(this).apply { text = t; textSize = 18f; gravity = Gravity.CENTER; setTextColor(cor); typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); isAccessibilityHeading = true; setPadding(px(18), 0, px(18), px(8)) }, LinearLayout.LayoutParams(-1, -2))
    protected fun nota(t: String) = lista.addView(TextView(this).apply { text = t; textSize = 13f; gravity = Gravity.CENTER; setTextColor(Cores.FRACO); setPadding(px(6), px(8), px(6), px(6)) }, LinearLayout.LayoutParams(-1, -2))
    /** Uma linha grande para o dedo. [ligado] nulo é uma linha comum. */
    protected fun item(t: String, sub: String = "", ligado: Boolean? = null, bola: Int = 0, forte: Boolean = false, f: () -> Unit) { val fundo = GradientDrawable().apply { cornerRadius = px(26).toFloat(); setColor(if (forte) cor else if (ligado == true) Cores.mistura(0xFF1C2444.toInt(), cor, .28f) else 0xFF1C2444.toInt()) }
        val l = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; background = RippleDrawable(ColorStateList.valueOf(0x44FFFFFF), fundo, null); minimumHeight = px(50); setPadding(px(16), px(7), px(14), px(7)); setOnClickListener { performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); f() }; contentDescription = "$t. $sub" + if (ligado == null) "" else if (ligado) tr(". ligado", ". on") else tr(". desligado", ". off") }
        if (bola != 0) l.addView(View(this).apply { background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(bola) } }, LinearLayout.LayoutParams(px(16), px(16)).apply { rightMargin = px(10) })
        val c = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; c.addView(TextView(this).apply { text = t; textSize = 15f; setTextColor(if (forte) 0xFF15100A.toInt() else Cores.CLARO) }); if (sub.isNotEmpty()) c.addView(TextView(this).apply { text = sub; textSize = 13f; setTextColor(if (forte) 0xFF3A2A12.toInt() else cor) }); l.addView(c, LinearLayout.LayoutParams(0, -2, 1f))
        if (ligado != null) l.addView(TextView(this).apply { text = if (ligado) "✓" else ""; textSize = 17f; gravity = Gravity.CENTER; setTextColor(cor) }, LinearLayout.LayoutParams(px(22), -2)); lista.addView(l, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(6) }) }
    protected fun chave(t: String, v: Boolean, f: (Boolean) -> Unit) = item(t, if (v) tr("ligado", "on") else tr("desligado", "off"), v) { muda { f(!v) } }
    protected fun escolhas(l: List<String>, atual: Int, f: (Int) -> Unit) = l.forEachIndexed { i, n -> item(n, "", i == atual) { muda { f(i) }; finish() } }

    /** Número grande com menos e mais, que também gira com a borda. */
    protected fun numero(t: String, v0: Int, passo: Int, faixa: IntRange, mostra: (Int) -> String, f: (Int) -> Unit) { var v = v0; val r = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setBackgroundColor(Color.BLACK) }; fun tx(s: String, tam: Float, c: Int) = TextView(this).apply { text = s; textSize = tam; setTextColor(c); gravity = Gravity.CENTER }
        r.addView(tx(t, 15f, cor), LinearLayout.LayoutParams((resources.displayMetrics.widthPixels * .62f).toInt(), -2))
        val n = tx(mostra(v), 34f, Cores.CLARO).apply { maxLines = 1; setAutoSizeTextTypeUniformWithConfiguration(16, 34, 1, android.util.TypedValue.COMPLEX_UNIT_SP) }; val tam = faixa.last - faixa.first + 1; fun anda(d: Int) { v = faixa.first + ((v - faixa.first + d * passo) % tam + tam) % tam; n.text = mostra(v); n.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        fun redondo(s: String, d: String, x: Int) = TextView(this).apply { text = s; textSize = 25f; gravity = Gravity.CENTER; setTextColor(Cores.CLARO); contentDescription = d; background = RippleDrawable(ColorStateList.valueOf(0x44FFFFFF), GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0xFF242D55.toInt()) }, null); setOnClickListener { anda(x) }; setOnLongClickListener { val q = this; val h = Handler(Looper.getMainLooper()); object : Runnable { override fun run() { if (q.isPressed && !isDestroyed) { anda(x); h.postDelayed(this, 90) } } }.run(); true } }
        val m = LinearLayout(this).apply { gravity = Gravity.CENTER }; m.addView(redondo("−", tr("Menos", "Less"), -1), LinearLayout.LayoutParams(px(46), px(46))); m.addView(n, LinearLayout.LayoutParams(px(104), px(58))); m.addView(redondo("+", tr("Mais", "More"), 1), LinearLayout.LayoutParams(px(46), px(46))); r.addView(m)
        r.addView(TextView(this).apply { text = tr("Pronto", "Done"); textSize = 16f; gravity = Gravity.CENTER; setTextColor(0xFF15100A.toInt()); background = GradientDrawable().apply { cornerRadius = px(24).toFloat(); setColor(cor) }; setOnClickListener { f(v) } }, LinearLayout.LayoutParams(px(110), px(46)).apply { topMargin = px(8) }); var giro = 0f; r.isFocusableInTouchMode = true; r.setOnGenericMotionListener { _, e -> if (e.action == MotionEvent.ACTION_SCROLL) { giro -= e.getAxisValue(MotionEvent.AXIS_SCROLL); if (Math.abs(giro) >= .5f) { anda(if (giro > 0) 1 else -1); giro = 0f }; true } else false }; setContentView(r); r.requestFocus() }
    protected fun hora(t: String, v: Int, f: (Int) -> Unit) = numero(t, v / 60, 1, 0..23, { "%02d h".format(it) }) { h -> numero(t, v % 60, 1, 0..59, { "%02d:%02d".format(h, it) }) { m -> f(h * 60 + m) } }
    protected fun data(t: String, d: LocalDate, anos: IntRange, f: (LocalDate) -> Unit) = numero(t, d.year.coerceIn(anos), 1, anos, { "$it" }) { a -> numero(t, d.monthValue, 1, 1..12, { MES[it - 1] }) { m -> val n = YearMonth.of(a, m).lengthOfMonth(); numero(t, minOf(d.dayOfMonth, n), 1, 1..n, { tr("dia $it", "day $it") }) { f(LocalDate.of(a, m, it)) } } }
    protected fun dia(d: LocalDate) = tr("${d.dayOfMonth}/${"%02d".format(d.monthValue)}/${d.year}", "${dm(d.dayOfMonth, d.monthValue)}, ${d.year}")

    internal fun monta() { if (::rolo.isInitialized) y = rolo.scrollY; cfg = loja.config(); val alto = resources.displayMetrics.heightPixels; val larg = resources.displayMetrics.widthPixels; lista = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding((larg * .075f).toInt(), (alto * .13f).toInt(), (larg * .075f).toInt(), (alto * .3f).toInt()) }; rolo = ScrollView(this).apply { setBackgroundColor(Color.BLACK); isVerticalScrollBarEnabled = true; isFocusableInTouchMode = true; addView(lista) }; setContentView(rolo); val meu = rolo; telas(); if (rolo.parent != null) { rolo.requestFocus(); meu.post { meu.scrollTo(0, y) } } }
    protected abstract fun telas()
    protected fun segue(t: String) { tela = t; y = 0; rolo.scrollTo(0, 0); monta() }
}
