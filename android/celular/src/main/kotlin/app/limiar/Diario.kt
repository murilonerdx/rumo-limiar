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

/** Como esta noite vai ser, já com o sorteio do teste. */
data class Config(val modo: Modo, val inicioH: Int, val som: Som, val mudo: Boolean = false, val teste: Pair<Long, Int>? = null, val canal: Canal = Canal.SOM, val luzMuda: Boolean = false)

/** Por onde o sinal chega. A luz precisa da máscara. */
enum class Canal(private val n: Nome) { SOM(Nome("Só som", "Sound only")), LUZ(Nome("Só luz", "Light only")), AMBOS(Nome("Som e luz", "Sound and light")); val nome get() = n.v }
data class Manha(val t: Long, val sonhos: Int, val lucidos: Int, val comApp: Boolean)

/** Guarda ajustes, noites e relatos neste aparelho. A cópia opcional fica em [Nuvem]. */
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
    var modo: Modo get() = Modo.entries[num("modo", 0)]; set(v) = num("modo", v.ordinal, Unit)
    var vigilia: Int get() = num("vigilia", 10); set(v) = num("vigilia", v, Unit)
    var janelaH: Double get() = num("janelaMin", 330) / 60.0; set(v) = num("janelaMin", (v * 60).toInt(), Unit)
    var aviso: Int get() = num("aviso", 1); set(v) = num("aviso", v, Unit)
    var refinar: Boolean get() = prefs.getBoolean("refinar", true); set(v) = sim("refinar", v)
    var ajuste: Ajuste get() = Ajuste(inicioH, rigor, vigilia, janelaH, aviso); set(a) { inicioH = a.inicioH; rigor = a.rigor; vigilia = a.vigilia; janelaH = a.janelaH; aviso = a.aviso }
    /** Mudanças feitas pelo app, da mais nova para a mais velha: noite e motivo. */
    val mudancas: List<Pair<Long, String>> get() = JSONArray(prefs.getString("mudancas", "[]")).let { a -> (a.length() - 1 downTo 0).map { i -> a.getJSONArray(i).let { it.getLong(0) to it.getString(1) } } }
    // ---- ajuste fino ----
    var sinal: Som get() = Som.entries[num("som", 0)]; set(v) = num("som", v.ordinal, Unit)
    var frase: String get() = prefs.getString("frase", "")!!; set(v) = prefs.edit().putString("frase", v).apply()
    var avisos: List<String> get() = JSONArray(prefs.getString("avisos", "[]")).lista(); set(v) = prefs.edit().putString("avisos", JSONArray(v).toString()).apply()
    var repete: Int get() = num("repete", 0); set(v) = num("repete", v, Unit)
    var pausas: Int get() = num("pausas", 100); set(v) = num("pausas", v, Unit)
    var vozRitmo: Float get() = num("ritmo", 82) / 100f; set(v) = num("ritmo", Math.round(v * 100), Unit)
    var vozTom: Float get() = num("tom", 95) / 100f; set(v) = num("tom", Math.round(v * 100), Unit)
    var cada: Int get() = num("cada", 1); set(v) = num("cada", v, Unit)
    var maximo: Int get() = num("maximo", 0); set(v) = num("maximo", v, Unit)
    var subida: Int get() = num("subida", 6); set(v) = num("subida", v, Unit)
    var cochiloMin: Int get() = num("cochiloMin", 90); set(v) = num("cochiloMin", v, Unit)
    /** Exigência pessoal do detector, em centésimos. 0 usa a do ajuste "Quando tocar". */
    var limiar: Int get() = num("limiar", 0); set(v) = num("limiar", v, Unit)
    val pessoal get() = Pessoal(frase, avisos, repete, pausas / 100.0)
    /** Aprende o corte do detector com as próprias noites, sem precisar do Samsung Health. */
    var aprender: Boolean get() = prefs.getBoolean("aprender", true); set(v) = sim("aprender", v)
    /** Corte em uso: o calibrado com o Samsung Health vem antes do aprendido. Durante um teste, fica parado. */
    fun corte(): Double? = if (testeId != 0L) prefs.getFloat("corteTeste", 0f).toDouble().takeIf { it > 0 } else corteAtual()
    private fun corteAtual() = if (limiar > 0) limiar / 100.0 else if (aprender) Perfil.corte(chances(), rigor) else null
    /** Chances de REM depois de 4 h, nas últimas noites. */
    fun chances(): List<List<Double>> = noites().asSequence().mapNotNull { id -> ler(id)?.takeIf { modoDe(it) != Modo.COCHILO && it.optInt("comRelogio") >= 120 } }.map { j -> val a = j.optJSONArray("linha") ?: JSONArray(); (0 until a.length()).mapNotNull { i -> a.getJSONArray(i).let { l -> l.getDouble(1).takeIf { x -> x >= 0 && l.getInt(0) >= 480 } } } }.filter { it.size >= 120 }.take(14).toList()
    fun estilo(noite: Boolean) = Estilo(cada, if (maximo == 0) Int.MAX_VALUE else maximo, subida / 100.0, if (noite) corte() else if (limiar > 0) limiar / 100.0 else null)
    /** REM de cada noite, da mais nova para a mais velha, com a hora em que a pessoa adormeceu. */
    fun remDasNoites(): List<Pair<Long, NoiteRem>> = noites().take(60).mapNotNull { id ->
        val j = ler(id)?.takeIf { modoDe(it) != Modo.COCHILO } ?: return@mapNotNull null; val v = NoiteVista(j, id)
        if (v.samsung.isNotEmpty()) { val s = v.samsung.sortedBy { it.first }; val t0 = s.firstOrNull { it.third != Fase.ACORDADO }?.first ?: return@mapNotNull null; val n = ((s.maxOf { it.second } - t0) / 30_000).toInt().coerceIn(0, 2880)
            val rem = BooleanArray(n); s.filter { it.third == Fase.REM }.forEach { x -> for (e in ((x.first - t0) / 30_000).toInt().coerceAtLeast(0) until ((x.second - t0) / 30_000).toInt().coerceAtMost(n)) rem[e] = true }; t0 to NoiteRem(Perfil.inicios(rem.toList()), 1.0) }
        else { val r = v.resumo ?: return@mapNotNull null; val a = r.adormeceu ?: return@mapNotNull null; if (r.dormindo < 180) return@mapNotNull null; val rem = BooleanArray(v.epocas - a); r.trechos.filter { it.fase == Fase.REM }.forEach { for (e in it.ini - a until it.fim - a) if (e in rem.indices) rem[e] = true }; v.quando(a) to NoiteRem(Perfil.inicios(rem.toList()), .5) }
    }
    fun restaurar() = prefs.edit().apply { listOf("som", "repete", "pausas", "ritmo", "tom", "cada", "maximo", "subida", "cochiloMin", "limiar", "aprender", "inicioH", "rigor", "vigilia", "janelaMin", "aviso", "treino").forEach(::remove) }.apply()
    private val arquivoVoz = File(c.filesDir, "sinal_voz.pcm")
    fun voz(): ShortArray? = arquivoVoz.takeIf { it.exists() }?.readBytes()?.let { b -> ShortArray(b.size / 2).also { java.nio.ByteBuffer.wrap(b).asShortBuffer().get(it) } }
    fun guardarVoz(bruto: ShortArray): Boolean { val v = Sinal.preparaVoz(bruto) ?: return false; arquivoVoz.writeBytes(java.nio.ByteBuffer.allocate(v.size * 2).also { it.asShortBuffer().put(v) }.array()); return true }

    /** Envio anônimo de noites: chave sorteada, sem ligação com o código da cópia. Vazia quando nunca autorizou ou já apagou. */
    var doador: String get() = prefs.getString("doador", "")!!; set(v) = prefs.edit().putString("doador", v).apply()
    var doando: Boolean get() = prefs.getBoolean("doando", false); set(v) = sim("doando", v)

    // ---- teste pessoal ----
    /** Semente do teste em curso, ou 0. Ela também identifica o teste em cada noite. */
    var testeId: Long get() = prefs.getLong("teste", 0); private set(v) = prefs.edit().putLong("teste", v).apply()
    val pergunta: Pergunta? get() = if (testeId == 0L) null else Pergunta.entries[num("pergunta", 0)]
    var noiteDeTeste: Boolean get() = prefs.getBoolean("noiteDeTeste", true); set(v) = sim("noiteDeTeste", v)
    fun comecarTeste(p: Pergunta, semente: Long = java.security.SecureRandom().nextInt(Int.MAX_VALUE) + 1L) { prefs.edit().putFloat("corteTeste", (corteAtual() ?: 0.0).toFloat()).apply(); num("pergunta", p.ordinal, Unit); noiteDeTeste = true; testeId = semente }
    private fun doTeste() = noites().mapNotNull { ler(it) }.filter { it.optLong("teste") == testeId && testeId != 0L }
    fun ladoDeHoje() = Teste.lado(testeId, doTeste().size)
    /** Placar de cada lado. Só contam as noites com relato. */
    fun placar(): List<Teste.Placar> = doTeste().filter { it.has("relato") }.let { n -> (0..1).map { l -> n.filter { it.optInt("lado") == l }.let { x -> Teste.Placar(x.size, x.sumOf { lucidos(it.optJSONObject("relato")) }) } } }
    fun encerrarTeste(resumo: String) { prefs.edit().putString("testes", JSONArray(prefs.getString("testes", "[]")).put(JSONArray().put(System.currentTimeMillis()).put(resumo)).toString()).apply(); testeId = 0 }
    val testes: List<Pair<Long, String>> get() = JSONArray(prefs.getString("testes", "[]")).let { a -> (a.length() - 1 downTo 0).map { i -> a.getJSONArray(i).let { it.getLong(0) to it.getString(1) } } }
    /** Nas noites às cegas, nada na tela pode revelar o lado antes do fim. */
    fun escondida(j: JSONObject) = testeId != 0L && j.optLong("teste") == testeId && pergunta!!.cego
    fun aplicar(p: Pergunta, lado: Int) { when (p) { Pergunta.VOZ -> if (lado == 0) sinal = Som.VOZ else if (sinal == Som.VOZ) sinal = Som.PADRAO; Pergunta.HORA -> inicioH = if (lado == 0) 4 else 6; Pergunta.JEITO -> modo = if (lado == 0) Modo.MADRUGADA else Modo.SINAIS; Pergunta.SOM, Pergunta.LUZ -> Unit } }

    fun config(real: Boolean): Config {
        val p = pergunta; val base = Config(modo, inicioH, sinal, canal = canal)
        if (!real || p == null || !noiteDeTeste) return base
        val l = ladoDeHoje(); val t = testeId to l
        return when (p) {
            Pergunta.SOM -> base.copy(modo = Modo.SINAIS, mudo = l == 1, teste = t)
            Pergunta.VOZ -> base.copy(modo = Modo.SINAIS, som = if (l == 0) Som.VOZ else sinal.takeIf { it != Som.VOZ } ?: Som.PADRAO, teste = t)
            Pergunta.HORA -> base.copy(modo = Modo.SINAIS, inicioH = if (l == 0) 4 else 6, teste = t)
            Pergunta.JEITO -> base.copy(modo = if (l == 0) Modo.MADRUGADA else Modo.SINAIS, teste = t)
            Pergunta.LUZ -> base.copy(modo = Modo.SINAIS, canal = Canal.AMBOS, luzMuda = l == 1, teste = t)
        }
    }
    /** A mesma configuração de uma noite que o sistema interrompeu. */
    fun configDa(id: Long): Config { val j = ler(id) ?: return config(false); return Config(modoDe(j), j.optInt("inicioH", inicioH), Som.entries.firstOrNull { it.name == j.optString("som") } ?: sinal, j.optBoolean("mudo"), if (j.has("teste")) j.getLong("teste") to j.optInt("lado") else null, Canal.entries.firstOrNull { it.name == j.optString("canal") } ?: Canal.SOM, j.optBoolean("luzMuda")) }

    // ---- sonhos lúcidos por semana ----
    /** Uma linha por manhã contada. Cochilos ficam de fora. */
    fun manhas(): List<Manha> {
        val a = noites().mapNotNull { id -> val j = ler(id) ?: return@mapNotNull null; val r = j.optJSONObject("relato") ?: return@mapNotNull null; if (modoDe(j) == Modo.COCHILO) null else Manha(maxOf(id + 6 * 3600_000L, j.optLong("fim")), r.optInt("sonhos", if ("sonhei" in r.optJSONArray("marcas").lista()) 1 else 0), lucidos(r), true) }
        val b = relatos().mapNotNull { id -> relato(id)?.takeIf { it.optString("tipo") == MANHA }?.let { Manha(id, it.optInt("sonhos"), it.optInt("lucidos"), false) } }
        return (a + b).distinctBy { data(it.t) + ano(it.t) }.sortedByDescending { it.t }
    }
    private fun ano(t: Long) = SimpleDateFormat("yyyy", Locale.ROOT).format(Date(t))
    /** Compara as fases do Samsung Health com a chance de REM do app, nas horas em que o sinal pode tocar. */
    fun calibrar(): Pair<Int, Calibragem.Resultado?> {
        val p = ArrayList<Pair<Double, Boolean>>(); var n = 0
        for (id in noites().take(40)) { val j = ler(id) ?: continue; if (modoDe(j) == Modo.COCHILO || !j.has("samsung")) continue; val v = NoiteVista(j, id); if (v.rem.count { it != null } < 240) continue; n++
            for (e in inicioH * 120 until v.epocas) { val t = v.quando(e) + 15_000; val x = v.rem[e] ?: continue; val s = v.samsung.firstOrNull { t >= it.first && t < it.second } ?: continue; p += x to (s.third == Fase.REM) } }
        return n to Calibragem.achar(p, n, corte() ?: rigor.cedo)
    }
    /** 0 decide sozinho, 1 sempre completo, 2 sempre curto. */
    var treino: Int get() = num("treino", 0); set(v) = num("treino", v, Unit)
    var vibrar: Boolean get() = prefs.getBoolean("vibrar", false); set(v) = sim("vibrar", v)
    var vozAoAcordar: Boolean get() = prefs.getBoolean("vozAoAcordar", false); set(v) = sim("vozAoAcordar", v)
    var toquesNoFone: Boolean get() = prefs.getBoolean("toquesNoFone", true); set(v) = sim("toquesNoFone", v)
    var fundo: Boolean get() = prefs.getBoolean("fundo", true); set(v) = sim("fundo", v)
    var aceito: Boolean get() = prefs.getBoolean("aceito", false); set(v) = sim("aceito", v)
    var pausaAte: Long get() = prefs.getLong("pausa", 0); set(v) = prefs.edit().putLong("pausa", v).apply()
    /** 0 igual ao celular, 1 português, 2 inglês. */
    var idioma: Int get() = num("idioma", 0); set(v) { num("idioma", v, Unit); Idioma.escolha = v }
    var binaural: Boolean get() = prefs.getBoolean("binaural", false); set(v) = sim("binaural", v)
    // ---- máscara de luz ----
    /** Endereço da máscara ligada a este celular, ou vazio. */
    var mascara: String get() = prefs.getString("mascara", "").orEmpty(); set(v) = prefs.edit().putString("mascara", v).apply()
    var canal: Canal get() = if (mascara.isEmpty()) Canal.SOM else Canal.entries.getOrElse(num("canal", 2)) { Canal.AMBOS }; set(v) = num("canal", v.ordinal, Unit)
    /** Brilho do sinal, de 0,03 a 1. */
    var brilho: Double get() = prefs.getFloat("brilho", .25f).toDouble(); set(v) = prefs.edit().putFloat("brilho", v.coerceIn(.03, 1.0).toFloat()).apply()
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
    /** Noites nos últimos 7 dias. Cochilos não contam. */
    fun recentes(so: Modo? = null) = noites().takeWhile { System.currentTimeMillis() - it < 7 * 86_400_000L }.count { id -> ler(id)?.let(::modoDe).let { it != null && if (so == null) it != Modo.COCHILO else it == so } }
    fun sessoes(ate: Long = Long.MAX_VALUE): List<Pair<Long, Sessao>> = noites().filter { it <= ate }.mapNotNull { id ->
        val j = ler(id) ?: return@mapNotNull null; val r = j.optJSONObject("relato") ?: return@mapNotNull null
        id to Sessao(modoDe(j), Foco.entries.firstOrNull { it.id == j.optString("foco") } ?: Foco.LUCIDO, r.optInt("certo", -1), r.optJSONArray("marcas").lista().toSet(), j.optInt("toques")) }
    fun sugestao() = Refino.sugerir(foco, sessoes().map { it.second }, recentes(), recentes(Modo.MADRUGADA))
    fun lugarDaNoite(): Lugar? = when (val l = lugar) { -2 -> null; -1 -> Lugar.todos.let { it[noites().size % it.size] }; else -> Lugar.todos.getOrNull(l) }

    /** Relato da manhã. Devolve true se for hora de pausar. */
    fun relatar(id: Long, r: JSONObject): Boolean {
        val j = ler(id) ?: JSONObject().put("inicio", id)
        val primeira = !j.has("relato")
        j.put("relato", r); gravar(id, j)
        val marcas = r.optJSONArray("marcas").lista()
        // Mudar um relato antigo não mexe de novo no volume.
        if (primeira && testeId != 0L) { // Durante um teste nada muda, a não ser baixar um som que acorda.
            if ("acordou" in marcas && j.optInt("toques") > 0) j.optBoolean("fone").let { volume(it, volume(it) * .8) }
        } else if (primeira && refinar && r.optInt("certo", -1) != 2 && j.optInt("toques") > 0) { val f = j.optBoolean("fone"); volume(f, Cuidado.ajustar(volume(f), "acordou" in marcas, "ouvi" in marcas || "acordou" in marcas)) }
        // O brilho segue a mesma regra do volume: baixa se acordou, sobe pouco se nada foi notado.
        if (primeira && j.optInt("luzes") > 0) {
            if ("acordou" in marcas) brilho *= .8 else if (testeId == 0L && refinar && r.optInt("certo", -1) != 2 && "ouvi" !in marcas) brilho *= 1.12
        }
        val ruins = noites().mapNotNull { ler(it)?.optJSONObject("relato") }.map { it.optJSONArray("marcas").lista().any { m -> m == "mal" || m == "medo" } }
        val p = Cuidado.pausar("irreal" in marcas, ruins)
        if (p) pausaAte = System.currentTimeMillis() + Cuidado.PAUSA_DIAS * 86_400_000L
        if (primeira && refinar && !p && testeId == 0L) {
            val s = sessoes(id); val desde = prefs.getLong("ajustadoEm", 0)
            Refino.proximo(ajuste, s.map { it.second }, s.count { it.first > desde })?.let { m ->
                ajuste = m.ajuste
                prefs.edit().putLong("ajustadoEm", id).putString("mudancas", JSONArray(prefs.getString("mudancas", "[]")).put(JSONArray().put(id).put(m.texto)).toString()).apply()
                gravar(id, j.put("mudanca", m.texto))
            }
        }
        return p
    }
    fun contadas(): List<NoiteContada> = noites().mapNotNull { id -> val j = ler(id)?.takeIf { !escondida(it) } ?: return@mapNotNull null; val m = j.optJSONObject("relato")?.optJSONArray("marcas")?.lista() ?: return@mapNotNull null
        NoiteContada(j.optString("foco"), j.optString("lugar"), if (j.optBoolean("fone")) tr("Com fone", "With earbuds") else tr("Alto-falante", "Speaker"), j.optInt("comRelogio") > 60, j.optInt("toques"), "lucido" in m, "saida" in m, modoDe(j).nome) }

    // ---- relatos soltos ----
    fun relatos(): List<Long> = ids(soltos)
    fun relato(id: Long) = ler(File(soltos, "$id.json"))
    fun gravarRelato(id: Long, j: JSONObject) = gravar(File(soltos, "$id.json"), j)
    fun audioRelato(id: Long) = File(soltos, "$id.m4a")
    fun apagarRelato(id: Long) { File(soltos, "$id.json").delete(); audioRelato(id).delete() }

    /** Só o que foi escrito, para procurar o que se repete. */
    fun textos(): List<String> = noites().take(120).mapNotNull { ler(it)?.optJSONObject("relato")?.optString("texto") } + relatos().take(120).mapNotNull { relato(it)?.optString("texto") }

    fun data(t: Long) = SimpleDateFormat(tr("EEE, d MMM", "EEE, MMM d"), Idioma.local).format(Date(t)).replace(".", "")
    fun hora(t: Long) = SimpleDateFormat("H:mm", Idioma.local).format(Date(t))!!

    fun resumo(): String = (noites().take(30).mapNotNull { id -> ler(id)?.let { j -> id to texto(id, j) } } +
        relatos().take(30).mapNotNull { id -> relato(id)?.let { id to "${data(id)}, ${hora(id)}. ${mostra(it.optString("tipo"))}${CERTO[it.optInt("certo", -1)]?.let { c -> tr(". Deu certo? $c", ". Did it work? $c") } ?: ""}\n${it.optString("texto")}" } }).sortedByDescending { it.first }.joinToString("\n\n") { it.second }
    private fun texto(id: Long, j: JSONObject): String {
        val v = NoiteVista(j, id); val r = j.optJSONObject("relato"); val m = r?.optJSONArray("marcas").lista()
        return listOfNotNull(tr("${data(id)}: ${modoDe(j).nome}, ${j.optString("foco")}, ${j.optString("lugar").ifEmpty { "sem lugar" }}, som por ${j.optString("saida").ifEmpty { "Celular" }}", "${data(id)}: ${modoDe(j).nome}, ${mostra(j.optString("foco"))}, ${mostra(j.optString("lugar")).ifEmpty { "no place" }}, sound from ${mostra(j.optString("saida").ifEmpty { "Celular" })}"),
            v.resumo?.let { s -> tr("Dormiu ${s.adormeceu?.let { hora(v.quando(it)) } ?: "?"}, acordou ${s.ultimaDormindo?.let { hora(v.quando(it)) } ?: "?"}. REM ${tempo(s.minutos(Fase.REM))}. Despertares: ${s.despertares.joinToString { hora(v.quando(it.ini)) }.ifEmpty { "nenhum" }}", "Fell asleep ${s.adormeceu?.let { hora(v.quando(it)) } ?: "?"}, woke up ${s.ultimaDormindo?.let { hora(v.quando(it)) } ?: "?"}. REM ${tempo(s.minutos(Fase.REM))}. Awakenings: ${s.despertares.joinToString { hora(v.quando(it.ini)) }.ifEmpty { "none" }}") },
            if (escondida(j)) tr("Sinais: escondidos até o fim do teste", "Cues: hidden until the test ends") else tr("Sinais: ${v.sinais.size}", "Cues: ${v.sinais.size}") + (if (v.sinais.isNotEmpty()) tr(", das ${hora(v.quando(v.sinais.first()))} às ${hora(v.quando(v.sinais.last()))}", ", from ${hora(v.quando(v.sinais.first()))} to ${hora(v.quando(v.sinais.last()))}") else ""),
            v.marcas.joinToString { "${hora(it.t)} ${it.nome}" }.ifEmpty { null },
            if (r != null) tr("Sonhos lúcidos: ${lucidos(r)}", "Lucid dreams: ${lucidos(r)}") else null,
            if (r == null) tr("Sem relato", "No report") else tr("Deu certo? ${CERTO[r.optInt("certo", -1)] ?: "Não respondi"}. Marquei: ${m.joinToString { nomeDaMarca(it) }.ifEmpty { "nada" }}", "Did it work? ${CERTO[r.optInt("certo", -1)] ?: "No answer"}. I marked: ${m.joinToString { nomeDaMarca(it) }.ifEmpty { "nothing" }}"), j.optString("mudanca").ifEmpty { null }?.let { tr("Ajuste automático: $it", "Automatic adjustment: $it") }, r?.optString("texto")?.ifEmpty { null }).joinToString("\n")
    }

    companion object {
        val MARCAS get() = linkedMapOf("sonhei" to tr("Lembro de um sonho", "I remember a dream"), "ouvi" to tr("Ouvi o sinal no sonho", "I heard the cue in the dream"), "lucido" to tr("Percebi que era sonho", "I realized it was a dream"), "saida" to tr("Senti sair do corpo", "I felt myself leave my body"),
            "acordou" to tr("O sinal me acordou", "The cue woke me up"), "mal" to tr("Dormi mal", "I slept badly"), "medo" to tr("Tive medo", "I was afraid"), "irreal" to tr("Senti irrealidade ou confusão, já acordado", "Things felt unreal or confusing after I woke up"))
        const val MANHA = "Manhã sem o app"
        fun lucidos(r: JSONObject?) = if (r == null) 0 else r.optInt("lucidos", if ("lucido" in r.optJSONArray("marcas").lista()) 1 else 0)
        /** Perguntas que só fazem sentido em cada jeito de praticar. */
        val EXTRAS get() = mapOf(Modo.MADRUGADA to linkedMapOf("naoAcordei" to tr("Não acordei com o aviso", "I did not wake up with the alert"), "semSonho" to tr("Acordei sem lembrar de sonho", "I woke up with no dream to recall"), "semDormir" to tr("Demorei muito a dormir de novo", "It took me too long to fall back asleep")), Modo.COCHILO to linkedMapOf("semCochilo" to tr("Não consegui dormir", "I could not fall asleep")))
        fun nomeDaMarca(k: String) = MARCAS[k] ?: EXTRAS.values.firstNotNullOfOrNull { it[k] } ?: k
        val CERTO get() = linkedMapOf(2 to tr("Sim", "Yes"), 1 to tr("Em parte", "Partly"), 0 to tr("Não", "No"))
        fun modoDe(j: JSONObject) = Modo.entries.firstOrNull { it.name == j.optString("modo") } ?: Modo.SINAIS
        val TIPOS = listOf("Sonho", "Sonho lúcido", "Viagem astral", "Meditação")
        fun tempo(min: Double) = min.toInt().let { if (it >= 60) tr("${it / 60} h ${it % 60} min", "${it / 60} h ${it % 60} min") else "$it min" }
    }
}
fun JSONArray?.lista(): List<String> = if (this == null) emptyList() else (0 until length()).map { getString(it) }

/** Lê o arquivo de uma noite e calcula fases, horários e marcas. */
class NoiteVista(j: JSONObject, id: Long) {
    data class Marca(val t: Long, val tipo: String) { val nome get() = NOMES[tipo] ?: tipo }
    val zero = id + j.optLong("treinoMs")
    private val linha = j.optJSONArray("linha") ?: JSONArray()
    /** O maior número, e não o último: a hora do celular pode mudar no meio da noite. */
    val epocas = (0 until linha.length()).maxOfOrNull { linha.getJSONArray(it).getInt(0) + 1 }?.coerceIn(0, 2880) ?: 0
    val sinais = ArrayList<Int>()
    val rem = arrayOfNulls<Double>(epocas)
    val trechos: List<Trecho>?
    val resumo: Resumo?
    val marcas = (j.optJSONArray("marcas") ?: JSONArray()).let { a -> (0 until a.length()).map { i -> a.getJSONObject(i).let { Marca(it.getLong("t"), it.getString("tipo")) } } }
    /** Fases lidas do Samsung Health: início, fim e fase. */
    val samsung = (j.optJSONArray("samsung") ?: JSONArray()).let { a -> (0 until a.length()).map { i -> a.getJSONArray(i).let { x -> Triple(x.getLong(0), x.getLong(1), Fase.entries[x.getInt(2)]) } } }
    init {
        val at = MutableList(epocas) { 0.0 }; val fc = MutableList<Double?>(epocas) { null }
        for (i in 0 until linha.length()) { val a = linha.getJSONArray(i); val e = a.getInt(0); if (e !in 0 until epocas) continue; at[e] = a.getDouble(2); rem[e] = a.getDouble(1).takeIf { it >= 0 }; fc[e] = a.getDouble(3).takeIf { it > 0 }; if (a.getDouble(4) > 0) sinais += e }
        // O modelo de fases foi feito com noites inteiras; num cochilo ele não vale.
        trechos = if (Diario.modoDe(j) == Modo.COCHILO) null else Fases.trechos(at, fc); resumo = trechos?.let { Resumo(it, sinais) }
    }
    /** Minutos em que o detector do momento apontou REM. */
    val remProvavel get() = rem.count { it != null && it > .4 } / 2.0
    fun quando(e: Int) = zero + e * 30_000L
    fun samsungMin(f: Fase) = samsung.filter { it.third == f }.sumOf { (it.second - it.first) / 60000.0 }
    fun sinaisNoRemSamsung() = sinais.count { s -> val t = quando(s); samsung.any { it.third == Fase.REM && t >= it.first && t < it.second } }
    companion object { val NOMES get() = mapOf("acordei" to tr("Você marcou que acordou", "You marked that you woke up"), "lucido" to tr("Você marcou lucidez", "You marked lucidity"), "nota" to tr("Nota de voz", "Voice note"), "foneSaiu" to tr("Fone desconectou", "Earbuds disconnected"), "foneEntrou" to tr("Fone conectou", "Earbuds connected"), "voz" to tr("Voz para voltar ao sonho", "Voice to return to the dream"), "chamou" to tr("Aviso para acordar", "Wake-up alert"), "desperto" to tr("Você respondeu ao aviso", "You answered the alert"), "voltou" to tr("Hora de dormir de novo", "Time to go back to sleep"), "semResposta" to tr("Sem resposta ao aviso", "No answer to the alert"), "relogioSaiu" to tr("Relógio sem contato", "Watch out of reach"), "relogioVoltou" to tr("Relógio de volta", "Watch is back")) }
}
