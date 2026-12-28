package app.rumo

import android.content.Context
import com.google.android.gms.wearable.*

/** O que fica guardado no aparelho. Mudanças vão sozinhas para o outro aparelho. */
class Loja(private val c: Context) {
    private val p = c.getSharedPreferences("rumo", Context.MODE_PRIVATE)
    fun config() = Config(p.getString("config", null) ?: Edicao.BASE)
    fun guarda(x: Config, envia: Boolean = true) { p.edit().putString("config", x.texto()).apply(); versao++; if (envia) manda("/rumo/config", x.texto()) }
    fun ponto() = Ponto(p.getString("ponto", null) ?: "{}")
    fun guarda(x: Ponto, envia: Boolean = true) { p.edit().putString("ponto", x.texto()).apply(); versao++; if (envia) manda("/rumo/ponto", x.texto()) }
    private fun manda(caminho: String, t: String) { try { Wearable.getDataClient(c).putDataItem(PutDataMapRequest.create(caminho).apply { dataMap.putString("t", t) }.asPutDataRequest().setUrgent()) } catch (e: Exception) { } }
    /** Chegou do outro aparelho. A configuração do celular só vale no relógio até a pessoa mudar algo no próprio relógio; o ponto junta os dois lados. */
    fun recebe(caminho: String, t: String, relogio: Boolean) { try { if (caminho == "/rumo/config" && relogio) { p.edit().putBoolean("celular", true).apply(); if (!p.getBoolean("dono", false)) guarda(Config(t), false) } else if (caminho == "/rumo/ponto") { val m = ponto(); if (m.junta(Ponto(t))) guarda(m, false) } } catch (e: org.json.JSONException) { } }
    /** Ajuste feito no relógio: daqui em diante ele não segue mais o celular. */
    fun guardaNoRelogio(x: Config) { p.edit().putBoolean("dono", true).apply(); guarda(x, false) }
    val temCelular get() = p.getBoolean("celular", false)
    /** Avisos do próprio relógio. Com o app no celular, os avisos já vêm de lá. */
    var avisaAqui get() = p.getBoolean("avisaAqui", !temCelular); set(v) { p.edit().putBoolean("avisaAqui", v).apply() }
    companion object { @Volatile var versao = 0 }
}
