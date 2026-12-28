package app.rumo

import org.json.*
import java.time.*
import kotlin.reflect.KProperty

/** Tudo o que a pessoa pode mudar. Um único texto, que também vai para o relógio. */
class Config(texto: String = "{}") {
    private val j = JSONObject(texto)
    fun texto() = j.toString()
    private inner class V<T>(val padrao: T) { @Suppress("UNCHECKED_CAST") operator fun getValue(a: Any?, p: KProperty<*>): T = when (padrao) { is Int -> j.optInt(p.name, padrao); is Double -> j.optDouble(p.name, padrao); is Boolean -> j.optBoolean(p.name, padrao); is Long -> j.optLong(p.name, padrao); else -> j.optString(p.name, padrao as String) } as T
        operator fun setValue(a: Any?, p: KProperty<*>, v: T) { j.put(p.name, v) } }
    var pronto by V(false); var nome by V(""); var cor by V(0)
    // Local
    var gps by V(true); /** Quando a posição foi medida. */ var localEm by V(0L); var lat by V(-23.5505); var lon by V(-46.6333); var cidade by V(""); val temLocal get() = j.has("lat")
    // Bússola: 0 leste, 1 nascer do sol de hoje, 2 norte, 3 sul, 4 oeste, 5 grau escolhido
    var alvo by V(0); var grau by V(90); var vibra by V(true)
    // Lugares
    var raio by V(1500); private var tiposT by V("METRO,COMER,CAFE")
    var tipos: Set<Tipo> get() = tiposT.split(',').mapNotNull { n -> Tipo.entries.firstOrNull { it.name == n } }.toSet(); set(v) { tiposT = v.joinToString(",") { it.name } }
    var predios by V(true); var luzMapa by V(true)
    // Trabalho
    var entrada by V(480); var almoco by V(720); var volta by V(780); var saida by V(1020); private var diasT by V("1,2,3,4,5"); var tolera by V(true)
    var dias: Set<Int> get() = diasT.split(',').mapNotNull { it.toIntOrNull() }.toSet(); set(v) { diasT = v.sorted().joinToString(",") }
    var pagamento by V(0); private var feriasT by V("")
    var ferias: LocalDate? get() = feriasT.takeIf { it.isNotEmpty() }?.let(LocalDate::parse); set(v) { feriasT = v?.toString() ?: "" }
    val turno get() = Turno(entrada, almoco, volta, saida, dias, tolera)
    // Céu e rituais
    private var intencoesT by V("AMOR,PROSPERIDADE,SONHOS")
    var intencoes: Set<Intencao> get() = intencoesT.split(',').mapNotNull { n -> Intencao.entries.firstOrNull { it.name == n } }.toSet(); set(v) { intencoesT = v.joinToString(",") { it.name } }
    var rituais: List<Ritual> get() = j.optJSONArray("rituais")?.let { a -> List(a.length()) { a.getJSONObject(it).let { r -> Ritual(r.getString("n"), r.getInt("f"), r.getInt("s")) } } } ?: emptyList(); set(v) { j.put("rituais", JSONArray(v.map { JSONObject().put("n", it.nome).put("f", it.fase).put("s", it.semana) })) }
    // Nascimento, para signo solar, lunar e ascendente
    var nasceu by V(""); var nasceuLat by V(0.0); var nasceuLon by V(0.0); var nasceuCidade by V(""); var nasceuFuso by V("")
    /** Instante do nascimento, ou null se faltar a data ou a cidade. */
    fun nascimento(z: ZoneId): Long? = if (nasceuCidade.isEmpty()) null else runCatching { LocalDateTime.parse(nasceu).atZone(if (nasceuFuso.isEmpty()) z else ZoneId.of(nasceuFuso)).toInstant().toEpochMilli() }.getOrNull()
    /** Como ler o zodíaco em todas as telas. */
    private var escolaT by V("TRADICIONAL"); var escola: Escola get() = Escola.entries.firstOrNull { it.name == escolaT } ?: Escola.TRADICIONAL; set(v) { escolaT = v.name }
    /** Planetas cujas horas avisam, entre 6h e 23h. */
    private var avisaHoraT by V(""); var avisaHora: Set<Planeta> get() = avisaHoraT.split(',').mapNotNull { n -> Planeta.entries.firstOrNull { it.name == n } }.toSet(); set(v) { avisaHoraT = v.joinToString(",") { it.name } }
    // Avisos
    var avisaTrabalho by V(true); var antes by V(10); var avisaLua by V(true); var avisaRitual by V(true); var horaRitual by V(540); var avisaRetro by V(true); var avisaEclipse by V(true); var avisaTransito by V(false); var avisaCurso by V(false)
    var lembretes: List<Lembrete> get() = j.optJSONArray("lembretes")?.let { a -> List(a.length()) { a.getJSONObject(it).let { r -> Lembrete(r.getLong("t"), r.getString("n")) } } } ?: emptyList(); set(v) { j.put("lembretes", JSONArray(v.map { JSONObject().put("t", it.quando).put("n", it.titulo) })) }
    // Modo ritual e SOS
    var minutosRitual by V(15); var contato by V("")
    // Ferramentas, na ordem escolhida
    private var ferramentasT by V("BUSSOLA,LUA,MAGIA,ASTROS,TRABALHO,PERTO,RITUAIS")
    var ferramentas: List<Ferramenta> get() = ferramentasT.split(',').mapNotNull { n -> Ferramenta.entries.firstOrNull { it.name == n } }; set(v) { ferramentasT = v.joinToString(",") { it.name } }
    fun direcao(hoje: LocalDate, z: ZoneId): Pair<Double, String> = when (alvo) { 1 -> (Ceu.nascer(hoje, z, lat, lon)?.let { Ceu.sol(it, lat, lon).azimute } ?: 90.0) to tr("Nascer do sol", "Sunrise"); 2 -> 0.0 to tr("Norte", "North"); 3 -> 180.0 to tr("Sul", "South"); 4 -> 270.0 to tr("Oeste", "West"); 5 -> Ceu.volta(grau.toDouble()) to "$grau°"; else -> 90.0 to tr("Leste", "East") }
}
enum class Ferramenta(private val nomeT: Nome) { BUSSOLA(Nome("Bússola", "Compass")), LUA(Nome("Lua e céu", "Moon and sky")), MAGIA(Nome("Painel mágico", "Magic panel")), ASTROS(Nome("Mapa astral de agora", "Sky chart right now")), TRABALHO(Nome("Trabalho", "Work")), PERTO(Nome("Lugares por perto", "Places nearby")), RITUAIS(Nome("Rituais", "Rituals")); val nome get() = nomeT.v }

data class Aviso(val quando: Long, val titulo: String, val texto: String)
object Avisos {
    /** O próximo aviso depois de [agora], olhando até 40 dias. */
    fun proximo(agora: Long, c: Config, p: Ponto, z: ZoneId): Aviso? { val hoje = Instant.ofEpochMilli(agora).atZone(z).toLocalDate(); for (i in -1L..40L) doDia(hoje.plusDays(i), c, p, z).filter { it.quando > agora }.minByOrNull { it.quando }?.let { return it }; return null }
    fun doDia(d: LocalDate, c: Config, p: Ponto, z: ZoneId): List<Aviso> { val r = ArrayList<Aviso>(); fun em(m: Int) = d.plusDays(m.floorDiv(1440).toLong()).atTime(m.mod(1440) / 60, m.mod(1440) % 60).atZone(z).toInstant().toEpochMilli()
        val t = c.turno
        val ferias = c.ferias; val folga = ferias != null && d >= ferias && d < ferias.plusDays(30)
        if (c.avisaTrabalho && t.trabalha(d) && !folga) { val b = p.batidas(d); val n = b.size
            if (n == 0) r += Aviso(em(t.entrada - c.antes), tr("Entrada às ${hm(t.entrada)}", "Clock in at ${hm(t.entrada)}"), tr("Faltam ${c.antes} minutos.", "${c.antes} minutes left."))
            if (n <= 1 && t.pausa > 0) r += Aviso(em(t.a), tr("Hora do almoço", "Lunch time"), tr("Volta às ${hm(t.v)}. Não esqueça de bater o ponto.", "Back at ${hm(t.v)}. Don't forget to clock out."))
            val v = if (n >= 2) b[1] + t.pausa else t.v; if (n <= 2 && t.pausa > 0) r += Aviso(em(v - 5), tr("Almoço acabando", "Lunch is almost over"), tr("Volta às ${hm(v)}.", "Back at ${hm(v)}."))
            val s = when { n == 0 -> t.s; n == 1 -> b[0] + t.jornada + t.pausa; n == 2 -> b[1] + t.pausa + t.jornada - (b[1] - b[0]); n == 3 -> b[2] + t.jornada - (b[1] - b[0]); else -> null }
            if (s != null) r += Aviso(em(s), tr("Hora de sair", "Time to leave"), tr("Jornada de ${dur(t.jornada)} completa. Bata o ponto.", "Workday of ${dur(t.jornada)} complete. Clock out.")) }
        if (c.avisaLua) for (f in listOf(Fase.NOVA, Fase.CHEIA)) if (Rituais.faseNoDia(f, d, z)) r += Aviso(em(c.horaRitual), tr("Hoje é ${f.nome.lowercase()}", "Today is the ${f.nome.lowercase()}"), tr("Lua em ${Ceu.signo(Astros.lon(Astro.LUA, em(c.horaRitual), c.escola))}.", "Moon in ${Ceu.signo(Astros.lon(Astro.LUA, em(c.horaRitual), c.escola))}."))
        if (c.avisaRitual) c.rituais.filter { Rituais.serve(it, d, z) && !(it.semana == 0 && it.fase <= 1) }.forEach { r += Aviso(em(c.horaRitual) + 1000, it.nome, tr("Hoje é um dia que você escolheu para este ritual.", "Today is a day you chose for this ritual.")) }
        if (c.avisaHora.isNotEmpty()) Ceu.horas(d, z, c.lat, c.lon).filter { it.planeta in c.avisaHora && it.ini >= em(360) && it.ini < em(1380) }.forEach { r += Aviso(it.ini, tr("Hora ${Magia.doPlaneta(it.planeta)}", "Hour ${Magia.doPlaneta(it.planeta)}"), tr("Favorece ${Magia.de(it.planeta).favorece}.", "Favors ${Magia.de(it.planeta).favorece}.")) }
        val ini = em(0); val fim = em(1440); fun acordado(t: Long) = t.coerceIn(em(480), em(1320))
        fun as_(t: Long) = Instant.ofEpochMilli(t).atZone(z).let { tr("às ${hm(it.hour * 60 + it.minute)}", "at ${hm(it.hour * 60 + it.minute)}") }
        c.lembretes.filter { it.quando in ini until fim }.forEach { r += Aviso(it.quando, it.titulo, tr("Este é o momento que você escolheu.", "This is the moment you chose.")) }
        if (c.avisaEclipse) Eclipses.TODOS.firstOrNull { it.quando in ini until fim && it.tipo != tr("penumbral", "penumbral") }?.let { r += Aviso(em(c.horaRitual) + 2000, tr("Hoje: ${it.nome.lowercase()}", "Today: ${it.nome.lowercase()}"), tr("Auge ${as_(it.auge(c.lat, c.lon))}, ${it.daqui(c.lat, c.lon)}.", "Peak ${as_(it.auge(c.lat, c.lon))}, ${it.daqui(c.lat, c.lon)}.") + if (it.solar) tr(" Nunca olhe para o Sol sem filtro próprio.", " Never look at the Sun without a proper filter.") else "") }
        if (c.avisaRetro) Eventos.estacoes(ini, fim).forEach { (a, t, retro) -> r += Aviso(acordado(t), if (retro) tr("${a.nome} fica retrógrado", "${a.nome} turns retrograde") else tr("${a.nome} volta ao movimento direto", "${a.nome} turns direct"), tr("Hoje, ${as_(t)}.", "Today, ${as_(t)}.")) }
        if (c.avisaTransito) c.nascimento(z)?.let { n -> val l = Eventos.transitos(ini, fim, n); if (l.isNotEmpty()) r += Aviso(em(c.horaRitual) + 3000, tr("O céu toca o seu mapa", "The sky touches your chart"), l.take(3).joinToString("; ") { (a, t, q) -> tr("${a.nome} em ${t.nome.lowercase()} com ${if (q.first == Astro.LUA || q.first == Astro.VENUS) "sua" else "seu"} ${q.first.nome}", "${a.nome} in ${t.nome.lowercase()} with your ${q.first.nome}") } + ".") }
        if (c.avisaCurso) { var t = ini; while (t < fim) { val (a, b) = Eventos.foraDeCurso(t, c.escola); if (a in ini + 1 until fim && a >= em(360) && a < em(1380)) r += Aviso(a, tr("Lua fora de curso", "Moon void of course"), tr("Até ${Instant.ofEpochMilli(b).atZone(z).let { "${it.dayOfMonth}/${it.monthValue}" }} ${as_(b)}. A tradição evita começar algo novo.", "Until ${Instant.ofEpochMilli(b).atZone(z).let { dm(it.dayOfMonth, it.monthValue) }} ${as_(b)}. Tradition avoids starting something new.")); t = b + 60_000 } }
        return r }
}
