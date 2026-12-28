package app.rumo

import java.text.Normalizer
import kotlin.math.*

enum class Tipo(private val nomeT: Nome, private val umT: Nome, val cor: Int) { METRO(Nome("Metrô e trem", "Subway and train"), Nome("Estação", "Station"), 0xFF7FB2FF.toInt()), ONIBUS(Nome("Ônibus", "Bus"), Nome("Ponto de ônibus", "Bus stop"), 0xFF9FA8DA.toInt()), COMER(Nome("Restaurantes", "Restaurants"), Nome("Restaurante", "Restaurant"), 0xFFFFB36B.toInt()), LANCHE(Nome("Lanches", "Fast food"), Nome("Lanchonete", "Fast food"), 0xFFFF8A65.toInt()), CAFE(Nome("Cafés e padarias", "Cafés and bakeries"), Nome("Café", "Café"), 0xFFD7A77F.toInt()), MERCADO(Nome("Mercados", "Markets"), Nome("Mercado", "Market"), 0xFF9CCC65.toInt()), FARMACIA(Nome("Farmácias", "Pharmacies"), Nome("Farmácia", "Pharmacy"), 0xFFF48FB1.toInt()), BANCO(Nome("Bancos", "Banks"), Nome("Banco", "Bank"), 0xFF80CBC4.toInt()), PARQUE(Nome("Parques", "Parks"), Nome("Parque", "Park"), 0xFF66BB6A.toInt()); val nome get() = nomeT.v; val um get() = umT.v;
    companion object { fun de(c: String?, s: String?): Tipo? = when { c == "railway" && s in setOf("subway", "station", "halt", "tram_stop") -> METRO; c == "bus" -> ONIBUS; s == "restaurant" -> COMER; s == "fast_food" -> LANCHE; s == "cafe" || s == "bakery" -> CAFE; s == "supermarket" || s == "convenience" -> MERCADO; s == "pharmacy" -> FARMACIA; s == "bank" -> BANCO; s == "park" -> PARQUE; else -> null } } }
data class Lugar(val nome: String, val tipo: Tipo, val lat: Double, val lon: Double)
/** Rua em pares latitude, longitude. [nivel]: 0 caminho, 1 rua, 2 avenida, 3 via expressa, 4 trilho. */
class Rua(val nivel: Int, val p: DoubleArray)
class Quadro(val lugares: List<Lugar>, val ruas: List<Rua>)

object Geo {
    fun metros(a: Double, b: Double, c: Double, d: Double): Double { val x = Math.toRadians(d - b) * cos(Math.toRadians((a + c) / 2)); val y = Math.toRadians(c - a); return hypot(x, y) * 6371000 }
    fun rumo(a: Double, b: Double, c: Double, d: Double): Double { val p = Math.toRadians(a); val q = Math.toRadians(c); val l = Math.toRadians(d - b); return Ceu.volta(Math.toDegrees(atan2(sin(l) * cos(q), cos(p) * sin(q) - sin(p) * cos(q) * cos(l)))) }
    fun distancia(m: Double) = if (m < 995) "${(m / 10).roundToInt() * 10} m" else "%.1f km".format(Idioma.local, m / 1000)
    /** Caminhada a 4,8 km/h, com 30% a mais, porque a rua não é reta. */
    fun aPe(m: Double) = maxOf(1, (m * 1.3 / 80).roundToInt())
    fun ponto(g: Double) = listOf(tr("norte", "north"), tr("nordeste", "northeast"), tr("leste", "east"), tr("sudeste", "southeast"), tr("sul", "south"), tr("sudoeste", "southwest"), tr("oeste", "west"), tr("noroeste", "northwest"))[((Ceu.volta(g) + 22.5) / 45).toInt() % 8]
}

/** Lê os quadros do mapa (formato Mapbox Vector Tile, esquema OpenMapTiles) e tira deles lugares e ruas. */
object Lugares {
    const val Z = 14
    fun quadro(lat: Double, lon: Double): Pair<Int, Int> { val n = 1 shl Z; return ((lon + 180) / 360 * n).toInt() to ((1 - asinh(tan(Math.toRadians(lat))) / PI) / 2 * n).toInt() }
    /** Quadros que tocam o círculo, do mais perto ao mais longe. */
    fun quadros(lat: Double, lon: Double, raio: Double): List<Pair<Int, Int>> { val dy = raio / 111195; val dx = dy / cos(Math.toRadians(lat)); val (x0, y0) = quadro(lat + dy, lon - dx); val (x1, y1) = quadro(lat - dy, lon + dx); val (x, y) = quadro(lat, lon)
        return (x0..x1).flatMap { a -> (y0..y1).map { a to it } }.sortedBy { (a, b) -> (a - x) * (a - x) + (b - y) * (b - y) } }
    /** Só os tipos pedidos, dentro do raio, sem repetir nome vizinho. */
    fun perto(q: List<Quadro>, lat: Double, lon: Double, raio: Double, tipos: Set<Tipo>): List<Pair<Lugar, Double>> { val r = ArrayList<Pair<Lugar, Double>>(); val vistos = HashMap<String, MutableList<Lugar>>()
        q.flatMap { it.lugares }.filter { it.tipo in tipos }.map { it to Geo.metros(lat, lon, it.lat, it.lon) }.filter { it.second <= raio }.sortedBy { it.second }.forEach { (l, m) -> val k = l.tipo.name + chave(l.nome); val v = vistos.getOrPut(k) { ArrayList() }
            if (v.none { Geo.metros(it.lat, it.lon, l.lat, l.lon) < 400 }) { v += l; r += l to m } }
        return r }
    private fun chave(n: String) = Normalizer.normalize(n.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}|estacao |^metro "), "").replace(Regex("[^a-z0-9]"), "").removePrefix("estacao")

    fun le(b: ByteArray, x: Int, y: Int, ruas: Boolean = true): Quadro { val lug = ArrayList<Lugar>(); val rs = ArrayList<Rua>(); val n = (1 shl Z).toDouble()
        Pb(b).campos { c, p -> if (c == 3) { val cam = p.bytes(); var nome = ""; Pb(cam).campos { k, q -> if (k == 1) nome = q.texto() else q.pula() }
            if (nome == "poi" || (ruas && nome == "transportation")) { val ch = ArrayList<String>(); val va = ArrayList<String?>(); val fe = ArrayList<ByteArray>(); var ext = 4096.0
                Pb(cam).campos { k, q -> when (k) { 2 -> fe += q.bytes(); 3 -> ch += q.texto(); 4 -> { var s: String? = null; Pb(q.bytes()).campos { t, w -> if (t == 1) s = w.texto() else w.pula() }; va += s }; 5 -> ext = q.varint().toDouble(); else -> q.pula() } }
                fun lon(v: Int) = (x + v / ext) / n * 360 - 180
        fun lat(v: Int) = Math.toDegrees(atan(sinh(PI * (1 - 2 * (y + v / ext) / n))))
                for (f in fe) { val at = HashMap<String, String?>(); var geo = IntArray(0); Pb(f).campos { k, q -> when (k) { 2 -> { val t = q.lista(); for (i in 0 until t.size - 1 step 2) at[ch[t[i]]] = va[t[i + 1]] }; 4 -> geo = q.lista(); else -> q.pula() } }
                    val li = linhas(geo); if (nome == "poi") { val t = Tipo.de(at["class"], at["subclass"]) ?: continue; val g = li.firstOrNull() ?: continue; val dentro = g[0] >= 0 && g[1] >= 0 && g[0] < ext && g[1] < ext; if (!dentro) continue; val no = at["name"] ?: if (t == Tipo.ONIBUS) tr("Ponto de ônibus", "Bus stop") else continue; lug += Lugar(no, t, lat(g[1]), lon(g[0])) }
                    else { val nv = when (at["class"]) { "motorway", "trunk" -> 3; "primary", "secondary" -> 2; "tertiary", "minor", "service" -> 1; "rail", "transit" -> 4; "path" -> 0; else -> continue }; li.filter { it.size >= 4 }.forEach { g -> rs += Rua(nv, DoubleArray(g.size) { i -> if (i % 2 == 0) lat(g[i + 1]) else lon(g[i - 1]) }) } } } } } else p.pula() }
        return Quadro(lug, rs) }
    /** Desfaz os comandos de desenho: 1 move, 2 traça, 7 fecha. */
    private fun linhas(g: IntArray): List<IntArray> { val r = ArrayList<IntArray>(); var at = ArrayList<Int>(); var i = 0; var x = 0; var y = 0; fun z(v: Int) = (v ushr 1) xor -(v and 1)
        while (i < g.size) { val c = g[i] and 7; val n = g[i] ushr 3; i++; if (c == 7) continue; repeat(n) { if (i + 1 >= g.size) return r; x += z(g[i]); y += z(g[i + 1]); i += 2; if (c == 1) { if (at.isNotEmpty()) r += at.toIntArray(); at = ArrayList() }; at.add(x); at.add(y) } }
        if (at.isNotEmpty()) r += at.toIntArray(); return r }
    private class Pb(val b: ByteArray) { var i = 0; var tipo = 0
        fun varint(): Long { var r = 0L; var s = 0; while (true) { val c = b[i++].toInt(); r = r or ((c and 127).toLong() shl s); if (c >= 0) return r; s += 7 } }
        fun bytes(): ByteArray { val n = varint().toInt(); i += n; return b.copyOfRange(i - n, i) }
        fun texto() = String(bytes()); fun pula() { when (tipo) { 0 -> varint(); 1 -> i += 8; 2 -> { val n = varint().toInt(); i += n }; 5 -> i += 4; else -> throw IllegalArgumentException("mapa") } }
        fun lista(): IntArray { val p = Pb(bytes()); var r = IntArray(p.b.size); var k = 0; while (p.i < p.b.size) r[k++] = p.varint().toInt(); return r.copyOf(k) }
        fun campos(f: (Int, Pb) -> Unit) { while (i < b.size) { val k = varint().toInt(); tipo = k and 7; f(k ushr 3, this) } } }
}
