package app.rumo

import java.time.*
import kotlin.math.abs

/**
 * O que cada planeta favorece, segundo "A Chave de Salomão" (ed. Mathers, livro I, cap. 2): cada operação no dia e na hora do planeta,
 * da lua nova até a cheia, sem começar nada na própria lua nova. É tradição, não previsão.
 */
enum class Intencao(val nome: String, val planetas: List<Planeta>, val fonte: String) {
    AMOR("Amor e carinho", listOf(Planeta.VENUS), "Vênus: amizade, bondade e amor."),
    PROSPERIDADE("Prosperidade", listOf(Planeta.JUPITER, Planeta.SOL), "Júpiter: honras e riquezas. Sol: ganho e fortuna."),
    SAUDE("Saúde", listOf(Planeta.JUPITER), "Júpiter: preservar a saúde."),
    AMIZADE("Amizade", listOf(Planeta.JUPITER, Planeta.SOL, Planeta.VENUS), "Júpiter, Sol e Vênus: fazer amigos."),
    ESTUDO("Estudo e negócios", listOf(Planeta.MERCURIO), "Mercúrio: eloquência, inteligência e negócios."),
    VIAGEM("Viagens", listOf(Planeta.LUA, Planeta.VENUS), "Lua: viagens. Vênus: viajar."),
    PAZ("Reconciliação", listOf(Planeta.LUA, Planeta.SOL), "Lua: reconciliação. Sol: desfazer hostilidade."),
    CORAGEM("Coragem", listOf(Planeta.MARTE), "Marte: adquirir coragem."),
    SONHOS("Sonhos", listOf(Planeta.LUA), "Horas da Lua: visões noturnas.")
}
data class DiaBom(val dia: LocalDate, val planeta: Planeta, val horas: List<HoraPlanetaria>)
/** Ritual criado pela pessoa. [fase]: -1 qualquer, 0 crescendo, 1 minguando, 2 dia de lua nova, 3 dia de lua cheia. [semana]: 0 qualquer, 1 segunda a 7 domingo. */
data class Ritual(val nome: String, val fase: Int, val semana: Int)

object Rituais {
    const val FONTE = "Fonte: A Chave de Salomão, ed. Mathers, livro I, cap. 2. É tradição, sem promessa de resultado."
    val FASES = listOf("Qualquer lua", "Lua crescendo", "Lua minguando", "Dia de lua nova", "Dia de lua cheia")
    private fun meioDia(d: LocalDate, z: ZoneId) = d.atTime(12, 0).atZone(z).toInstant().toEpochMilli()
    /** Dias do planeta com a lua entre um dia depois da nova e a cheia. */
    fun dias(i: Intencao, de: LocalDate, z: ZoneId, lat: Double, lon: Double, quantos: Int = 3, limite: Int = 60): List<DiaBom> { val r = ArrayList<DiaBom>(); var d = de
        while (r.size < quantos && d < de.plusDays(limite.toLong())) { val p = Planeta.doDia(d.dayOfWeek); if (p in i.planetas && Ceu.angulo(meioDia(d, z)) in 12.2..180.0) r += DiaBom(d, p, Ceu.horas(d, z, lat, lon).filter { it.planeta == p }); d = d.plusDays(1) }
        return r }
    fun faseNoDia(f: Fase, d: LocalDate, z: ZoneId): Boolean { val a = d.atStartOfDay(z).toInstant().toEpochMilli(); val b = d.plusDays(1).atStartOfDay(z).toInstant().toEpochMilli(); if (abs((Ceu.angulo(a) - f.grau + 540) % 360 - 180) > 16) return false; return Ceu.proxima(f, a) < b }
    fun serve(r: Ritual, d: LocalDate, z: ZoneId): Boolean { if (r.semana != 0 && d.dayOfWeek.value != r.semana) return false
        return when (r.fase) { 0 -> Ceu.angulo(meioDia(d, z)) < 180; 1 -> Ceu.angulo(meioDia(d, z)) >= 180; 2 -> faseNoDia(Fase.NOVA, d, z); 3 -> faseNoDia(Fase.CHEIA, d, z); else -> true } }
    fun proximo(r: Ritual, de: LocalDate, z: ZoneId) = (0L..400L).map(de::plusDays).firstOrNull { serve(r, it, z) }
}
