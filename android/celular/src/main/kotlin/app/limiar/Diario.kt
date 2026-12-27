package app.limiar

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

/** Guarda ajustes e noites só neste aparelho. */
class Diario(private val c: Context) {
    val prefs = c.getSharedPreferences("limiar", 0)!!
    private val pasta = File(c.filesDir, "noites").apply { mkdirs() }

    var foco: Foco get() = Foco.entries[prefs.getInt("foco", 0)]; set(v) = prefs.edit().putInt("foco", v.ordinal).apply()
    /** -1 escolhe um por noite; -2 fica sem lugar. */
    var lugar: Int get() = prefs.getInt("lugar", -1); set(v) = prefs.edit().putInt("lugar", v).apply()
    var volume: Double get() = prefs.getFloat("volume", .03f).toDouble(); set(v) = prefs.edit().putFloat("volume", v.toFloat()).apply()
    var vibrar: Boolean get() = prefs.getBoolean("vibrar", false); set(v) = prefs.edit().putBoolean("vibrar", v).apply()
    var aceito: Boolean get() = prefs.getBoolean("aceito", false); set(v) = prefs.edit().putBoolean("aceito", v).apply()
    var pausaAte: Long get() = prefs.getLong("pausa", 0); set(v) = prefs.edit().putLong("pausa", v).apply()
    /** Início da noite em curso ou 0. Permite retomar se o sistema fechar o app. */
    var ativa: Long get() = prefs.getLong("ativa", 0); set(v) { prefs.edit().putLong("ativa", v).commit() }

    fun arquivo(id: Long) = File(pasta, "$id.json")
    fun audio(id: Long) = File(pasta, "$id.m4a")
    fun ler(id: Long): JSONObject? = runCatching { JSONObject(arquivo(id).readText()) }.getOrNull()
    fun gravar(id: Long, j: JSONObject) { val t = File(pasta, "$id.tmp"); t.writeText(j.toString()); t.renameTo(arquivo(id)) }
    fun noites(): List<Long> = pasta.list().orEmpty().filter { it.endsWith(".json") }.mapNotNull { it.removeSuffix(".json").toLongOrNull() }.sortedDescending()
    fun lugarDaNoite(): Lugar? = when (val l = lugar) { -2 -> null; -1 -> Lugar.todos.let { it[(noites().size) % it.size] }; else -> Lugar.todos.getOrNull(l) }
    fun data(id: Long) = SimpleDateFormat("EEE, d MMM", Locale("pt", "BR")).format(Date(id))!!
    fun recentes(dias: Int = 7) = noites().count { System.currentTimeMillis() - it < dias * 86_400_000L }

    /** Relato da manhã. Devolve true se for hora de pausar. */
    fun relatar(id: Long, r: JSONObject): Boolean {
        val j = ler(id) ?: JSONObject().put("inicio", id)
        j.put("relato", r); gravar(id, j)
        val marcas = r.optJSONArray("marcas").lista()
        if (j.optInt("toques") > 0) volume = Cuidado.ajustar(volume, "acordou" in marcas, "ouvi" in marcas || "acordou" in marcas)
        val mal = noites().mapNotNull { ler(it)?.optJSONObject("relato") }.map { it.optJSONArray("marcas").lista().any { m -> m == "mal" || m == "medo" } }
        val p = Cuidado.pausar("irreal" in marcas, mal)
        if (p) pausaAte = System.currentTimeMillis() + Cuidado.PAUSA_DIAS * 86_400_000L
        return p
    }
    fun resumo(): String = noites().take(30).mapNotNull { id -> ler(id)?.let { j ->
        val r = j.optJSONObject("relato"); val m = r?.optJSONArray("marcas").lista()
        "${data(id)}: ${j.optString("foco")}, ${j.optString("lugar").ifEmpty { "sem lugar" }}. ${j.optInt("toques")} sinais, ${if (j.optInt("comRelogio") > 0) "com relógio" else "sem relógio"}.\n" +
            if (r == null) "Sem relato." else "Marquei: ${m.map { MARCAS[it] ?: it }.joinToString().ifEmpty { "nada" }}.\n${r.optString("texto")}"
    } }.joinToString("\n\n")

    companion object {
        val MARCAS = linkedMapOf("sonhei" to "Lembro de um sonho", "ouvi" to "Ouvi o sinal no sonho", "lucido" to "Percebi que era sonho", "saida" to "Senti sair do corpo",
            "acordou" to "O sinal me acordou", "mal" to "Dormi mal", "medo" to "Tive medo", "irreal" to "Senti irrealidade ou confusão, já acordado")
    }
}
fun JSONArray?.lista(): List<String> = if (this == null) emptyList() else (0 until length()).map { getString(it) }
