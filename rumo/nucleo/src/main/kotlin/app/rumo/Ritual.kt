package app.rumo

import java.time.*
import kotlin.math.abs

/**
 * O que cada planeta favorece, segundo "A Chave de Salomão" (ed. Mathers, livro I, cap. 2): cada operação no dia e na hora do planeta,
 * da lua nova até a cheia, sem começar nada na própria lua nova. É tradição, não previsão.
 */
enum class Intencao(private val nomeT: Nome, val planetas: List<Planeta>, private val fonteT: Nome) {
    AMOR(Nome("Amor e carinho", "Love and affection"), listOf(Planeta.VENUS), Nome("Vênus: amizade, bondade e amor.", "Venus: friendship, kindness and love.")),
    PROSPERIDADE(Nome("Prosperidade", "Prosperity"), listOf(Planeta.JUPITER, Planeta.SOL), Nome("Júpiter: honras e riquezas. Sol: ganho e fortuna.", "Jupiter: honors and riches. Sun: gain and fortune.")),
    SAUDE(Nome("Saúde", "Health"), listOf(Planeta.JUPITER), Nome("Júpiter: preservar a saúde.", "Jupiter: preserving health.")),
    AMIZADE(Nome("Amizade", "Friendship"), listOf(Planeta.JUPITER, Planeta.SOL, Planeta.VENUS), Nome("Júpiter, Sol e Vênus: fazer amigos.", "Jupiter, Sun and Venus: making friends.")),
    ESTUDO(Nome("Estudo e negócios", "Study and business"), listOf(Planeta.MERCURIO), Nome("Mercúrio: eloquência, inteligência e negócios.", "Mercury: eloquence, intelligence and business.")),
    VIAGEM(Nome("Viagens", "Travel"), listOf(Planeta.LUA, Planeta.VENUS), Nome("Lua: viagens. Vênus: viajar.", "Moon: journeys. Venus: traveling.")),
    PAZ(Nome("Reconciliação", "Reconciliation"), listOf(Planeta.LUA, Planeta.SOL), Nome("Lua: reconciliação. Sol: desfazer hostilidade.", "Moon: reconciliation. Sun: undoing hostility.")),
    CORAGEM(Nome("Coragem", "Courage"), listOf(Planeta.MARTE), Nome("Marte: adquirir coragem.", "Mars: gaining courage.")),
    SONHOS(Nome("Sonhos", "Dreams"), listOf(Planeta.LUA), Nome("Horas da Lua: visões noturnas.", "Hours of the Moon: night visions.")); val nome get() = nomeT.v; val fonte get() = fonteT.v }
data class DiaBom(val dia: LocalDate, val planeta: Planeta, val horas: List<HoraPlanetaria>)
/** Ritual criado pela pessoa. [fase]: -1 qualquer, 0 crescendo, 1 minguando, 2 dia de lua nova, 3 dia de lua cheia. [semana]: 0 qualquer, 1 segunda a 7 domingo. */
data class Ritual(val nome: String, val fase: Int, val semana: Int)

object Rituais {
    val FONTE get() = tr("Fonte: A Chave de Salomão, ed. Mathers, livro I, cap. 2. É tradição, sem promessa de resultado.", "Source: The Key of Solomon, ed. Mathers, book I, ch. 2. It is tradition, with no promised result.")
    val FASES by PorIdioma { listOf(tr("Qualquer lua", "Any moon"), tr("Lua crescendo", "Waxing moon"), tr("Lua minguando", "Waning moon"), tr("Dia de lua nova", "New moon day"), tr("Dia de lua cheia", "Full moon day")) }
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
