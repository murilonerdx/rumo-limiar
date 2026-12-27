package app.limiar

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

/** Por onde o som sai agora. */
data class Saida(val fone: Boolean, val nome: String) {
    companion object {
        private val TIPOS = setOf(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_USB_HEADSET, 26 /* fone Bluetooth LE */)
        fun atual(c: Context): Saida = c.getSystemService(AudioManager::class.java).getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.type in TIPOS }
            ?.let { Saida(true, it.productName?.toString()?.ifBlank { null } ?: "Fone") } ?: Saida(false, "Celular")
    }
}

/** Guarda ajustes, noites e relatos só neste aparelho. */
class Diario(private val c: Context) {
    val prefs = c.getSharedPreferences("limiar", 0)!!
    private val pasta = File(c.filesDir, "noites").apply { mkdirs() }
    private val soltos = File(c.filesDir, "relatos").apply { mkdirs() }

    private fun num(k: String, p: Int) = prefs.getInt(k, p)
    private fun num(k: String, v: Int, @Suppress("UNUSED_PARAMETER") x: Unit) = prefs.edit().putInt(k, v).apply()
    private fun sim(k: String, v: Boolean) = prefs.edit().putBoolean(k, v).apply()
    var foco: Foco get() = Foco.entries[num("foco", 0)]; set(v) = num("foco", v.ordinal, Unit)
    /** -1 escolhe um por noite; -2 fica sem lugar. */
    var lugar: Int get() = num("lugar", -1); set(v) = num("lugar", v, Unit)
    var inicioH: Int get() = num("inicioH", 4); set(v) = num("inicioH", v, Unit)
    var rigor: Rigor get() = Rigor.entries[num("rigor", 1)]; set(v) = num("rigor", v.ordinal, Unit)
    /** 0 decide sozinho, 1 sempre completo, 2 sempre curto. */
    var treino: Int get() = num("treino", 0); set(v) = num("treino", v, Unit)
    var vibrar: Boolean get() = prefs.getBoolean("vibrar", false); set(v) = sim("vibrar", v)
    var vozAoAcordar: Boolean get() = prefs.getBoolean("vozAoAcordar", false); set(v) = sim("vozAoAcordar", v)
    var toquesNoFone: Boolean get() = prefs.getBoolean("toquesNoFone", true); set(v) = sim("toquesNoFone", v)
    var fundo: Boolean get() = prefs.getBoolean("fundo", true); set(v) = sim("fundo", v)
    var aceito: Boolean get() = prefs.getBoolean("aceito", false); set(v) = sim("aceito", v)
    var pausaAte: Long get() = prefs.getLong("pausa", 0); set(v) = prefs.edit().putLong("pausa", v).apply()
    /** Início da noite em curso ou 0. Permite retomar se o sistema fechar o app. */
    var ativa: Long get() = prefs.getLong("ativa", 0); set(v) { prefs.edit().putLong("ativa", v).commit() }
    /** Fone e alto-falante têm volumes separados, para um não assustar no lugar do outro. */
    fun volume(fone: Boolean) = prefs.getFloat(if (fone) "volumeFone" else "volume", if (fone) .012f else .03f).toDouble()
    fun volume(fone: Boolean, v: Double) = prefs.edit().putFloat(if (fone) "volumeFone" else "volume", v.toFloat()).apply()

    // ---- noites ----
    fun arquivo(id: Long) = File(pasta, "$id.json")
    fun audio(id: Long, nota: String = "") = File(pasta, "$id$nota.m4a")
    private fun ler(f: File): JSONObject? = runCatching { JSONObject(f.readText()) }.getOrNull()
    private fun gravar(f: File, j: JSONObject) { val t = File(f.path + ".tmp"); t.writeText(j.toString()); t.renameTo(f) }
    private fun ids(p: File) = p.list().orEmpty().filter { it.endsWith(".json") }.mapNotNull { it.removeSuffix(".json").toLongOrNull() }.sortedDescending()
    fun ler(id: Long) = ler(arquivo(id))
    fun gravar(id: Long, j: JSONObject) = gravar(arquivo(id), j)
    fun noites(): List<Long> = ids(pasta)
    fun recentes(dias: Int = 7) = noites().count { System.currentTimeMillis() - it < dias * 86_400_000L }
    fun lugarDaNoite(): Lugar? = when (val l = lugar) { -2 -> null; -1 -> Lugar.todos.let { it[noites().size % it.size] }; else -> Lugar.todos.getOrNull(l) }

    /** Relato da manhã. Devolve true se for hora de pausar. */
    fun relatar(id: Long, r: JSONObject): Boolean {
        val j = ler(id) ?: JSONObject().put("inicio", id)
        val primeira = !j.has("relato")
        j.put("relato", r); gravar(id, j)
        val marcas = r.optJSONArray("marcas").lista()
        // Mudar um relato antigo não mexe de novo no volume.
        if (primeira && j.optInt("toques") > 0) { val f = j.optBoolean("fone"); volume(f, Cuidado.ajustar(volume(f), "acordou" in marcas, "ouvi" in marcas || "acordou" in marcas)) }
        val ruins = noites().mapNotNull { ler(it)?.optJSONObject("relato") }.map { it.optJSONArray("marcas").lista().any { m -> m == "mal" || m == "medo" } }
        val p = Cuidado.pausar("irreal" in marcas, ruins)
        if (p) pausaAte = System.currentTimeMillis() + Cuidado.PAUSA_DIAS * 86_400_000L
        return p
    }
    fun contadas(): List<NoiteContada> = noites().mapNotNull { id -> val j = ler(id) ?: return@mapNotNull null; val m = j.optJSONObject("relato")?.optJSONArray("marcas")?.lista() ?: return@mapNotNull null
        NoiteContada(j.optString("foco"), j.optString("lugar"), if (j.optBoolean("fone")) "Com fone" else "Alto-falante", j.optInt("comRelogio") > 60, j.optInt("toques"), "lucido" in m, "saida" in m) }

    // ---- relatos soltos ----
    fun relatos(): List<Long> = ids(soltos)
    fun relato(id: Long) = ler(File(soltos, "$id.json"))
    fun gravarRelato(id: Long, j: JSONObject) = gravar(File(soltos, "$id.json"), j)
    fun audioRelato(id: Long) = File(soltos, "$id.m4a")
    fun apagarRelato(id: Long) { File(soltos, "$id.json").delete(); audioRelato(id).delete() }

    fun data(t: Long) = SimpleDateFormat("EEE, d MMM", Locale("pt", "BR")).format(Date(t)).replace(".", "")
    fun hora(t: Long) = SimpleDateFormat("H:mm", Locale("pt", "BR")).format(Date(t))!!

    fun resumo(): String = (noites().take(30).mapNotNull { id -> ler(id)?.let { j -> id to texto(id, j) } } +
        relatos().take(30).mapNotNull { id -> relato(id)?.let { id to "${data(id)}, ${hora(id)}. ${it.optString("tipo")}\n${it.optString("texto")}" } }).sortedByDescending { it.first }.joinToString("\n\n") { it.second }
    private fun texto(id: Long, j: JSONObject): String {
        val v = NoiteVista(j, id); val r = j.optJSONObject("relato"); val m = r?.optJSONArray("marcas").lista()
        return listOfNotNull("${data(id)}: ${j.optString("foco")}, ${j.optString("lugar").ifEmpty { "sem lugar" }}, som por ${j.optString("saida").ifEmpty { "Celular" }}",
            v.resumo?.let { s -> "Dormiu ${s.adormeceu?.let { hora(v.quando(it)) } ?: "?"}, acordou ${s.ultimaDormindo?.let { hora(v.quando(it)) } ?: "?"}. REM ${tempo(s.minutos(Fase.REM))}. Despertares: ${s.despertares.joinToString { hora(v.quando(it.ini)) }.ifEmpty { "nenhum" }}" },
            "Sinais: ${v.sinais.size}" + (if (v.sinais.isNotEmpty()) ", das ${hora(v.quando(v.sinais.first()))} às ${hora(v.quando(v.sinais.last()))}" else ""),
            v.marcas.joinToString { "${hora(it.t)} ${it.nome}" }.ifEmpty { null },
            if (r == null) "Sem relato" else "Marquei: ${m.joinToString { MARCAS[it] ?: it }.ifEmpty { "nada" }}", r?.optString("texto")?.ifEmpty { null }).joinToString("\n")
    }

    companion object {
        val MARCAS = linkedMapOf("sonhei" to "Lembro de um sonho", "ouvi" to "Ouvi o sinal no sonho", "lucido" to "Percebi que era sonho", "saida" to "Senti sair do corpo",
            "acordou" to "O sinal me acordou", "mal" to "Dormi mal", "medo" to "Tive medo", "irreal" to "Senti irrealidade ou confusão, já acordado")
        val TIPOS = listOf("Sonho", "Sonho lúcido", "Viagem astral", "Meditação")
        fun tempo(min: Double) = min.toInt().let { if (it >= 60) "${it / 60} h ${it % 60} min" else "$it min" }
    }
}
fun JSONArray?.lista(): List<String> = if (this == null) emptyList() else (0 until length()).map { getString(it) }

/** Lê o arquivo de uma noite e calcula fases, horários e marcas. */
class NoiteVista(j: JSONObject, id: Long) {
    data class Marca(val t: Long, val tipo: String) { val nome get() = NOMES[tipo] ?: tipo }
    val zero = id + j.optLong("treinoMs")
    private val linha = j.optJSONArray("linha") ?: JSONArray()
    val epocas = if (linha.length() == 0) 0 else linha.getJSONArray(linha.length() - 1).getInt(0) + 1
    val sinais = ArrayList<Int>()
    val rem = arrayOfNulls<Double>(epocas)
    val trechos: List<Trecho>?
    val resumo: Resumo?
    val marcas = (j.optJSONArray("marcas") ?: JSONArray()).let { a -> (0 until a.length()).map { i -> a.getJSONObject(i).let { Marca(it.getLong("t"), it.getString("tipo")) } } }
    /** Fases lidas do Samsung Health: início, fim e fase. */
    val samsung = (j.optJSONArray("samsung") ?: JSONArray()).let { a -> (0 until a.length()).map { i -> a.getJSONArray(i).let { x -> Triple(x.getLong(0), x.getLong(1), Fase.entries[x.getInt(2)]) } } }
    init {
        val at = MutableList(epocas) { 0.0 }; val fc = MutableList<Double?>(epocas) { null }
        for (i in 0 until linha.length()) { val a = linha.getJSONArray(i); val e = a.getInt(0); if (e < 0) continue; at[e] = a.getDouble(2); rem[e] = a.getDouble(1).takeIf { it >= 0 }; fc[e] = a.getDouble(3).takeIf { it > 0 }; if (a.getDouble(4) > 0) sinais += e }
        trechos = Fases.trechos(at, fc); resumo = trechos?.let { Resumo(it, sinais) }
    }
    fun quando(e: Int) = zero + e * 30_000L
    fun samsungMin(f: Fase) = samsung.filter { it.third == f }.sumOf { (it.second - it.first) / 60000.0 }
    fun sinaisNoRemSamsung() = sinais.count { s -> val t = quando(s); samsung.any { it.third == Fase.REM && t >= it.first && t < it.second } }
    companion object { val NOMES = mapOf("acordei" to "Você marcou que acordou", "lucido" to "Você marcou lucidez", "nota" to "Nota de voz", "foneSaiu" to "Fone desconectou", "foneEntrou" to "Fone conectou", "voz" to "Voz para voltar ao sonho", "relogioSaiu" to "Relógio sem contato", "relogioVoltou" to "Relógio de volta") }
}
