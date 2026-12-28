package app.rumo

import android.app.*
import android.content.*
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.*
import android.os.*
import android.text.InputType
import android.view.*
import android.widget.*
import java.time.*

/** Peças que todas as telas do celular usam: textos, cartões, botões e janelas. */
abstract class Pagina : Activity() {
    protected lateinit var loja: Loja; internal lateinit var cfg: Config; protected lateinit var lista: LinearLayout; protected val temLista get() = ::lista.isInitialized
    protected val dp get() = resources.displayMetrics.density; protected fun px(x: Int) = (x * dp).toInt(); protected val cor get() = Cores.destaque(cfg); protected val z: ZoneId get() = ZoneId.systemDefault(); protected val hoje: LocalDate get() = LocalDate.now()
    protected fun fundo(c: Int, r: Int = 24, borda: Int = 0) = GradientDrawable().apply { setColor(c); cornerRadius = r * dp; if (borda != 0) setStroke(px(1), borda) }
    protected fun texto(t: CharSequence, tam: Float = 16f, c: Int = Cores.CLARO, onde: ViewGroup = lista, topo: Int = 4, forte: Boolean = false) = TextView(this).apply { text = t; textSize = tam; setTextColor(c); setLineSpacing(0f, 1.12f); if (forte) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); onde.addView(this, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(topo) }) }
    protected fun titulo(t: String) = texto(t, 25f, Cores.CLARO, topo = 4, forte = true).apply { if (Build.VERSION.SDK_INT >= 28) isAccessibilityHeading = true }
    protected fun nota(t: String, onde: ViewGroup = lista) = texto(t, 14f, Cores.FRACO, onde)
    protected fun cartao(t: String = "", toque: (() -> Unit)? = null): LinearLayout { val c = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = fundo(Cores.CARTAO); setPadding(px(18), px(14), px(18), px(16)); toque?.let { f -> foreground = RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), null, fundo(-1)); setOnClickListener { f() } } }; lista.addView(c, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(12) }); if (t.isNotEmpty()) texto(t, 15f, cor, c, 0, true); return c }
    protected fun botao(t: String, forte: Boolean, onde: ViewGroup = lista, f: () -> Unit) = Button(this).apply { text = t; isAllCaps = false; textSize = 16f; stateListAnimator = null; minHeight = px(50); setPadding(px(14), px(8), px(14), px(8)); setTextColor(if (forte) 0xFF15100A.toInt() else Cores.CLARO); background = RippleDrawable(ColorStateList.valueOf(0x44FFFFFF), if (forte) fundo(cor, 26) else fundo(0xFF222B4D.toInt(), 26), null); setOnClickListener { f() }; onde.addView(this, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(10) }) }
    protected fun chave(t: String, v: Boolean, onde: ViewGroup, f: (Boolean) -> Unit) = Switch(this).apply { text = t; textSize = 16f; setTextColor(Cores.CLARO); isChecked = v; minHeight = px(50); thumbTintList = ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()), intArrayOf(cor, 0xFF8A93B5.toInt())); trackTintList = ColorStateList.valueOf(0xFF4A5580.toInt()); setOnCheckedChangeListener { _, x -> f(x) }; onde.addView(this, LinearLayout.LayoutParams(-1, -2)) }
    protected fun linha(a: String, b: String, onde: ViewGroup, toque: (() -> Unit)? = null) { val empilha = resources.configuration.fontScale > 1.25f; val l = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; if (empilha) { orientation = LinearLayout.VERTICAL; setPadding(0, px(6), 0, px(6)) }; minimumHeight = px(if (toque != null) 48 else 34); toque?.let { f -> background = RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), null, fundo(-1, 10)); setOnClickListener { f() } } }; onde.addView(l, LinearLayout.LayoutParams(-1, -2)); l.addView(TextView(this).apply { text = a; textSize = 16f; setTextColor(Cores.FRACO); setPadding(0, 0, px(10), 0) }, if (empilha) LinearLayout.LayoutParams(-1, -2) else LinearLayout.LayoutParams(0, -2, 1f)); l.addView(TextView(this).apply { text = b; textSize = 16f; setTextColor(if (toque != null) cor else Cores.CLARO); if (!empilha) gravity = Gravity.END }, if (empilha) LinearLayout.LayoutParams(-1, -2) else LinearLayout.LayoutParams(0, -2, 1.15f)) }
    /** Etiquetas que quebram de linha sozinhas. */
    protected fun etiquetas(l: List<Pair<String, Boolean>>, onde: ViewGroup, f: (Int) -> Unit) { onde.addView(Fluxo(this).apply { l.forEachIndexed { i, (n, on) -> addView(TextView(context).apply { text = n; textSize = 15f; gravity = Gravity.CENTER; minHeight = px(44); setPadding(px(15), px(8), px(15), px(8)); setTextColor(if (on) 0xFF15100A.toInt() else Cores.CLARO); background = if (on) fundo(cor, 22) else fundo(0xFF222B4D.toInt(), 22); isSelected = on; contentDescription = tr("$n, ${if (on) "ligado" else "desligado"}", "$n, ${if (on) "on" else "off"}"); setOnClickListener { f(i) } }) } }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(8) }) }
    protected fun avisa(t: String) { if (!isDestroyed) Toast.makeText(this, t, Toast.LENGTH_LONG).show() }
    protected fun escolhe(t: String, l: List<String>, atual: Int, f: (Int) -> Unit) { AlertDialog.Builder(this).setTitle(t).setSingleChoiceItems(l.toTypedArray(), atual) { d, i -> d.dismiss(); f(i) }.show() }
    protected fun digita(t: String, v: String, tipo: Int = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, f: (String) -> Unit) { val e = EditText(this).apply { setText(v); inputType = tipo; setSelection(text.length) }; AlertDialog.Builder(this).setTitle(t).setView(FrameLayout(this).apply { setPadding(px(22), px(8), px(22), 0); addView(e) }).setPositiveButton(tr("Salvar", "Save")) { _, _ -> f(e.text.toString().trim()) }.setNegativeButton(tr("Cancelar", "Cancel"), null).show() }
    protected fun hora(m: Int, f: (Int) -> Unit) = TimePickerDialog(this, { _, h, n -> f(h * 60 + n) }, m / 60 % 24, m % 60, true).show()
    protected fun data(d: LocalDate, f: (LocalDate) -> Unit) = DatePickerDialog(this, { _, a, m, x -> f(LocalDate.of(a, m + 1, x)) }, d.year, d.monthValue - 1, d.dayOfMonth).show()
    protected fun confirma(t: String, m: String, sim: String, f: () -> Unit) { AlertDialog.Builder(this).setTitle(t).setMessage(m).setPositiveButton(sim) { _, _ -> f() }.setNegativeButton(tr("Cancelar", "Cancel"), null).show() }
    protected fun h(ms: Long?) = ms?.let { val q = Instant.ofEpochMilli(it).atZone(z); "%02d:%02d".format(q.hour, q.minute) } ?: tr("não hoje", "not today")
    protected fun dia(d: LocalDate) = when (d) { hoje -> tr("hoje", "today"); hoje.plusDays(1) -> tr("amanhã", "tomorrow"); else -> tr("${SEMANA[d.dayOfWeek.value].substringBefore('-').lowercase().take(3)}, ${d.dayOfMonth}/${"%02d".format(d.monthValue)}", "${SEMANA[d.dayOfWeek.value].take(3)}, ${dm(d.dayOfMonth, d.monthValue)}") }
    protected fun dataHora(ms: Long) = Instant.ofEpochMilli(ms).atZone(z).let { tr("${dia(it.toLocalDate())} às ${h(ms)}", "${dia(it.toLocalDate())} at ${h(ms)}") }
    protected fun faltam(d: LocalDate) = when (val n = java.time.temporal.ChronoUnit.DAYS.between(hoje, d)) { 0L -> tr("hoje", "today"); 1L -> tr("amanhã", "tomorrow"); else -> tr("em $n dias", "in $n days") }
    protected fun abre(i: Intent) = try { startActivity(i) } catch (e: ActivityNotFoundException) { avisa(tr("Não achei um aplicativo para abrir isso.", "I couldn't find an app to open this.")) }
}
