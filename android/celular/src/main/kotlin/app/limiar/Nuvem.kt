package app.limiar

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64
import java.util.concurrent.Executors

/** Cópia de segurança opcional. Desligada até a pessoa pedir; o app funciona igual sem ela. */
class Nuvem(c: Context, private val rede: (String, JSONObject) -> Any? = ::chamar) {
    class Falha(val motivo: String) : Exception(motivo)
    private val d = Diario(c)
    /** Separado dos ajustes, para o código nunca ir junto na cópia. */
    private val p = c.getSharedPreferences("nuvem", 0)
    val codigo: String? get() = p.getString("codigo", null)
    val ligada get() = codigo != null
    val ultima: Long get() = p.getLong("ultima", 0)
    val erro: String? get() = p.getString("erro", null)

    // ---- o que vai na cópia ----
    private fun ajustes() = JSONObject().also { o -> d.prefs.all.filterKeys { it !in FICAM }.toSortedMap().forEach { (k, v) -> val t = when (v) { is Int -> "i"; is Long -> "l"; is Float -> "f"; is Boolean -> "b"; is String -> "s"; else -> return@forEach }; o.put(k, JSONArray().put(t).put(v.toString())) } }.toString()
    private fun aplicaAjustes(s: String) { val o = JSONObject(s); d.prefs.edit().apply { o.keys().forEach { k -> if (k in FICAM) return@forEach; val a = o.getJSONArray(k); val v = a.getString(1); when (a.getString(0)) { "i" -> putInt(k, v.toInt()); "l" -> putLong(k, v.toLong()); "f" -> putFloat(k, v.toFloat()); "b" -> putBoolean(k, v.toBoolean()); "s" -> putString(k, v) } } }.commit() }
    private fun nomes() = listOf("ajustes") + d.noites().filter { it != d.ativa }.map { "noite/$it" } + d.relatos().map { "relato/$it" }
    private fun id(n: String) = n.substringAfter('/').toLong()
    private fun le(n: String): String? = when { n == "ajustes" -> ajustes(); n.startsWith("noite/") -> d.ler(id(n))?.toString(); else -> d.relato(id(n))?.toString() }
    private fun guarda(n: String, s: String) { when { n == "ajustes" -> aplicaAjustes(s); n.startsWith("noite/") -> d.gravar(id(n), JSONObject(s)); n.startsWith("relato/") -> d.gravarRelato(id(n), JSONObject(s)) } }
    private fun apaga(n: String) { when { n.startsWith("noite/") -> d.arquivo(id(n)).delete(); n.startsWith("relato/") -> d.apagarRelato(id(n)) } }
    private fun marca(s: String) = Cofre.hex(Cofre.sha(s.toByteArray())).take(24)

    // ---- ações; chamar fora da linha principal ----
    fun criar(): String { val f = Cofre.novo(); rede("limiar_criar", JSONObject().put("p_chave", f.acesso)); p.edit().clear().putString("codigo", f.codigo).commit(); sincronizar(); return f.codigo }
    /** Entra com um código que já existe. Os ajustes da nuvem valem; noites e relatos deste celular são mantidos. */
    fun entrar(codigo: String) {
        val f = Cofre.ler(codigo) ?: throw Falha("codigo"); rede("limiar_lista", JSONObject().put("p_chave", f.acesso))
        p.edit().clear().putString("codigo", f.codigo).putBoolean("recebe", true).commit(); sincronizar()
    }
    fun desligar() { p.edit().clear().commit() }
    fun apagarTudo() { Cofre.ler(codigo ?: return)?.let { rede("limiar_apaga", JSONObject().put("p_chave", it.acesso)) }; desligar() }

    // ---- envio anônimo para melhorar o detector ----
    /** Só noites que ensinam algo: com relógio por 2 h ou mais e com as fases do Samsung Health. */
    fun paraDoar() = d.noites().filter { id -> id != d.ativa && d.ler(id)?.let { it.optInt("comRelogio") >= 240 && !it.optBoolean("doada") && (it.optJSONArray("samsung")?.length() ?: 0) > 0 && Diario.modoDe(it) != Modo.COCHILO } == true }
    fun doadas() = d.noites().count { d.ler(it)?.optBoolean("doada") == true }
    /** Só números, contados em épocas de 30 s desde o começo. Nada de data, texto, lugar ou resposta do diário. */
    fun pacote(id: Long): JSONObject? {
        val j = d.ler(id) ?: return null; val v = NoiteVista(j, id); if (v.epocas == 0) return null
        val at = arrayOfNulls<Any>(v.epocas); val fc = arrayOfNulls<Any>(v.epocas); val l = j.optJSONArray("linha") ?: return null
        fun r(x: Double, c: Double) = Math.round(x * c) / c
        for (i in 0 until l.length()) { val a = l.getJSONArray(i); val e = a.getInt(0); if (e !in 0 until v.epocas) continue; at[e] = r(a.getDouble(2), 1e4); a.getDouble(3).takeIf { it > 0 }?.let { fc[e] = r(it, 10.0) } }
        fun lista(x: Array<Any?>) = JSONArray().also { o -> x.forEach { o.put(it ?: JSONObject.NULL) } }
        val fases = JSONArray(); v.samsung.forEach { (i, f, s) -> val a = ((i - v.zero) / 30_000.0).coerceIn(0.0, v.epocas.toDouble()); val b = ((f - v.zero) / 30_000.0).coerceIn(0.0, v.epocas.toDouble()); if (b > a) fases.put(JSONArray().put(r(a, 10.0)).put(r(b, 10.0)).put(s.ordinal)) }
        if (fases.length() == 0) return null
        return JSONObject().put("v", 1).put("at", lista(at)).put("fc", lista(fc)).put("rem", lista(Array(v.epocas) { v.rem[it]?.let { x -> r(x, 1e3) } })).put("fases", fases)
    }
    private fun sorteia(n: Int) = Cofre.hex(ByteArray(n).also(java.security.SecureRandom()::nextBytes))
    fun autorizar() { if (d.doador.isEmpty()) d.doador = sorteia(32); d.doando = true; doar() }
    fun doar() { synchronized(TRAVA) {
        if (!d.doando || d.doador.isEmpty() || Noite.fase != Noite.Momento.NADA) return
        for (id in paraDoar().take(40)) { val p = pacote(id) ?: continue
            // O número da noite fica guardado antes do envio: se a rede cair, repetir não duplica.
            val j = d.ler(id) ?: continue; val n = j.optString("doacao").ifEmpty { sorteia(16).also { d.gravar(id, j.put("doacao", it)) } }
            rede("limiar_doa", JSONObject().put("p_doador", d.doador).put("p_noite", n).put("p_dado", p)); d.ler(id)?.let { d.gravar(id, it.put("doada", true)) } }
    } }
    fun desfazer() { synchronized(TRAVA) {
        if (d.doador.isNotEmpty()) rede("limiar_desfaz", JSONObject().put("p_doador", d.doador)); d.doando = false; d.doador = ""
        for (id in d.noites()) d.ler(id)?.takeIf { it.has("doacao") }?.let { it.remove("doacao"); it.remove("doada"); d.gravar(id, it) }
    } }

    fun sincronizar() { synchronized(TRAVA) {
        val f = Cofre.ler(codigo ?: return) ?: return
        // No meio de uma noite nada muda por baixo do app.
        if (Noite.fase != Noite.Momento.NADA) return
        try { troca(f); p.edit().putLong("ultima", System.currentTimeMillis()).remove("erro").commit() }
        catch (e: Falha) { p.edit().putString("erro", e.motivo).commit(); throw e }
    } }
    private fun troca(f: Cofre) {
        // O que este celular já sabe de cada item: [marca do conteúdo, versão na nuvem].
        val sei = JSONObject(p.getString("sei", "{}")!!); fun anota(n: String, m: String?, v: Long) { if (m == null) sei.remove(n) else sei.put(n, JSONArray().put(m).put(v)); p.edit().putString("sei", sei.toString()).commit() }
        val la = HashMap<String, Pair<Long, Boolean>>(); (rede("limiar_lista", JSONObject().put("p_chave", f.acesso)) as JSONArray).let { a -> for (i in 0 until a.length()) a.getJSONArray(i).let { la[it.getString(0)] = it.getLong(1) to it.getBoolean(2) } }
        val recebe = p.getBoolean("recebe", false); val aqui = nomes().toSet(); val vistos = HashSet<String>(); val baixar = ArrayList<String>()
        fun envia(n: String, s: String?, base: Long) {
            val v = (rede("limiar_envia", JSONObject().put("p_chave", f.acesso).put("p_nome", f.nome(n)).put("p_base", base).put("p_dado", s?.let { Base64.getEncoder().encodeToString(f.fecha(n, it.toByteArray())) } ?: JSONObject.NULL)) as Number).toLong()
            if (v > 0) anota(n, s?.let(::marca), v) // -1: outro celular mudou agora; resolve na próxima vez
        }
        for (n in aqui + sei.keys().asSequence().toList()) {
            val h = f.nome(n); vistos += h; val s = if (n in aqui) le(n) ?: continue else null; val a = sei.optJSONArray(n); val (v, some) = la[h] ?: (0L to false)
            val mudouAqui = s?.let(::marca) != a?.getString(0); val mudouLa = v != 0L && v != (a?.getLong(1) ?: 0L)
            when {
                !mudouLa && mudouAqui -> envia(n, s, v)
                !mudouLa && v == 0L -> envia(n, s, 0) // sumiu de lá: manda de novo
                !mudouLa -> Unit
                // Apagado no outro celular. Se aqui foi editado depois, o texto daqui fica.
                some -> if (s == null) anota(n, null, 0) else if (a != null && !mudouAqui) { apaga(n); anota(n, null, 0) } else envia(n, s, v)
                else -> baixar += h
            }
        }
        baixar += la.filter { (h, x) -> h !in vistos && !x.second }.keys
        for (l in baixar.chunked(20)) { val a = rede("limiar_baixa", JSONObject().put("p_chave", f.acesso).put("p_nomes", JSONArray(l))) as JSONArray
            for (i in 0 until a.length()) { val o = a.getJSONObject(i); if (o.isNull("dado")) continue; val h = o.getString("nome"); val v = o.getLong("versao")
                val (n, b) = f.abre(h, Base64.getDecoder().decode(o.getString("dado"))) ?: throw Falha("dado"); val s = String(b); if (n != "ajustes" && !NOME.matches(n)) continue
                val meu = if (n in nomes()) le(n) else null; val a0 = sei.optJSONArray(n)
                val editado = meu != null && marca(meu) != marca(s) && marca(meu) != a0?.getString(0)
                // Os dois lados mudaram: fica o daqui, a não ser que só o de lá tenha relato ou que o código acabou de entrar.
                val ficaAqui = editado && if (n == "ajustes") !recebe else !(JSONObject(s).has("relato") && !JSONObject(meu!!).has("relato"))
                if (ficaAqui) envia(n, meu, v) else { if (meu == null || marca(meu) != marca(s)) guarda(n, s); le(n)?.let { anota(n, marca(it), v) } } } }
        if (recebe) p.edit().remove("recebe").commit()
    }

    companion object {
        /** Endereço e chave pública do projeto, postos na montagem (veja o README). A chave só abre as funções limiar_, e nada sai delas sem o código. */
        private val URL_BASE = BuildConfig.NUVEM_URL + "/rest/v1/rpc/"
        private val CHAVE = BuildConfig.NUVEM_CHAVE
        private val FICAM = setOf("mascara", "ativa", "aceito")
        private val NOME = Regex("(noite|relato)/\\d{1,16}")
        private val TRAVA = Any()
        private val fila = Executors.newSingleThreadExecutor()
        private val mao = Handler(Looper.getMainLooper())
        /** Roda [f] fora da tela e devolve null se deu certo, ou o texto do erro. */
        fun fazer(f: () -> Unit, fim: (String?) -> Unit = {}) { fila.execute { val e = try { f(); null } catch (e: Falha) { texto(e.motivo) } catch (e: Exception) { texto("") }; mao.post { fim(e) } } }
        fun texto(m: String) = when (m) {
            "sem_nuvem" -> tr("Esta versão do app foi montada sem a nuvem.", "This version of the app was built without the cloud.")
            "rede" -> tr("Sem conexão com a nuvem agora. Seus dados continuam neste celular.", "Cannot reach the cloud right now. Your data is still on this phone.")
            "codigo" -> tr("Esse código tem algum erro. Confira letra por letra.", "There is a mistake in that code. Check it letter by letter.")
            "sem_cofre" -> tr("Não há cópia na nuvem com esse código. Ela pode ter sido apagada.", "There is no cloud backup with that code. It may have been deleted.")
            "cofre_cheio" -> tr("A sua cópia chegou ao limite de espaço.", "Your backup has reached its storage limit.")
            "doacoes_cheias" -> tr("O limite de envios foi atingido. O app tenta de novo depois.", "The upload limit was reached. The app will try again later.")
            "nuvem_cheia", "muitos_cofres" -> tr("A nuvem está sem espaço para novas cópias agora.", "The cloud has no room for new backups right now.")
            else -> tr("Não consegui sincronizar. Seus dados continuam neste celular.", "I could not sync. Your data is still on this phone.")
        }
        fun chamar(funcao: String, corpo: JSONObject): Any? {
            if (BuildConfig.NUVEM_URL.isEmpty() || BuildConfig.NUVEM_CHAVE.isEmpty()) throw Falha("sem_nuvem")
            val (cod, s) = try { (URL(URL_BASE + funcao).openConnection() as HttpURLConnection).run { try { requestMethod = "POST"; connectTimeout = 15_000; readTimeout = 30_000; doOutput = true
                setRequestProperty("apikey", CHAVE); setRequestProperty("Content-Type", "application/json"); outputStream.use { it.write(corpo.toString().toByteArray()) }
                responseCode to ((if (responseCode < 400) inputStream else errorStream)?.use { String(it.readBytes()) } ?: "") } finally { disconnect() } } } catch (e: java.io.IOException) { throw Falha("rede") }
            if (cod >= 400) throw Falha(runCatching { JSONObject(s).getString("message") }.getOrDefault("http $cod"))
            return if (s.isBlank()) null else JSONTokener(s).nextValue()
        }
    }
}
