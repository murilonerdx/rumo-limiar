package app.rumo

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.*
import android.location.*
import android.os.*
import android.view.*
import kotlin.math.abs

/** Bússola com norte verdadeiro: soma a declinação magnética do lugar, que no Brasil passa de 20 graus. */
class Bussola(private val c: Context, private val mudou: () -> Unit) : SensorEventListener {
    private val m = c.getSystemService(SensorManager::class.java); private val s = m.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR); val existe = s != null
    var rumo: Double? = null; private set; var fraca = false; private set; private var decl = 0.0; private val r = FloatArray(9); private val q = FloatArray(9); private val o = FloatArray(3)
    fun liga(lat: Double, lon: Double) { decl = GeomagneticField(lat.toFloat(), lon.toFloat(), 0f, System.currentTimeMillis()).declination.toDouble(); s?.let { m.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) } }
    fun desliga() { m.unregisterListener(this); rumo = null }
    override fun onSensorChanged(e: SensorEvent) { SensorManager.getRotationMatrixFromVector(r, e.values); @Suppress("DEPRECATION") val giro = c.getSystemService(WindowManager::class.java).defaultDisplay.rotation
        val (x, y) = when (giro) { Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X; Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y; Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X; else -> SensorManager.AXIS_X to SensorManager.AXIS_Y }
        SensorManager.remapCoordinateSystem(r, x, y, q); SensorManager.getOrientation(q, o); val n = Ceu.volta(Math.toDegrees(o[0].toDouble()) + decl); val a = rumo; rumo = if (a == null) n else Ceu.volta(a + ((n - a + 540) % 360 - 180) * .25); mudou() }
    override fun onAccuracyChanged(x: Sensor, a: Int) { fraca = a <= SensorManager.SENSOR_STATUS_ACCURACY_LOW }
}
/** Vibra uma vez ao entrar na direção certa e só arma de novo depois de sair. */
class Acerto(private val c: Context) { private var dentro = false
    fun olha(rumo: Double, alvo: Double, vibra: Boolean): Boolean { val d = abs((rumo - alvo + 540) % 360 - 180); if (d < 4 && !dentro) { dentro = true; if (vibra) c.getSystemService(Vibrator::class.java).vibrate(VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE)) } else if (d > 9) dentro = false; return dentro } }

class Onde(private val c: Context) {
    private val g = c.getSystemService(LocationManager::class.java); private var ouve: LocationListener? = null
    /** O que pedir: a edição astral só precisa saber mais ou menos onde a pessoa está. */
    val pedido = if (Edicao.ASTRAL) arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION) else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    fun falta() = if (Edicao.ASTRAL) !pode() else !preciso()
    fun pode() = listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION).any { c.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
    fun preciso() = c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    /** Lugares novos enquanto ligado, sem trocar um ponto bom e recente por um ruim. */
    @SuppressLint("MissingPermission") fun liga(intervalo: Long, metros: Float, f: (Location) -> Unit) { desliga(); if (!pode()) return; var bom: Location? = null
        fun olha(l: Location) { val b = bom; if (b == null || l.accuracy <= b.accuracy * 1.5f || l.elapsedRealtimeNanos - b.elapsedRealtimeNanos > 30_000_000_000L) { bom = l; f(l) } }
        val o = object : LocationListener { override fun onLocationChanged(l: Location) = olha(l); override fun onProviderEnabled(p: String) {}; override fun onProviderDisabled(p: String) {}; @Deprecated("") override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {} }; ouve = o
        val l = fontes(); l.mapNotNull { g.getLastKnownLocation(it) }.maxByOrNull { it.elapsedRealtimeNanos }?.takeIf { SystemClock.elapsedRealtimeNanos() - it.elapsedRealtimeNanos < 600_000_000_000L }?.let(::olha)
        l.forEach { try { g.requestLocationUpdates(it, intervalo, metros, o, Looper.getMainLooper()) } catch (e: Exception) { } } }
    /** A última posição que o aparelho conhece, sem ligar o GPS. */
    @SuppressLint("MissingPermission") fun ultima(): Location? = if (!pode()) null else fontes().mapNotNull { g.getLastKnownLocation(it) }.maxByOrNull { it.time }
    private fun fontes() = g.allProviders.filter { it in listOf("fused", "network") || (it == "gps" && preciso()) }
    fun desliga() { ouve?.let(g::removeUpdates); ouve = null }
}
