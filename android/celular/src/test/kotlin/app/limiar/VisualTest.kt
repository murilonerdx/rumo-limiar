package app.limiar

import android.view.*
import android.widget.*
import org.json.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.test.*

/** As telas principais em celular pequeno com letra grande, comum e tablet. Nada pode ficar cortado. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class VisualTest {
    private fun todos(v: View): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { todos(v.getChildAt(it)) } else emptyList()
    private fun confere(nome: String, w: Int, h: Int, letra: Float, idioma: Int = 1) {
        RuntimeEnvironment.setQualifiers("w${w}dp-h${h}dp-xhdpi"); RuntimeEnvironment.setFontScale(letra); val app = RuntimeEnvironment.getApplication(); val d = Diario(app); d.aceito = true; d.idioma = idioma
        val id = System.currentTimeMillis() - 9 * 3600_000L; val l = JSONArray(); val det = DetectorRem()
        File("../nucleo/src/test/resources/noite_teste.csv").readLines().map { it.split(',') }.forEachIndexed { i, x -> val q = det.epoca(x[0].toDouble(), x[1].toDoubleOrNull()); l.put(JSONArray().put(i).put(q ?: -1.0).put(x[0].toDouble()).put(x[1].toDoubleOrNull() ?: -1.0).put(if (i > 480 && (q ?: 0.0) > .4) .5 else 0.0)) }
        d.gravar(id, JSONObject().put("inicio", id).put("foco", "Sonho lúcido").put("comRelogio", 900).put("linha", l).put("relato", JSONObject().put("texto", "Voei sobre a cidade").put("marcas", JSONArray(listOf("sonhei", "lucido")))))
        val t = Robolectric.buildActivity(Tela::class.java).setup().get(); val erros = ArrayList<String>()
        val telas = listOf<Pair<String, () -> Unit>>("noite" to { t.abrir(0) }, "noites" to { t.abrir(1) }, "teste" to { t.abrir(4) }, "diario" to { t.abrir(2) }, "ajustes" to { t.abrir(3) }, "detalhe" to { t.detalhe(id) }, "padrao" to { t.padrao() }, "nuvem" to { t.nuvem() }, "envio" to { t.doacao() }, "fino" to { t.fino() }, "como" to { t.como() }, "conferir" to { Noite.fase = Noite.Momento.TESTE; try { t.inicio() } finally { Noite.fase = Noite.Momento.NADA } }, "mascara0" to { d.mascara = ""; t.mascara() }, "mascara1" to { d.mascara = "AA:BB:CC:DD:EE:FF"; t.mascara() })
        val outras = if (idioma != 2) listOf() else listOf<Pair<String, () -> Unit>>("relato" to { t.relato(id) }, "manha" to { t.manha(id) }, "solto" to { t.solto(id) }, "fino" to { t.fino() })
        for ((n, abre) in telas + outras) { abre(); val r = t.window.decorView; val W = w * 2; val H = h * 2; fun m(x: Int) = View.MeasureSpec.makeMeasureSpec(x, View.MeasureSpec.EXACTLY)
            r.measure(m(W), m(H)); r.layout(0, 0, W, H)
            for (v in todos(r).filterIsInstance<TextView>()) { val y = v.layout ?: continue; if (idioma == 2 && v.text.toString() != "Português" && !v.text.contains("Idioma") && !v.text.contains("Voei") && PORTUGUES.containsMatchIn(v.text)) erros += "$n: em português: ${v.text}"
                if (v is EditText || v.text.isEmpty()) continue
                val cabe = v.height - v.compoundPaddingTop - v.compoundPaddingBottom; if (y.height > cabe + 2) erros += "$n: altura: ${v.text}"
                if ((0 until y.lineCount).any { y.getEllipsisCount(it) > 0 || y.getLineMax(it) > v.width - v.compoundPaddingLeft - v.compoundPaddingRight + 2 }) erros += "$n: largura: ${v.text}" }
            if (n in listOf("noite", "como", "detalhe", "mascara0", "mascara1", "conferir", "ajustes", "noites")) { val b = android.graphics.Bitmap.createBitmap(W, H, android.graphics.Bitmap.Config.ARGB_8888); r.draw(android.graphics.Canvas(b)); File("build/fotos").mkdirs(); File("build/fotos/v-$nome-$n.png").outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } } }
        assertTrue(erros.isEmpty(), "$nome\n" + erros.joinToString("\n"))
    }
    @Test @Config(sdk = [34]) fun `celular pequeno com letra grande`() = confere("pequeno", 320, 640, 1.5f)
    @Test @Config(sdk = [34]) fun `celular comum`() = confere("comum", 390, 844, 1f)
    @Test @Config(sdk = [34]) fun `tablet`() = confere("tablet", 800, 1100, 1f)
    @Test @Config(sdk = [34]) fun `ingles pequeno`() = ingles { confere("en-pequeno", 320, 640, 1.5f, 2) }
    @Test @Config(sdk = [34]) fun `ingles comum`() = ingles { confere("en-comum", 390, 844, 1f, 2) }
    private fun ingles(f: () -> Unit) = try { f() } finally { Idioma.escolha = 0 }
    private val PORTUGUES = Regex("[ãõçáéíóúâêô]|\\b(não|que|para|noite|sonho|você|com|uma|dos|das|seu|sua|em)\\b", RegexOption.IGNORE_CASE)
}
