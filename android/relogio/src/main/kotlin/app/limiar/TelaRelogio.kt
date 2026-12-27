package app.limiar

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.view.Gravity
import android.view.View
import android.widget.*
import com.google.android.gms.wearable.Wearable

class TelaRelogio : Activity() {
    private lateinit var texto: TextView
    private lateinit var botao: Button
    private lateinit var acordei: Button
    private val mao = Handler(Looper.getMainLooper())
    private val pede = arrayOf(Manifest.permission.BODY_SENSORS) + if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.POST_NOTIFICATIONS) else arrayOf()

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        texto = TextView(this).apply { setTextColor(Color.rgb(242, 217, 176)); textSize = 15f; gravity = Gravity.CENTER }
        botao = Button(this).apply {
            isAllCaps = false; textSize = 17f; setTextColor(Color.BLACK); background = GradientDrawable().apply { cornerRadius = 90f; setColor(Color.rgb(224, 160, 80)) }
            setOnClickListener { if (Vigia.ativo) stopService(Intent(this@TelaRelogio, Vigia::class.java)) else comecar(); mao.postDelayed(::pintar, 300) }
        }
        acordei = Button(this).apply {
            text = "Acordei agora"; isAllCaps = false; textSize = 17f; setTextColor(Color.BLACK); background = GradientDrawable().apply { cornerRadius = 90f; setColor(Color.rgb(224, 160, 80)) }
            setOnClickListener { Wearable.getNodeClient(context).connectedNodes.addOnSuccessListener { n -> n.forEach { Wearable.getMessageClient(context).sendMessage(it.id, Recado.MARCA, ByteArray(0)) } }; text = "Marcado"; mao.postDelayed({ text = "Acordei agora" }, 3000) }
        }
        val d = resources.displayMetrics.density
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding((22 * d).toInt(), 0, (22 * d).toInt(), 0)
            addView(texto, LinearLayout.LayoutParams(-1, -2)); addView(acordei, LinearLayout.LayoutParams(-1, (48 * d).toInt()).apply { topMargin = (8 * d).toInt() }); addView(botao, LinearLayout.LayoutParams(-1, (50 * d).toInt()).apply { topMargin = (12 * d).toInt() })
        })
    }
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
        val e = Vigia.ultima
        botao.text = if (Vigia.ativo) "Parar" else "Começar"
        acordei.visibility = if (Vigia.ativo) View.VISIBLE else View.GONE
        (botao.background as GradientDrawable).setColor(if (Vigia.ativo) Color.rgb(40, 30, 24) else Color.rgb(224, 160, 80)); botao.setTextColor(if (Vigia.ativo) Color.rgb(242, 217, 176) else Color.BLACK)
        texto.text = when {
            !Vigia.ativo -> "Limiar\nToque ao se deitar."
            e == null -> "Lendo os sensores.\nA primeira leitura leva 30 segundos."
            else -> (e.batimento?.let { "${it.toInt()} batimentos" } ?: "Sem batimento. Ajuste a pulseira.") + "\n" + if (Vigia.entregue) "Celular conectado" else "Celular fora de alcance"
        }
    }
}
