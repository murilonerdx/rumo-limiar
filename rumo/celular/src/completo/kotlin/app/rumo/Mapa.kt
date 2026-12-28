package app.rumo

import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.TextView
import org.json.*
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.*
import org.maplibre.android.geometry.*
import org.maplibre.android.maps.*
import org.maplibre.android.style.sources.GeoJsonSource

/** Mapa 3D. Nos testes de tela, sem a biblioteca gráfica, vira um aviso. */
class Mapa(private val c: Context, private val tocou: (Double, Double) -> Unit, private val segurou: (Double, Double) -> Unit) {
    val vista: View; private var m: MapLibreMap? = null; private val dados = HashMap<String, String>(); private var estilo: Style? = null; private var momento = -1; private var predios = true
    init { vista = if (falso) TextView(c).apply { text = tr("Mapa", "Map") } else { MapLibre.getInstance(c); MapView(c, MapLibreMapOptions.createFromAttributes(c).textureMode(true)).apply { onCreate(null as Bundle?); onStart(); onResume(); getMapAsync { a -> m = a; a.uiSettings.isCompassEnabled = false; a.uiSettings.isLogoEnabled = false; a.addOnMapClickListener { tocou(it.latitude, it.longitude); true }; a.addOnMapLongClickListener { segurou(it.latitude, it.longitude); true }; espera?.invoke(); espera = null } } } }
    private var espera: (() -> Unit)? = null
    private fun pronto(f: () -> Unit) { if (m != null) f() else { val a = espera; espera = { a?.invoke(); f() } } }
    fun veste(lat: Double, lon: Double, agora: Long, seguirSol: Boolean, p: Boolean) = pronto { val s = Ceu.sol(agora, lat, lon); val n = if (seguirSol) Estilo.momento(s.altura) else 2; if (n != momento || p != predios) { momento = n; predios = p; estilo = null; m?.setStyle(Style.Builder().fromJson(Estilo.json(n, p, s.azimute, s.altura))) { e -> estilo = e; dados.forEach(::poe) } } }
    fun vai(lat: Double, lon: Double, zoom: Double, anima: Boolean = true) = pronto { val u = CameraUpdateFactory.newCameraPosition(CameraPosition.Builder().target(LatLng(lat, lon)).zoom(zoom).tilt(45.0).build()); if (anima) m?.animateCamera(u, 900) else m?.moveCamera(u) }
    fun mostraTudo(p: DoubleArray, folga: Int) = pronto { if (p.size >= 4) { val b = LatLngBounds.Builder(); for (i in p.indices step 2) b.include(LatLng(p[i], p[i + 1])); try { m?.animateCamera(CameraUpdateFactory.newLatLngBounds(b.build(), folga), 900) } catch (e: RuntimeException) { } } }
    private fun poe(n: String, j: String) { dados[n] = j; (estilo?.getSource(n) as? GeoJsonSource)?.setGeoJson(j) }
    private fun hex(c: Int) = "#%06x".format(c and 0xFFFFFF)
    private fun conjunto(l: List<JSONObject>) = JSONObject().put("type", "FeatureCollection").put("features", JSONArray(l)).toString()
    private fun item(tipo: String, g: JSONArray, cor: Int, nome: String = "") = JSONObject().put("type", "Feature").put("geometry", JSONObject().put("type", tipo).put("coordinates", g)).put("properties", JSONObject().put("cor", hex(cor)).put("nome", nome))
    private fun par(a: Double, b: Double) = JSONArray().put(b).put(a)
    private fun traco(p: DoubleArray) = JSONArray().also { for (i in p.indices step 2) it.put(par(p[i], p[i + 1])) }
    fun eu(a: Double, b: Double, cor: Int) = poe("eu", conjunto(listOf(item("Point", par(a, b), cor)))); fun lugares(l: List<Lugar>) = poe("lugares", conjunto(l.map { item("Point", par(it.lat, it.lon), it.tipo.cor, it.nome) }))
    fun linha(fonte: String, p: DoubleArray?) = poe(fonte, conjunto(if (p == null || p.size < 4) emptyList() else listOf(item("LineString", traco(p), 0))))
    /** Raios do ponto da pessoa até onde o Sol nasce e se põe hoje. */
    fun raios(a: Double, b: Double, l: List<Pair<Double, Int>>) = poe("raios", conjunto(l.map { (g, cor) -> val d = 2500 / 111195.0; val x = Math.toRadians(g); item("LineString", traco(doubleArrayOf(a, b, a + d * Math.cos(x), b + d * Math.sin(x) / Math.cos(Math.toRadians(a)))), cor) }))
    private var ligado = true
    fun liga() { if (!ligado) (vista as? MapView)?.run { ligado = true; onStart(); onResume() } }
    fun pausa() { if (ligado) (vista as? MapView)?.run { ligado = false; onPause(); onStop() } }; fun fim() { (vista as? MapView)?.onDestroy() }
    companion object { var falso = false }
}
