package app.limiar

import android.content.Context
import android.content.ContextWrapper
import android.widget.*
import org.json.*
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.test.*
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NuvemTest {
    /** As mesmas regras de supabase/limiar.sql, em memória. */
    private class Banco { val cofres = HashMap<String, HashMap<String, Pair<Long, String?>>>(); var cai = -1; var envios = 0
        fun rede(f: String, o: JSONObject): Any? { if (cai == 0) throw Nuvem.Falha("rede"); if (cai > 0) cai--
            val k = o.getString("p_chave"); if (f == "limiar_criar") { cofres.getOrPut(k) { HashMap() }; return null }; if (f == "limiar_apaga") { cofres.remove(k); return null }
            val c = cofres[k] ?: throw Nuvem.Falha("sem_cofre")
            return when (f) { "limiar_lista" -> JSONArray(c.map { JSONArray().put(it.key).put(it.value.first).put(it.value.second == null) })
                "limiar_baixa" -> { val n = o.getJSONArray("p_nomes").lista(); assertTrue(n.size <= 25); JSONArray(n.mapNotNull { x -> c[x]?.let { JSONObject().put("nome", x).put("versao", it.first).put("dado", it.second ?: JSONObject.NULL) } }) }
                else -> { envios++; val n = o.getString("p_nome"); val v = c[n]?.first ?: 0; if (v != o.getLong("p_base")) -1 else { c[n] = v + 1 to (if (o.isNull("p_dado")) null else o.getString("p_dado")); v + 1 } } } } }
    /** Outro celular: mesma instalação de teste, pasta e ajustes próprios. */
    private class Aparelho(b: Context, val n: String) : ContextWrapper(b) { override fun getFilesDir() = File(super.getFilesDir(), n).apply { mkdirs() }; override fun getSharedPreferences(k: String, m: Int) = super.getSharedPreferences("$n-$k", m); override fun getApplicationContext() = this }
    private val a = Aparelho(RuntimeEnvironment.getApplication(), "a"); private val b = Aparelho(RuntimeEnvironment.getApplication(), "b"); private val da = Diario(a); private val db = Diario(b)
    private val banco = Banco(); private val na = Nuvem(a, banco::rede); private val nb = Nuvem(b, banco::rede)
    private fun noite(id: Long, relato: String? = null) = JSONObject().put("inicio", id).put("linha", JSONArray().put(JSONArray().put(0).put(.5).put(0.1).put(60.0).put(0.0))).also { if (relato != null) it.put("relato", JSONObject().put("texto", relato)) }

    @Test fun `celular novo recupera tudo`() {
        da.inicioH = 6; da.frase = "Estou sonhando"; da.volume(true, .02); da.aceito = true; for (i in 1L..45) da.gravar(i, noite(i, "sonho secreto $i")); da.gravarRelato(900, JSONObject().put("texto", "manhã"))
        db.gravar(777, noite(777)); db.inicioH = 5
        val c = na.criar(); assertEquals(47, banco.cofres.values.single().size); assertTrue(banco.cofres.toString().let { "sonho" !in it && "noite" !in it })
        nb.entrar(c.lowercase()); assertEquals(46, db.noites().size); assertEquals("sonho secreto 7", db.ler(7)!!.getJSONObject("relato").getString("texto")); assertEquals("manhã", db.relato(900)!!.getString("texto")); assertEquals(6, db.inicioH); assertEquals("Estou sonhando", db.frase); assertEquals(.02, db.volume(true), 1e-6); assertFalse(db.aceito)
        na.sincronizar(); assertNotNull(da.ler(777)); val e = banco.envios; na.sincronizar(); nb.sincronizar(); assertEquals(e, banco.envios, "nada mudou, nada vai")
    }
    @Test fun `mudanças, conflitos e apagados`() {
        for (i in 1L..3) da.gravarRelato(i, JSONObject().put("texto", "r$i")); da.gravar(50, noite(50)); nb.entrar(na.criar())
        da.gravarRelato(1, JSONObject().put("texto", "novo")); da.apagarRelato(2); na.sincronizar(); nb.sincronizar(); assertEquals("novo", db.relato(1)!!.getString("texto")); assertEquals(listOf(3L, 1L), db.relatos())
        // Editado nos dois: nada quebra e os dois acabam iguais.
        da.gravarRelato(3, JSONObject().put("texto", "a")); db.gravarRelato(3, JSONObject().put("texto", "b")); na.sincronizar(); nb.sincronizar(); na.sincronizar(); assertEquals("b", da.relato(3)!!.getString("texto")); assertEquals("b", db.relato(3)!!.getString("texto"))
        // Apagado num e editado no outro: o texto não se perde.
        da.apagarRelato(3); db.gravarRelato(3, JSONObject().put("texto", "fica")); na.sincronizar(); nb.sincronizar(); na.sincronizar(); assertEquals("fica", da.relato(3)!!.getString("texto"))
        // O relato vale mais que a mudança sem relato.
        da.gravar(50, noite(50, "contei")); db.gravar(50, noite(50).put("samsung", JSONArray())); na.sincronizar(); nb.sincronizar(); assertEquals("contei", db.ler(50)!!.getJSONObject("relato").getString("texto"))
        // Arquivo estragado não vira "apagado" na nuvem.
        da.arquivo(50).writeText("{quebrado"); na.sincronizar(); nb.sincronizar(); assertNotNull(db.ler(50))
    }
    @Test fun `queda no meio continua depois, noite em curso não sobe e código errado avisa`() {
        for (i in 1L..30) da.gravar(i, noite(i)); da.ativa = 30; banco.cai = 10; assertFailsWith<Nuvem.Falha> { na.criar() }; assertTrue(na.ligada); assertEquals("rede", na.erro); banco.cai = -1; na.sincronizar(); assertNull(na.erro); assertEquals(30, banco.cofres.values.single().size)
        banco.cai = 2; assertFailsWith<Nuvem.Falha> { nb.entrar(na.codigo!!) }; banco.cai = -1; nb.sincronizar(); assertEquals(29, db.noites().size)
        assertEquals("codigo", assertFailsWith<Nuvem.Falha> { nb.entrar("abc") }.motivo); assertEquals("sem_cofre", assertFailsWith<Nuvem.Falha> { nb.entrar(Cofre.novo().codigo) }.motivo); assertTrue(nb.ligada, "código errado não desliga o certo")
        na.apagarTudo(); assertFalse(na.ligada); assertTrue(banco.cofres.isEmpty()); assertEquals(30, da.noites().size); assertEquals("sem_cofre", assertFailsWith<Nuvem.Falha> { nb.sincronizar() }.motivo); assertEquals(29, db.noites().size)
    }
    @Test fun `telas da nuvem`() {
        val app = RuntimeEnvironment.getApplication(); Diario(app).aceito = true; val t = Robolectric.buildActivity(Tela::class.java).setup().get(); val n = Nuvem(app, banco::rede)
        fun v() = generateSequence(listOf<android.view.View>(t.window.decorView)) { l -> l.flatMap { x -> if (x is android.view.ViewGroup) (0 until x.childCount).map(x::getChildAt) else listOf() }.ifEmpty { null } }.flatten().toList()
        fun foto(s: String) { val r = v().filterIsInstance<ScrollView>().first()
            fun m(x: Int, k: Int) = android.view.View.MeasureSpec.makeMeasureSpec(x, k)
            r.measure(m(780, 1 shl 30), m(0, 0)); val h = r.getChildAt(0).measuredHeight; r.measure(m(780, 1 shl 30), m(h, 1 shl 30)); r.layout(0, 0, 780, h); val i = android.graphics.Bitmap.createBitmap(780, h, android.graphics.Bitmap.Config.ARGB_8888); r.draw(android.graphics.Canvas(i)); File("build/fotos").mkdirs(); File("build/fotos/$s.png").outputStream().use { o -> i.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o) } }
        fun toca(s: String) = v().filterIsInstance<Button>().first { it.text == s }.performClick()
        fun espera(f: () -> Boolean) { for (i in 1..100) { Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); if (f()) return; Thread.sleep(30) }; fail("não mudou") }
        t.nuvem(n); foto("30-nuvem"); toca("Ligar a cópia"); espera { v().any { it is TextView && it.text.toString() == n.codigo } }; foto("31-nuvem-ligada"); banco.cai = 0; toca("Copiar para a nuvem agora"); espera { v().any { it is TextView && it.text.startsWith("Sem conexão") } }
    }
    /** Usa a nuvem de verdade e apaga tudo no fim. Só roda com LIMIAR_NUVEM=1. */
    @Test fun `nuvem de verdade`() {
        Assume.assumeTrue(System.getenv("LIMIAR_NUVEM") == "1"); val x = Nuvem(a); val y = Nuvem(b)
        for (i in 1L..25) da.gravar(i, noite(i, "teste $i")); val c = x.criar()
        try { y.entrar(c); assertEquals(25, db.noites().size); assertEquals("teste 9", db.ler(9)!!.getJSONObject("relato").getString("texto")); db.gravarRelato(5, JSONObject().put("texto", "ção")); y.sincronizar(); x.sincronizar(); assertEquals("ção", da.relato(5)!!.getString("texto")); println("nuvem real ok") } finally { x.apagarTudo() }
        assertEquals("sem_cofre", assertFailsWith<Nuvem.Falha> { y.sincronizar() }.motivo)
    }
}
