package app.rumo

import android.graphics.*
import android.view.View
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.*
import kotlin.test.*

@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @org.robolectric.annotation.Config(sdk = [33], qualifiers = "w225dp-h225dp-round-watch-xhdpi")
class RelogioTest {
    private fun painel(f: Config.() -> Unit = {}): Painel { val c = Config().apply { lat = -23.5613; lon = -46.6560; f() }; val p = Painel(RuntimeEnvironment.getApplication(), c, Ponto()); p.measure(View.MeasureSpec.makeMeasureSpec(450, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(450, View.MeasureSpec.EXACTLY)); p.layout(0, 0, 450, 450); return p }
    private fun foto(p: Painel, n: String): Bitmap { val b = Bitmap.createBitmap(450, 450, Bitmap.Config.ARGB_8888); val k = Canvas(b); k.clipPath(Path().apply { addCircle(225f, 225f, 225f, Path.Direction.CW) }); p.draw(k); File("build/fotos").mkdirs(); File("build/fotos/$n.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 90, it) }; return b }
    @Test fun `todas as paginas`() { val p = painel { rituais = listOf(Ritual("Banho de ervas", 1, 5)) }; p.rumoTeste = 40.0; val (x, y) = Lugares.quadro(p.lat, p.lon); val q = Lugares.le(File("../nucleo/src/test/resources/paulista.pbf").readBytes(), x, y); p.lugares = Lugares.perto(listOf(q), p.lat, p.lon, 700.0, setOf(Tipo.METRO, Tipo.COMER, Tipo.CAFE)).map { it.first }.sortedBy { it.tipo.ordinal }.take(25); p.ruas = q.ruas
        p.ponto.poe(LocalDate.now(), listOf(0), 1); for (n in 0..7) { p.i = n; foto(p, "$n") }; for (e in Escola.entries) { p.cfg.escola = e; p.i = 3; p.astro = Astro.VENUS; foto(p, "astros-$e"); p.i = 2; p.folha = 1 + e.ordinal; foto(p, "magia-${p.folha}") }; p.i = 0; p.rumoTeste = 90.0; foto(p, "0-certo"); p.avisa("Ligue a proteção no celular"); foto(p, "recado") }
    @Test fun `toques e ordem`() { val p = painel { ferramentas = listOf(Ferramenta.PERTO, Ferramenta.TRABALHO) }; var b = 0; var m = ""; var r: Lugar? = null; p.bate = { b++ }; p.manda = { m = it }; p.rota = { r = it }; p.lugares = listOf(Lugar("A", Tipo.CAFE, -23.56, -46.65), Lugar("B", Tipo.CAFE, -23.56, -46.65)); p.passa(-1); assertEquals(Ferramenta.PERTO, p.pagina()); p.toca(.5f, .3f); assertEquals(1, p.escolha); p.toca(.5f, .9f); assertEquals("B", r?.nome); p.passa(1); p.toca(.5f, .3f); assertEquals(0, b); p.toca(.5f, .75f); assertEquals(1, b); p.passa(1); assertNull(p.pagina()); p.toca(.5f, .4f); assertEquals("", m); p.toca(.5f, .8f); assertEquals("/rumo/toca", m); p.passa(1); assertNull(p.pagina())
        val c = Config(p.cfg.texto()).apply { ferramentas = emptyList() }; p.troca(c, Ponto()); assertNull(p.pagina()); foto(p, "so-sos") }
    @Test fun `abre sem celular e sem permissao`() { val a = Robolectric.buildActivity(TelaRelogio::class.java).setup(); a.get().painel.bate(); assertEquals(1, Loja(a.get()).ponto().dias().size); a.pause().stop().destroy() }
    @Test fun `configuracao do celular entra`() { val c = RuntimeEnvironment.getApplication(); val l = Loja(c); l.recebe("/rumo/config", Config().apply { nome = "Ana" }.texto(), true); assertEquals("Ana", l.config().nome); l.recebe("/rumo/config", "quebrado", true); assertEquals("Ana", l.config().nome); l.recebe("/rumo/ponto", Ponto().apply { poe(LocalDate.of(2026, 1, 5), listOf(480), 3) }.texto(), true); assertEquals(1, l.ponto().dias().size) }
}
