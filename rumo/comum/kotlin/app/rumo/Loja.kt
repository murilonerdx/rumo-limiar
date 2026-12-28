package app.rumo

import android.content.Context
import com.google.android.gms.wearable.*

/** O que fica guardado no aparelho. Mudanças vão sozinhas para o outro aparelho. */
class Loja(private val c: Context) {
    private val p = c.getSharedPreferences("rumo", Context.MODE_PRIVATE)
    fun config() = Config(p.getString("config", null) ?: "{}")
    fun guarda(x: Config, envia: Boolean = true) { p.edit().putString("config", x.texto()).apply(); versao++; if (envia) manda("/rumo/config", x.texto()) }
    fun ponto() = Ponto(p.getString("ponto", null) ?: "{}")
    fun guarda(x: Ponto, envia: Boolean = true) { p.edit().putString("ponto", x.texto()).apply(); versao++; if (envia) manda("/rumo/ponto", x.texto()) }
    private fun manda(caminho: String, t: String) { try { Wearable.getDataClient(c).putDataItem(PutDataMapRequest.create(caminho).apply { dataMap.putString("t", t) }.asPutDataRequest().setUrgent()) } catch (e: Exception) { } }
    /** Chegou do outro aparelho. Só o celular manda configuração; o ponto junta os dois lados. */
    fun recebe(caminho: String, t: String, relogio: Boolean) { try { if (caminho == "/rumo/config" && relogio) guarda(Config(t), false) else if (caminho == "/rumo/ponto") { val m = ponto(); if (m.junta(Ponto(t))) guarda(m, false) } } catch (e: org.json.JSONException) { } }
    companion object { @Volatile var versao = 0 }
}
