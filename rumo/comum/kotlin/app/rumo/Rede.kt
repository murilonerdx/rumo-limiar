package app.rumo

import android.content.Context
import org.json.JSONObject
import java.io.*
import java.net.*
import java.security.MessageDigest

/** Quadros do mapa e rotas a pé, com cópia no aparelho para funcionar sem internet depois da primeira vez. */
class Rede(private val c: Context) {
    private fun baixa(u: String, limite: Int = 6_000_000): ByteArray { val k = URL(u).openConnection() as HttpURLConnection
        try { k.connectTimeout = 10_000; k.readTimeout = 20_000; k.setRequestProperty("User-Agent", "rumo-app/1.0"); if (k.responseCode != 200) throw IOException("${k.responseCode}")
            val o = ByteArrayOutputStream(); k.inputStream.use { i -> val b = ByteArray(16384); while (true) { val n = i.read(b); if (n < 0) break; o.write(b, 0, n); if (o.size() > limite) throw IOException("grande") } }; return o.toByteArray() } finally { k.disconnect() } }
    private fun guardado(nome: String, dias: Int, busca: () -> ByteArray): ByteArray { val d = File(c.cacheDir, "mapa").apply { mkdirs() }; val f = File(d, MessageDigest.getInstance("SHA-256").digest(nome.toByteArray()).take(12).joinToString("") { "%02x".format(it) })
        if (f.exists() && System.currentTimeMillis() - f.lastModified() < dias * 86_400_000L) return f.readBytes()
        return try { val b = busca(); val t = File(d, f.name + ".tmp" + Thread.currentThread().id); t.writeBytes(b); t.renameTo(f); limpa(d); b } catch (e: IOException) { if (f.exists()) f.readBytes() else throw e } }
    private fun limpa(d: File) { val l = d.listFiles().orEmpty().sortedByDescending { it.lastModified() }; var s = 0L; l.forEach { s += it.length(); if (s > 40_000_000) it.delete() } }
    fun quadro(x: Int, y: Int, ruas: Boolean): Quadro { val b = guardado("q14/$x/$y", 30) { val u = JSONObject(String(guardado("planet", 3) { baixa("https://tiles.openfreemap.org/planet") })).getJSONArray("tiles").getString(0); baixa(u.replace("{z}", "14").replace("{x}", "$x").replace("{y}", "$y")) }; return Lugares.le(b, x, y, ruas) }
    /** Quadros em volta. Erro só se nenhum veio. */
    fun quadros(lat: Double, lon: Double, raio: Double, maximo: Int, ruas: Boolean): List<Quadro> { var erro: IOException? = null; val r = Lugares.quadros(lat, lon, raio).take(maximo).mapNotNull { try { quadro(it.first, it.second, ruas) } catch (e: IOException) { erro = e; null } catch (e: RuntimeException) { null } }; if (r.isEmpty()) throw erro ?: IOException("vazio"); return r }
    /** Caminho a pé pelas ruas: pares latitude, longitude, e a distância em metros. */
    fun rota(a: Double, b: Double, x: Double, y: Double): Pair<DoubleArray, Double> { val j = JSONObject(String(baixa("https://routing.openstreetmap.de/routed-foot/route/v1/foot/$b,$a;$y,$x?overview=full&geometries=geojson"))).getJSONArray("routes").getJSONObject(0); val g = j.getJSONObject("geometry").getJSONArray("coordinates"); return DoubleArray(g.length() * 2) { g.getJSONArray(it / 2).getDouble(1 - it % 2) } to j.getDouble("distance") }
}
