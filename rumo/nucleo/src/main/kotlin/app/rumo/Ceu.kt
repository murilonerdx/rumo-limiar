package app.rumo

import java.time.*
import kotlin.math.*

enum class Planeta(private val nomeT: Nome, private val diaT: Nome) { SATURNO(Nome("Saturno", "Saturn"), Nome("sábado", "Saturday")), JUPITER(Nome("Júpiter", "Jupiter"), Nome("quinta-feira", "Thursday")), MARTE(Nome("Marte", "Mars"), Nome("terça-feira", "Tuesday")), SOL(Nome("Sol", "Sun"), Nome("domingo", "Sunday")), VENUS(Nome("Vênus", "Venus"), Nome("sexta-feira", "Friday")), MERCURIO(Nome("Mercúrio", "Mercury"), Nome("quarta-feira", "Wednesday")), LUA(Nome("Lua", "Moon"), Nome("segunda-feira", "Monday")); val nome get() = nomeT.v; val dia get() = diaT.v;
    companion object { fun doDia(d: DayOfWeek) = when (d) { DayOfWeek.MONDAY -> LUA; DayOfWeek.TUESDAY -> MARTE; DayOfWeek.WEDNESDAY -> MERCURIO; DayOfWeek.THURSDAY -> JUPITER; DayOfWeek.FRIDAY -> VENUS; DayOfWeek.SATURDAY -> SATURNO; else -> SOL } } }
/** As quatro fases principais, pelo ângulo entre a Lua e o Sol. */
enum class Fase(private val nomeT: Nome, val grau: Double) { NOVA(Nome("Lua nova", "New moon"), 0.0), CRESCENTE(Nome("Quarto crescente", "First quarter"), 90.0), CHEIA(Nome("Lua cheia", "Full moon"), 180.0), MINGUANTE(Nome("Quarto minguante", "Last quarter"), 270.0); val nome get() = nomeT.v }
data class HoraPlanetaria(val planeta: Planeta, val ini: Long, val fim: Long, val dia: Boolean)
data class Posicao(val altura: Double, val azimute: Double)

/** Sol e Lua calculados no próprio aparelho, sem internet. Fórmulas reduzidas de Meeus, "Astronomical Algorithms". */
object Ceu {
    val SIGNOS by PorIdioma { listOf(tr("Áries", "Aries"), tr("Touro", "Taurus"), tr("Gêmeos", "Gemini"), tr("Câncer", "Cancer"), tr("Leão", "Leo"), tr("Virgem", "Virgo"), tr("Libra", "Libra"), tr("Escorpião", "Scorpio"), tr("Sagitário", "Sagittarius"), tr("Capricórnio", "Capricorn"), tr("Aquário", "Aquarius"), tr("Peixes", "Pisces")) }
    val ELEMENTOS by PorIdioma { listOf(tr("fogo", "fire"), tr("terra", "earth"), tr("ar", "air"), tr("água", "water")) }
    private const val MIN = 60_000L; private const val DIA = 86_400_000L
    private fun rad(x: Double) = x * PI / 180; private fun gr(x: Double) = x * 180 / PI
    fun volta(x: Double) = ((x % 360) + 360) % 360
    private fun jd(ms: Long) = ms / 86_400_000.0 + 2440587.5
    internal fun seculos(ms: Long) = (jd(ms) + 69.0 / 86400 - 2451545) / 36525
    private fun obliq(t: Double) = 23.43929 - 0.0130042 * t

    fun lonSol(ms: Long): Double { val t = seculos(ms); val m = rad(357.52911 + 35999.05029 * t); val c = (1.914602 - 0.004817 * t) * sin(m) + (0.019993 - 0.000101 * t) * sin(2 * m) + 0.000289 * sin(3 * m)
        return volta(280.46646 + 36000.76983 * t + c - 0.00569 - 0.00478 * sin(rad(125.04 - 1934.136 * t))) }

    // D, M, M', F e coeficiente em milionésimos de grau.
    private val LON = arrayOf(intArrayOf(0,0,1,0,6288774), intArrayOf(2,0,-1,0,1274027), intArrayOf(2,0,0,0,658314), intArrayOf(0,0,2,0,213618), intArrayOf(0,1,0,0,-185116), intArrayOf(0,0,0,2,-114332), intArrayOf(2,0,-2,0,58793), intArrayOf(2,-1,-1,0,57066), intArrayOf(2,0,1,0,53322), intArrayOf(2,-1,0,0,45758), intArrayOf(0,1,-1,0,-40923), intArrayOf(1,0,0,0,-34720), intArrayOf(0,1,1,0,-30383), intArrayOf(2,0,0,-2,15327), intArrayOf(0,0,1,2,-12528), intArrayOf(0,0,1,-2,10980), intArrayOf(4,0,-1,0,10675), intArrayOf(0,0,3,0,10034), intArrayOf(4,0,-2,0,8548), intArrayOf(2,1,-1,0,-7888), intArrayOf(2,1,0,0,-6766), intArrayOf(1,0,-1,0,-5163), intArrayOf(1,1,0,0,4987), intArrayOf(2,-1,1,0,4036), intArrayOf(2,0,2,0,3994), intArrayOf(4,0,0,0,3861), intArrayOf(2,0,-3,0,3665))
    private val LAT = arrayOf(intArrayOf(0,0,0,1,5128122), intArrayOf(0,0,1,1,280602), intArrayOf(0,0,1,-1,277693), intArrayOf(2,0,0,-1,173237), intArrayOf(2,0,-1,1,55413), intArrayOf(2,0,-1,-1,46271), intArrayOf(2,0,0,1,32573), intArrayOf(0,0,2,1,17198), intArrayOf(2,0,1,-1,9266), intArrayOf(0,0,2,-1,8822), intArrayOf(2,-1,0,-1,8216), intArrayOf(2,0,-2,-1,4324), intArrayOf(2,0,1,1,4200))
    /** Longitude e latitude da Lua, em graus. */
    fun lua(ms: Long): Pair<Double, Double> { val t = seculos(ms)
        val l = 218.3164477 + 481267.88123421 * t - 0.0015786 * t * t; val a = doubleArrayOf(297.8501921 + 445267.1114034 * t - 0.0018819 * t * t, 357.5291092 + 35999.0502909 * t, 134.9633964 + 477198.8675055 * t + 0.0087414 * t * t, 93.2720950 + 483202.0175233 * t - 0.0036539 * t * t)
        val e = 1 - 0.002516 * t; fun soma(x: Array<IntArray>) = x.sumOf { k -> k[4] * e.pow(abs(k[1])) * sin(rad(k[0] * a[0] + k[1] * a[1] + k[2] * a[2] + k[3] * a[3])) } / 1e6
        return volta(l + soma(LON) - 0.00478 * sin(rad(125.04 - 1934.136 * t))) to soma(LAT) }

    fun signo(lon: Double) = SIGNOS[(volta(lon) / 30).toInt() % 12]
    fun elemento(lon: Double) = ELEMENTOS[(volta(lon) / 30).toInt() % 4]
    /** 0 = nova, 90 = quarto crescente, 180 = cheia, 270 = quarto minguante. */
    fun angulo(ms: Long) = volta(lua(ms).first - lonSol(ms))
    fun iluminada(ms: Long): Double { val (l, b) = lua(ms); return (1 - cos(rad(b)) * cos(rad(l - lonSol(ms)))) / 2 }
    fun nomeFase(ms: Long): String { val a = angulo(ms); Fase.entries.forEach { if (abs((a - it.grau + 540) % 360 - 180) < 6.1) return it.nome }; return when { a < 90 -> tr("Crescente", "Waxing crescent"); a < 180 -> tr("Crescente gibosa", "Waxing gibbous"); a < 270 -> tr("Minguante gibosa", "Waning gibbous"); else -> tr("Minguante", "Waning crescent") } }
    private fun acha(de: Long, ate: Long, f: (Long) -> Double): Long { var a = de; var b = ate; val s = f(a) > 0; while (b - a > 500) { val m = (a + b) / 2; if (f(m) > 0 == s) a = m else b = m }; return b }
    fun quando(de: Long, alvo: Double, passo: Long, f: (Long) -> Double): Long { fun d(t: Long) = (f(t) - alvo + 540) % 360 - 180
        var t = de; while (true) { val n = t + passo; if (d(t) < 0 && d(n) >= 0 && d(n) - d(t) < 90) return acha(t, n, ::d); t = n } }
    fun proxima(f: Fase, de: Long) = quando(de, f.grau, DIA / 4, ::angulo)
    fun proximas(de: Long) = Fase.entries.map { it to proxima(it, de) }.sortedBy { it.second }
    /** Quando a Lua entra no próximo signo. */
    fun trocaSigno(de: Long) = quando(de, ((lua(de).first / 30).toInt() + 1) % 12 * 30.0, DIA / 12) { lua(it).first }

    private fun sideral(ms: Long) = volta(280.46061837 + 360.98564736629 * (jd(ms) - 2451545))
    internal fun posicao(lo: Double, la: Double, ms: Long, lat: Double, lon: Double): Posicao { val o = rad(obliq(seculos(ms))); val l = rad(lo); val b = rad(la)
        val ar = atan2(sin(l) * cos(o) - tan(b) * sin(o), cos(l)); val dec = asin(sin(b) * cos(o) + cos(b) * sin(o) * sin(l)); val h = rad(sideral(ms) + lon) - ar; val f = rad(lat)
        return Posicao(gr(asin((sin(f) * sin(dec) + cos(f) * cos(dec) * cos(h)).coerceIn(-1.0, 1.0))), volta(gr(atan2(sin(h), cos(h) * sin(f) - tan(dec) * cos(f))) + 180)) }
    fun sol(ms: Long, lat: Double, lon: Double) = posicao(lonSol(ms), 0.0, ms, lat, lon)
    fun posLua(ms: Long, lat: Double, lon: Double) = lua(ms).let { posicao(it.first, it.second, ms, lat, lon) }

    /** Horário em que o astro nasce ou se põe no dia, ou null se isso não acontece. */
    private fun cruza(d: LocalDate, z: ZoneId, sobe: Boolean, limite: Double, p: (Long) -> Posicao): Long? { val a = d.atStartOfDay(z).toInstant().toEpochMilli(); val b = d.plusDays(1).atStartOfDay(z).toInstant().toEpochMilli(); fun f(t: Long) = p(t).altura - limite
        var t = a; while (t < b) { val n = minOf(t + 10 * MIN, b); if ((f(t) < 0) == sobe && (f(n) >= 0) == sobe) return acha(t, n, ::f); t = n }; return null }
    fun nascer(d: LocalDate, z: ZoneId, lat: Double, lon: Double) = cruza(d, z, true, -0.833) { sol(it, lat, lon) }
    fun ocaso(d: LocalDate, z: ZoneId, lat: Double, lon: Double) = cruza(d, z, false, -0.833) { sol(it, lat, lon) }
    fun nascerLua(d: LocalDate, z: ZoneId, lat: Double, lon: Double) = cruza(d, z, true, 0.125) { posLua(it, lat, lon) }
    fun ocasoLua(d: LocalDate, z: ZoneId, lat: Double, lon: Double) = cruza(d, z, false, 0.125) { posLua(it, lat, lon) }

    /** As 24 horas planetárias que começam no nascer do sol de [d]: 12 de dia e 12 de noite, com duração que muda na estação. */
    fun horas(d: LocalDate, z: ZoneId, lat: Double, lon: Double): List<HoraPlanetaria> { val a = nascer(d, z, lat, lon) ?: return emptyList(); val b = ocaso(d, z, lat, lon) ?: return emptyList(); val c = nascer(d.plusDays(1), z, lat, lon) ?: return emptyList(); if (b < a) return emptyList()
        val p0 = Planeta.doDia(d.dayOfWeek).ordinal
        return List(24) { i -> val dia = i < 12; val base = if (dia) a else b; val passo = (if (dia) b - a else c - b) / 12.0; val k = i % 12; HoraPlanetaria(Planeta.entries[(p0 + i) % 7], base + (passo * k).toLong(), base + (passo * (k + 1)).toLong(), dia) } }
    fun horaAgora(ms: Long, z: ZoneId, lat: Double, lon: Double): HoraPlanetaria? { val d = Instant.ofEpochMilli(ms).atZone(z).toLocalDate(); return (horas(d.minusDays(1), z, lat, lon) + horas(d, z, lat, lon)).firstOrNull { ms >= it.ini && ms < it.fim } }

    /** Grau do zodíaco no ponto mais alto do céu. */
    fun meioDoCeu(ms: Long, lon: Double): Double { val r = rad(volta(sideral(ms) + lon)); return volta(gr(atan2(sin(r), cos(r) * cos(rad(obliq(seculos(ms))))))) }
    /** Grau do zodíaco que nasce no horizonte leste. */
    fun ascendente(ms: Long, lat: Double, lon: Double): Double { val r = rad(volta(sideral(ms) + lon)); val o = rad(obliq(seculos(ms))); return volta(gr(atan2(cos(r), -(sin(r) * cos(o) + tan(rad(lat)) * sin(o))))) }
}
