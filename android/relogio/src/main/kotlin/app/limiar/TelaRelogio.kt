package app.limiar

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.view.Gravity
import android.view.View
import android.widget.*
import com.google.android.gms.wearable.Wearable

class TelaRelogio : Activity() {
    private lateinit var numero: TextView
    private lateinit var texto: TextView
    private lateinit var botao: Button
    private lateinit var acordei: Button
    private lateinit var anel: Anel
    /** Até quando o segundo toque em "Parar" vale. Evita encerrar a noite sem querer. */
    private var confirma = 0L
    private val mao = Handler(Looper.getMainLooper())
    private val pede = arrayOf(Manifest.permission.BODY_SENSORS) + if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.POST_NOTIFICATIONS) else arrayOf()

    override fun onCreate(s: Bundle?) {
        super.onCreate(s); val d = resources.displayMetrics.density; fun px(v: Int) = (v * d).toInt()
        fun rotulo(tam: Float, cor: Int) = TextView(this).apply { setTextColor(cor); textSize = tam; gravity = Gravity.CENTER }
        fun pilula(alt: Int) = Button(this).apply { isAllCaps = false; textSize = 15f; stateListAnimator = null; minHeight = px(alt); minimumHeight = px(alt); setPadding(px(10), px(4), px(10), px(4)); background = GradientDrawable().apply { cornerRadius = 100 * d } }
        numero = rotulo(30f, OURO); texto = rotulo(13f, CLARO); anel = Anel(this)
        acordei = pilula(42).apply {
            text = "Acordei agora"; setTextColor(Color.BLACK); (background as GradientDrawable).setColor(OURO)
            setOnClickListener { Wearable.getNodeClient(context).connectedNodes.addOnSuccessListener { n -> n.forEach { Wearable.getMessageClient(context).sendMessage(it.id, Recado.MARCA, ByteArray(0)) } }; text = "Marcado"; mao.postDelayed({ text = "Acordei agora" }, 3000) }
        }
        botao = pilula(38).apply { setOnClickListener {
            if (!Vigia.ativo) comecar() else if (SystemClock.elapsedRealtime() < confirma) { confirma = 0; stopService(Intent(this@TelaRelogio, Vigia::class.java)) } else confirma = SystemClock.elapsedRealtime() + 4000
            pintar(); mao.postDelayed(::pintar, 300) } }
        // Folga de tela redonda: o texto fica dentro do círculo, e o que não couber rola com o dedo ou a coroa.
        val lado = resources.configuration.screenWidthDp.let { if (resources.configuration.isScreenRound) it * 13 / 100 else 12 }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(px(lado), px(lado), px(lado), px(lado))
            addView(numero, LinearLayout.LayoutParams(-1, -2)); addView(texto, LinearLayout.LayoutParams(-1, -2))
            addView(acordei, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(8) }); addView(botao, LinearLayout.LayoutParams(-2, -2).apply { topMargin = px(6) }) }
        val rola = ScrollView(this).apply { isFillViewport = true; isVerticalScrollBarEnabled = false; isFocusableInTouchMode = true; addView(col) }
        setContentView(FrameLayout(this).apply { setBackgroundColor(Color.BLACK); addView(anel); addView(rola) }); rola.requestFocus(); pintar()
        if (s == null) peloCelular(intent)
    }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); peloCelular(i) }
    /** O celular pediu para começar. Se já está lendo, segue igual. */
    private fun peloCelular(i: Intent?) { if (i?.data?.toString() == Recado.COMECAR && !Vigia.ativo) { comecar(); mao.postDelayed(::pintar, 300) } }
    override fun onResume() { super.onResume(); laco() }
    override fun onPause() { mao.removeCallbacksAndMessages(null); super.onPause() }
    private fun laco() { pintar(); mao.postDelayed(::laco, 2000) }

    private fun comecar() {
        if (checkSelfPermission(Manifest.permission.BODY_SENSORS) != PackageManager.PERMISSION_GRANTED) requestPermissions(pede, 1)
        else startForegroundService(Intent(this, Vigia::class.java))
    }
    override fun onRequestPermissionsResult(c: Int, p: Array<out String>, r: IntArray) {
        if (checkSelfPermission(Manifest.permission.BODY_SENSORS) == PackageManager.PERMISSION_GRANTED) startForegroundService(Intent(this, Vigia::class.java))
        else texto.text = "Sem acesso aos sensores, o relógio não consegue ler o seu sono."
    }
    private fun pintar() {
        val e = Vigia.ultima; val a = Vigia.ativo
        botao.text = if (!a) "Começar" else if (SystemClock.elapsedRealtime() < confirma) "Toque de novo" else "Parar"
        acordei.visibility = if (a) View.VISIBLE else View.GONE
        (botao.background as GradientDrawable).setColor(if (a) Color.rgb(40, 30, 24) else OURO); botao.setTextColor(if (a) CLARO else Color.BLACK)
        numero.text = if (!a) "Limiar" else e?.batimento?.let { "♥ ${it.toInt()}" } ?: if (e == null) "..." else "♥ --"
        texto.text = when {
            !a -> "Ao se deitar, comece aqui e no celular."
            e == null -> "Lendo os sensores. Leva 30 segundos."
            e.batimento == null -> "Aperte um pouco a pulseira."
            else -> "${e.n / 120} h ${e.n / 2 % 60} min\n" + if (Vigia.entregue) "Celular conectado" else "Celular longe"
        }
        anel.mostra(if (a) (e?.n ?: 0) / 960f else -1f, Vigia.entregue)
    }
    companion object { val OURO = Color.rgb(224, 160, 80); val CLARO = Color.rgb(242, 217, 176) }
}

/** Contorno da tela: enche ao longo de 8 horas. Dourado com o celular conectado, roxo sem ele. */
class Anel(c: android.content.Context) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private var parte = -1f; private var ligado = false
    fun mostra(x: Float, l: Boolean) { if (x != parte || l != ligado) { parte = x; ligado = l; invalidate() } }
    override fun onDraw(k: Canvas) {
        val g = 4 * resources.displayMetrics.density; p.strokeWidth = g; val r = RectF(g, g, width - g, height - g)
        p.color = Color.rgb(38, 28, 22); k.drawArc(r, 0f, 360f, false, p); if (parte < 0) { p.color = TelaRelogio.OURO; k.drawArc(r, -110f, 40f, false, p) }
        else { p.color = if (ligado) TelaRelogio.OURO else Color.rgb(125, 95, 140); k.drawArc(r, -90f, maxOf(4f, 360 * parte.coerceAtMost(1f)), false, p) }
    }
}
