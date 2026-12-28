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
    fun recebe(caminho: String, t: String, relogio: Boolean) { try { if (caminho == "/rumo/config" && relogio) { p.edit().putBoolean("celular", true).apply(); val chegou = Config(t); val meu = config(); val fica = if (p.getBoolean("dono", false)) meu else chegou; val antes = fica.texto()
            // O lugar é sempre o mais novo dos dois aparelhos, mesmo quando a pessoa já mudou ajustes no relógio.
            if (fica.gps && meu.gps && chegou.gps) { val l = if (meu.temLocal && (!chegou.temLocal || meu.localEm > chegou.localEm)) meu else chegou; if (l.temLocal) { fica.lat = l.lat; fica.lon = l.lon; fica.cidade = l.cidade; fica.localEm = l.localEm } }
            if (fica !== meu || fica.texto() != antes) guarda(fica, false) } else if (caminho == "/rumo/ponto") { val m = ponto(); if (m.junta(Ponto(t))) guarda(m, false) } } catch (e: org.json.JSONException) { } }
    /** Ajuste feito no relógio: daqui em diante ele não segue mais o celular. */
    fun guardaNoRelogio(x: Config) { p.edit().putBoolean("dono", true).apply(); guarda(x, false) }
    val temCelular get() = p.getBoolean("celular", false)
    /** Avisos do próprio relógio. Com o app no celular, os avisos já vêm de lá. */
    var avisaAqui get() = p.getBoolean("avisaAqui", !temCelular); set(v) { p.edit().putBoolean("avisaAqui", v).apply() }
    fun diario() = Diario(p.getString("diario", null) ?: "[]")
    fun guarda(d: Diario) { p.edit().putString("diario", d.texto()).apply() }
    /** Carta do dia: "data:carta:inversa", para não mudar até amanhã. */
    var cartaDoDia: String get() = p.getString("carta", "")!!; set(v) { p.edit().putString("carta", v).apply() }
    companion object { @Volatile var versao = 0
        fun mensagem(c: Context, caminho: String, dado: ByteArray = ByteArray(0), f: (Boolean) -> Unit) { try { Wearable.getNodeClient(c).connectedNodes.addOnSuccessListener { l -> if (l.isEmpty()) f(false) else { var n = l.size; var ok = false; l.forEach { x -> Wearable.getMessageClient(c).sendMessage(x.id, caminho, dado).addOnCompleteListener { ok = ok || it.isSuccessful; if (--n == 0) f(ok) } } } }.addOnFailureListener { f(false) } } catch (e: Exception) { f(false) } } }
}
