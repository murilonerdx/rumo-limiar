package app.rumo

import org.json.*
import java.time.*
import kotlin.math.*

/** Uma hora boa para uma intenção. [forca] 2: dia e hora do planeta, com a Lua crescendo, como nos livros. 1: só a hora do planeta. */
data class Momento(val hora: HoraPlanetaria, val forca: Int)
object Momentos {
    /** A próxima hora do planeta e as próximas do dia completo, sempre entre 6h e 23h. */
    fun proximos(i: Intencao, agora: Long, z: ZoneId, lat: Double, lon: Double, quantos: Int = 4): List<Momento> { val hoje = Instant.ofEpochMilli(agora).atZone(z).toLocalDate(); fun cabe(h: HoraPlanetaria) = h.fim - agora > 600_000 && Instant.ofEpochMilli(maxOf(h.ini, agora)).atZone(z).hour in 6..22
        val forte = Rituais.dias(i, hoje, z, lat, lon, quantos + 1).flatMap { it.horas }.filter(::cabe).take(quantos).map { Momento(it, 2) }
        val logo = (-1L..2L).asSequence().flatMap { Ceu.horas(hoje.plusDays(it), z, lat, lon).asSequence() }.firstOrNull { it.planeta in i.planetas && cabe(it) }?.takeIf { h -> forte.none { it.hora.ini == h.ini } }?.let { Momento(it, 1) }
        return (listOfNotNull(logo) + forte).sortedBy { it.hora.ini } }
}
/** Lembrete único, marcado pela pessoa. */
data class Lembrete(val quando: Long, val titulo: String)
/** Página do diário, com o céu daquele minuto. */
data class Pagina24(val quando: Long, val texto: String, val ceu: String)
class Diario(texto: String = "[]") { private val j = JSONArray(texto); fun texto() = j.toString()
    val paginas get() = List(j.length()) { j.getJSONObject(it).let { o -> Pagina24(o.getLong("t"), o.getString("x"), o.getString("c")) } }.sortedByDescending { it.quando }
    fun poe(p: Pagina24) { j.put(JSONObject().put("t", p.quando).put("x", p.texto).put("c", p.ceu)) }
    fun apaga(quando: Long) { for (i in j.length() - 1 downTo 0) if (j.getJSONObject(i).getLong("t") == quando) j.remove(i) }
    companion object { fun carimbo(ms: Long, z: ZoneId, lat: Double, lon: Double, e: Escola): String { val h = Ceu.horaAgora(ms, z, lat, lon); val m = Magia.mansao(ms, e); return tr("${Ceu.nomeFase(ms)} em ${Ceu.signo(Astros.lon(Astro.LUA, ms, e))}", "${Ceu.nomeFase(ms)} in ${Ceu.signo(Astros.lon(Astro.LUA, ms, e))}") + (if (h != null) tr(", hora ${Magia.doPlaneta(h.planeta)}", ", hour ${Magia.doPlaneta(h.planeta)}") else "") + tr(", mansão ${m.numero}", ", mansion ${m.numero}") } }
}
/** Eventos do céu que valem um aviso, com a hora exata. */
object Eventos {
    private fun dif(a: Double, b: Double) = (a - b + 540) % 360 - 180
    private fun zero(a: Long, b: Long, f: (Long) -> Double): Long { var x = a; var y = b; val s = f(x) > 0; while (y - x > 30_000) { val m = (x + y) / 2; if (f(m) > 0 == s) x = m else y = m }; return y }
    /** Planetas que param e mudam de sentido entre [a] e [b]: verdadeiro quando fica retrógrado. */
    fun estacoes(a: Long, b: Long) = listOf(Astro.MERCURIO, Astro.VENUS, Astro.MARTE, Astro.JUPITER, Astro.SATURNO).mapNotNull { q -> val x = Astros.passo(q, a); val y = Astros.passo(q, b); if (x < 0 == y < 0) null else Triple(q, zero(a, b) { Astros.passo(q, it) }, y < 0) }
    /** Planetas de hoje em aspecto exato com o mapa de nascimento. A Lua fica de fora: passa por tudo todo mês. */
    fun transitos(a: Long, b: Long, nasceu: Long): List<Triple<Astro, Aspecto, Pair<Astro, Long>>> { val r = ArrayList<Triple<Astro, Aspecto, Pair<Astro, Long>>>(); val natal = Astro.CLASSICOS.map { it to Astros.lon(it, nasceu) }
        for (q in Astro.CLASSICOS) { if (q == Astro.LUA) continue; val x = Astros.lon(q, a); val y = Astros.lon(q, b); for ((n, l) in natal) for (g in listOf(0.0, 90.0, 120.0, 180.0, 240.0, 270.0)) { val u = dif(x, l + g); val v = dif(y, l + g); if ((u < 0) != (v < 0) && abs(u - v) < 90) r += Triple(q, Aspecto.entries.first { it.grau == minOf(g, 360 - g) }, n to zero(a, b) { dif(Astros.lon(q, it), l + g) }) } }
        return r.sortedBy { it.third.second } }
    /** Começo e fim da próxima Lua fora de curso, ou da que já está valendo. */
    fun foraDeCurso(ms: Long, e: Escola): Pair<Long, Long> { val fim = Astros.trocaSigno(ms, e); val l = Astros.encontros(ms, e); return (l.lastOrNull()?.quando ?: ms) to fim }
}
/** Um caminho a pé: pares latitude, longitude. Diz quanto falta e a próxima virada. */
class Caminho(private val p: DoubleArray) { private val n = p.size / 2; private val soma = DoubleArray(n)
    init { for (i in 1 until n) soma[i] = soma[i - 1] + Geo.metros(p[2 * i - 2], p[2 * i - 1], p[2 * i], p[2 * i + 1]) }
    val total get() = if (n == 0) 0.0 else soma[n - 1]; val pontos get() = p
    data class Passo(val falta: Double, val fora: Double, val virada: String, val ate: Double, val chegou: Boolean)
    /** Onde a pessoa está no caminho. [fora] é a distância até a linha. */
    fun olha(lat: Double, lon: Double): Passo { if (n < 2) return Passo(0.0, 0.0, "", 0.0, true); val kx = 111195 * cos(Math.toRadians(lat)); var melhor = Double.MAX_VALUE; var feito = 0.0; var seg = 0
        for (i in 0 until n - 1) { val ax = (p[2 * i + 1] - lon) * kx; val ay = (p[2 * i] - lat) * 111195; val bx = (p[2 * i + 3] - lon) * kx; val by = (p[2 * i + 2] - lat) * 111195; val dx = bx - ax; val dy = by - ay; val c = dx * dx + dy * dy; val t = if (c == 0.0) 0.0 else (-(ax * dx + ay * dy) / c).coerceIn(0.0, 1.0); val d = hypot(ax + t * dx, ay + t * dy); if (d < melhor - .5) { melhor = d; seg = i; feito = soma[i] + t * (soma[i + 1] - soma[i]) } }
        val falta = total - feito; var vira = ""; var ate = falta
        // Compara o rumo 15 m antes e 15 m depois de cada quina, para curvas em muitos pedacinhos contarem uma vez.
        for (i in seg + 1 until n - 1) { val g = (Geo.rumo(em(soma[i] - 15).first, em(soma[i] - 15).second, p[2 * i], p[2 * i + 1]) - Geo.rumo(p[2 * i], p[2 * i + 1], em(soma[i] + 15).first, em(soma[i] + 15).second) + 540) % 360 - 180; if (abs(g) > 40) { vira = if (g < 0) tr("direita", "right") else tr("esquerda", "left"); ate = soma[i] - feito; break } }
        return Passo(falta, melhor, vira, ate, falta < 25 && melhor < 40) }
    private fun em(d: Double): Pair<Double, Double> { val x = d.coerceIn(0.0, total); var i = 1; while (i < n - 1 && soma[i] < x) i++; val s = soma[i] - soma[i - 1]; val t = if (s == 0.0) 0.0 else (x - soma[i - 1]) / s; return p[2 * i - 2] + t * (p[2 * i] - p[2 * i - 2]) to p[2 * i - 1] + t * (p[2 * i + 1] - p[2 * i - 1]) }
}
