package app.limiar

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.time.Duration
import kotlin.test.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CelularTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val d get() = Diario(app)
    private fun todos(v: View): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { todos(v.getChildAt(it)) } else emptyList()
    private fun Tela.textos() = todos(window.decorView).filterIsInstance<TextView>().map { it.text.toString() }
    private fun Tela.toca(s: String) = todos(window.decorView).filterIsInstance<Button>().first { it.text.startsWith(s) }.performClick()
    private fun foto(t: Tela, nome: String) {
        val r = todos(t.window.decorView).filterIsInstance<ScrollView>().first()
        r.measure(View.MeasureSpec.makeMeasureSpec(780, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        val h = maxOf(1000, r.getChildAt(0).measuredHeight); r.measure(View.MeasureSpec.makeMeasureSpec(780, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)); r.layout(0, 0, 780, h)
        val b = Bitmap.createBitmap(780, h, Bitmap.Config.ARGB_8888); r.draw(Canvas(b)); File("build/fotos").mkdirs(); File("build/fotos/$nome.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    /** Avança o relógio da linha da noite. */
    private fun Noite.avanca(s: Long) { val h = Noite::class.java.getDeclaredField("linha").apply { isAccessible = true }.get(this) as android.os.HandlerThread; shadowOf(h.looper).idleFor(Duration.ofSeconds(s)) }
    private fun shadowOf(l: Looper): ShadowLooper = Shadows.shadowOf(l)

    @Test fun `noite inteira com relógio que cai e volta`() {
        val c = Robolectric.buildService(Noite::class.java, Intent().setAction("noite")).create(); val s = c.get(); c.startCommand(0, 1)
        assertEquals(Noite.Momento.TREINO, Noite.fase); assertTrue(d.ativa > 0); val id = d.ativa
        s.avanca(24 * 60); assertEquals(Noite.Momento.SONO, Noite.fase)
        var antes4 = 0; var com = 0
        for (i in 1..1080) { // 9 h
            if (i !in 600..640) Noite.recebe(Epoca(i, 0.0, 58.0, if (i % 180 > 130) .8 else .05, 70)) // sem relógio das 5 h às 5h20
            s.avanca(30); if (i < 470) antes4 = Noite.toques; com = Noite.toques
        }
        println("sinais $com"); assertEquals(0, antes4); assertTrue(com > 50)
        c.destroy(); assertEquals(Noite.Momento.NADA, Noite.fase); assertEquals(0, d.ativa)
        val j = d.ler(id)!!; val l = j.getJSONArray("linha"); assertTrue(l.length() in 1070..1081, "${l.length()}")
        for (k in 0 until l.length()) { val a = l.getJSONArray(k); if (a.getDouble(4) > 0) assertTrue(a.getInt(0) >= 479 && (a.getDouble(1) > .25)) }
        assertEquals(com, j.getInt("toques"))
    }
    @Test fun `sistema fecha o app e a noite continua`() {
        val a = Robolectric.buildService(Noite::class.java, Intent().setAction("noite")).create(); a.startCommand(0, 1); a.get().avanca(24 * 60 + 600); val id = d.ativa
        a.destroy(); d.ativa = id // simula queda sem encerramento
        val s = Robolectric.buildService(Noite::class.java).create().get(); s.onStartCommand(null, 0, 2); assertEquals(Noite.Momento.SONO, Noite.fase); s.avanca(600); s.onDestroy()
        assertTrue(d.ler(id)!!.getJSONArray("linha").length() >= 20)
    }
    @Test fun `parar no treino não cria noite`() {
        val c = Robolectric.buildService(Noite::class.java, Intent().setAction("noite")).create(); c.startCommand(0, 1); c.get().avanca(60); c.destroy(); assertTrue(d.noites().isEmpty())
    }
    @Test fun `telas, relato, ajuste de volume e pausa`() {
        val t = Robolectric.buildActivity(Tela::class.java).setup().get(); assertTrue(t.textos().any { "epilepsia" in it }); foto(t, "1-cuidado"); t.toca("Entendi")
        assertTrue(t.textos().any { it == "Começar a noite" })
        val id = System.currentTimeMillis() - 9 * 3600_000L; val l = JSONArray(); val det = DetectorRem()
        File("../nucleo/src/test/resources/noite_teste.csv").readLines().map { it.split(',') }.let { n -> val m = Maestro(); n.forEachIndexed { i, x -> val p = det.epoca(x[0].toDouble(), x[1].toDoubleOrNull()); l.put(JSONArray().put(i).put(p ?: -1.0).put(x[0].toDouble()).put(x[1].toDoubleOrNull() ?: -1.0).put(m.passo(i / 120.0, Leitura(x[0].toDouble(), p)) ?: 0.0)) } }
        d.gravar(id, JSONObject().put("inicio", id).put("foco", "Sonho lúcido").put("lugar", "A cidade").put("toques", 205).put("comRelogio", 940).put("linha", l))
        t.inicio(); assertTrue(t.textos().any { it == "Contar como foi a noite" }); foto(t, "2-casa")
        val v = d.volume(false); t.toca("Contar como"); foto(t, "3-relato")
        todos(t.window.decorView).filterIsInstance<CheckBox>().filter { it.text.startsWith("Lembro") || it.text.startsWith("O sinal me") }.forEach { it.isChecked = true }
        todos(t.window.decorView).filterIsInstance<EditText>().first().setText("Uma rua com duas luas"); t.toca("Guardar"); val h = d.ler(id)!!; h.put("marcas", JSONArray().put(JSONObject().put("t", id + 5 * 3600_000L).put("tipo", "acordei")).put(JSONObject().put("t", id + 7 * 3600_000L).put("tipo", "lucido"))); h.put("samsung", JSONArray().put(JSONArray().put(id).put(id + 3600_000L).put(1)).put(JSONArray().put(id + 3600_000L).put(id + 5400_000L).put(3)).put(JSONArray().put(id + 5400_000L).put(id + 8 * 3600_000L).put(2))); d.gravar(id, h); t.detalhe(id); foto(t, "4-noite"); assertTrue(t.textos().any { it == "Períodos de REM" })
        assertTrue(d.volume(false) < v); assertTrue("duas luas" in d.resumo() && "O sinal me acordou" in d.resumo())
        t.relato(id); todos(t.window.decorView).filterIsInstance<CheckBox>().last().isChecked = true; t.toca("Guardar"); assertTrue(t.textos().any { it.startsWith("Pausa até") }); assertTrue(d.pausaAte > System.currentTimeMillis() + 13 * 86_400_000L)
        t.inicio(); assertFalse(t.textos().any { it == "Começar a noite" })
    }
    @Test fun `mensagem do relógio ida e volta`() {
        val e = Epoca(3, .1234, 57.5, null, 80); assertEquals(e, Epoca.ler(e.texto())); assertNull(Epoca.ler("lixo")); assertNull(Epoca.ler("a;b;c;d;e"))
    }

    private fun Tela.chave(s: String) = todos(window.decorView).filterIsInstance<Switch>().first { it.text.startsWith(s) }
    @Test fun `abas, diário, busca e ajustes`() {
        d.aceito = true; val t = Robolectric.buildActivity(Tela::class.java).setup().get(); foto(t, "5-inicio")
        t.abrir(1); assertTrue(t.textos().any { "primeira noite" in it })
        t.abrir(2); t.toca("Novo relato"); t.toca("Guardar"); assertTrue(d.relatos().isEmpty()) // vazio não guarda
        todos(t.window.decorView).filterIsInstance<EditText>().first().setText("Voei sobre um lago"); t.toca("Guardar"); assertEquals(1, d.relatos().size)
        assertTrue(t.textos().any { "Voei" in it }); val b = todos(t.window.decorView).filterIsInstance<EditText>().first(); b.setText("montanha"); assertFalse(t.textos().any { "Voei" in it }); b.setText("LAGO"); assertTrue(t.textos().any { "Voei" in it }); foto(t, "6-diario")
        t.abrir(3); foto(t, "7-ajustes"); t.chave("Vibrar").isChecked = true; t.chave("Voz quando").isChecked = true; assertTrue(d.vibrar && d.vozAoAcordar); assertTrue("Voei" in d.resumo())
    }
    @Test fun `estatísticas aparecem com noites suficientes`() {
        d.aceito = true; val base = System.currentTimeMillis()
        for (i in 1..8) d.gravar(base - i * 86_400_000L, JSONObject().put("inicio", 0).put("foco", if (i % 2 == 0) "Sonho lúcido" else "Viagem astral").put("fone", i > 4).put("comRelogio", 900).put("toques", 60).put("relato", JSONObject().put("marcas", JSONArray(if (i % 4 == 0) listOf("lucido") else listOf("sonhei")))))
        val t = Robolectric.buildActivity(Tela::class.java).setup().get(); t.abrir(1); foto(t, "8-noites"); assertTrue(t.textos().any { it == "lúcido 2 de 4, saída 0 de 4" })
    }
    @Test fun `toques do fone e botão do relógio marcam a noite e pedem silêncio`() {
        val c = Robolectric.buildService(Noite::class.java, Intent().setAction("noite")).create(); val s = c.get(); c.startCommand(0, 1); val id = d.ativa; s.avanca(24 * 60)
        fun corre(n: Int) { repeat(n) { Noite.recebe(Epoca(1, 0.0, 58.0, .9, 70)); s.avanca(30) } }
        corre(500); val antes = Noite.toques; assertTrue(antes > 0); s.toqueDoFone(android.view.KeyEvent.KEYCODE_MEDIA_PAUSE); corre(28); assertEquals(antes, Noite.toques); corre(5); assertTrue(Noite.toques > antes)
        s.toqueDoFone(android.view.KeyEvent.KEYCODE_MEDIA_NEXT); s.toqueDoFone(android.view.KeyEvent.KEYCODE_VOLUME_UP); s.toqueDoFone(android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS); corre(3); c.destroy()
        assertEquals(listOf("acordei", "lucido"), NoiteVista(d.ler(id)!!, id).marcas.map { it.tipo }.filter { it != "relogioVoltou" && it != "nota" })
    }

    private fun corre(s: Noite, n: Int, at: Double = 0.0, fc: Double = 58.0, rem: Double = .05) = repeat(n) { Noite.recebe(Epoca(1, at, fc, rem, 70)); s.avanca(30) }
    private fun marcas(id: Long) = NoiteVista(d.ler(id)!!, id).marcas.map { it.tipo }.filter { !it.startsWith("relogio") }
    private fun comeca(m: Modo): Pair<org.robolectric.android.controller.ServiceController<Noite>, Long> { d.modo = m; val c = Robolectric.buildService(Noite::class.java, Intent().setAction("noite")).create(); c.startCommand(0, 1); val id = d.ativa; c.get().avanca(d.ler(id)!!.getLong("treinoMs") / 1000 + 1); assertEquals(Noite.Momento.SONO, Noite.fase); return c to id }

    @Test fun `madrugada acorda no fim do REM, treina e só depois toca sinais`() {
        val (c, id) = comeca(Modo.MADRUGADA); val s = c.get()
        corre(s, 650); corre(s, 60, rem = .9); assertEquals(Noite.Etapa.DORMINDO, Noite.etapa); assertEquals(0, Noite.toques, "sem sinais antes de acordar")
        corre(s, 2, rem = .1); assertEquals(Noite.Etapa.CHAMANDO, Noite.etapa); corre(s, 2); corre(s, 1, at = .3); assertEquals(Noite.Etapa.DESPERTO, Noite.etapa)
        corre(s, 10, rem = .9); assertEquals(Noite.Etapa.DESPERTO, Noite.etapa); assertEquals(0, Noite.toques); corre(s, 16, rem = .9); assertEquals(Noite.Etapa.DORMINDO, Noite.etapa)
        corre(s, 60, rem = .9); assertTrue(Noite.toques in 1..45, "${Noite.toques}"); c.destroy(); assertEquals(listOf("chamou", "desperto", "voltou"), marcas(id)); assertEquals(Modo.MADRUGADA, Diario.modoDe(d.ler(id)!!))
    }
    @Test fun `madrugada sem resposta, toque para dormir e despertar espontâneo`() {
        comeca(Modo.MADRUGADA).let { (c, id) -> val s = c.get(); repeat(810) { s.avanca(30) }; assertEquals(Noite.Etapa.CHAMANDO, Noite.etapa, "sem relógio acorda no limite"); s.avanca(300); assertEquals(Noite.Etapa.DORMINDO, Noite.etapa); c.destroy(); assertEquals(listOf("chamou", "semResposta", "voltou"), marcas(id)) }
        SystemClockAvanca()
        comeca(Modo.MADRUGADA).let { (c, id) -> val s = c.get(); val um = android.view.KeyEvent.KEYCODE_MEDIA_PLAY; corre(s, 200); s.toqueDoFone(um); assertEquals(Noite.Etapa.DORMINDO, Noite.etapa, "cedo demais só marca"); corre(s, 345); s.toqueDoFone(um); assertEquals(Noite.Etapa.DESPERTO, Noite.etapa); s.avanca(20); s.toqueDoFone(um); assertEquals(Noite.Etapa.DORMINDO, Noite.etapa)
            corre(s, 300, rem = .9); assertEquals(Noite.Etapa.DORMINDO, Noite.etapa, "não acorda duas vezes"); assertTrue(Noite.toques > 0); val n = d.ler(id)!!.getDouble("voltouH")
            c.destroy(); d.ativa = id; val r = Robolectric.buildService(Noite::class.java).create().get(); r.onStartCommand(null, 0, 2); assertEquals(Modo.MADRUGADA, Noite.modo); corre(r, 40, rem = .05); assertEquals(Noite.Etapa.DORMINDO, Noite.etapa); assertEquals(n, d.ler(id)!!.getDouble("voltouH")); r.onDestroy() }
    }
    private fun SystemClockAvanca() = android.os.SystemClock.sleep(60_000)
    @Test fun `cochilo usa detector próprio e termina sozinho`() {
        val (c, id) = comeca(Modo.COCHILO); val s = c.get(); val n = File("../nucleo/src/test/resources/noite_teste.csv").readLines().map { it.split(',') }.drop(660)
        var i = 0; while (Noite.etapa == Noite.Etapa.DORMINDO && i < 230) { n[i].let { Noite.recebe(Epoca(1, it[0].toDouble(), it[1].toDoubleOrNull(), 0.0, 70)) }; s.avanca(30); i++ }
        println("cochilo: fim em ${i / 2} min, ${Noite.toques} sinais"); assertTrue(i in 160..220); assertTrue(Noite.toques > 0); s.toqueDoFone(android.view.KeyEvent.KEYCODE_MEDIA_PAUSE); s.avanca(16); assertTrue(Shadows.shadowOf(s).isStoppedBySelf); c.destroy()
        assertEquals(0, d.recentes(), "cochilo não conta como noite"); d.aceito = true; val t = Robolectric.buildActivity(Tela::class.java).setup().get(); t.detalhe(id); assertTrue(t.textos().any { it == "REM provável" }); foto(t, "9-cochilo")
    }
    @Test fun `deu certo no diário refina, explica e pode ser desligado`() {
        d.aceito = true; val base = System.currentTimeMillis(); val t = Robolectric.buildActivity(Tela::class.java).setup().get()
        fun sessao(dias: Int, m: Modo, certo: String, vararg k: String): Long { val id = base - dias * 86_400_000L; d.gravar(id, JSONObject().put("inicio", id).put("modo", m.name).put("foco", "Sonho lúcido").put("toques", 40)); t.relato(id)
            todos(t.window.decorView).filterIsInstance<RadioButton>().first { it.text == certo }.isChecked = true; todos(t.window.decorView).filterIsInstance<CheckBox>().filter { b -> k.any { b.text.startsWith(it) } }.also { assertEquals(k.size, it.size) }.forEach { it.isChecked = true }; if (dias == 5) foto(t, "10-relato"); t.toca("Guardar"); return id }
        val v = d.volume(false); sessao(9, Modo.SINAIS, "Sim"); assertEquals(v, d.volume(false), "deu certo: nada muda"); assertTrue(d.mudancas.isEmpty())
        val id = sessao(5, Modo.MADRUGADA, "Não", "Demorei muito"); assertEquals(5, d.vigilia); assertTrue(t.textos().any { it == "Ajuste para a próxima" }); assertEquals(1, d.mudancas.size); foto(t, "11-ajuste")
        t.relato(id); t.toca("Guardar"); assertEquals(1, d.mudancas.size, "editar não refina de novo"); assertEquals(0, d.ler(id)!!.getJSONObject("relato").getInt("certo"))
        t.abrir(3); foto(t, "12-ajustes"); t.chave("Ajustar pelo").isChecked = false; sessao(3, Modo.MADRUGADA, "Não", "Não acordei com"); assertEquals(1, d.aviso); assertTrue("Deu certo? Não" in d.resumo())
        d.modo = Modo.MADRUGADA; t.abrir(0); assertFalse(t.textos().any { it == "Começar a noite" }, "limite de 2 por semana"); foto(t, "13-limite"); d.modo = Modo.COCHILO; t.abrir(0); assertTrue(t.textos().any { it == "Começar o cochilo" }); foto(t, "14-casa")
    }

    private fun Tela.par(s: String) = textos().let { t -> t[t.indexOf(s) + 1] }
    private fun semente(lado: Int) = (1L..99L).first { Teste.lado(it, 0) == lado }
    @Test fun `teste às cegas fica mudo no lado certo e não revela nada`() {
        d.aceito = true; for (lado in 0..1) {
            d.comecarTeste(Pergunta.SOM, semente(lado)); val (c, id) = comeca(Modo.COCHILO); val s = c.get(); assertEquals(Modo.SINAIS, Noite.modo, "o teste manda no jeito")
            corre(s, 600, rem = .9); assertEquals(lado == 1, Noite.toques == 0); c.destroy(); d.ativa = id; val r = Robolectric.buildService(Noite::class.java).create().get(); r.onStartCommand(null, 0, 2); val antes = Noite.toques; corre(r, 640, rem = .9); assertEquals(lado == 1, Noite.toques == antes, "o lado sobrevive a uma queda"); r.onDestroy()
            d.relatar(id, JSONObject().put("lucidos", 1).put("marcas", JSONArray(listOf("lucido")))); val t = Robolectric.buildActivity(Tela::class.java).setup().get()
            for (ver in listOf<() -> Unit>({ t.detalhe(id) }, { t.abrir(0) }, { t.abrir(1) }, { t.abrir(4) })) { ver(); assertFalse(t.textos().any { it == "Tocados" || it.contains(Regex("\\d+ sinais")) || it == "Sinais no REM do Samsung" || it == "Com som" || it == "Sem som" }, t.textos().toString()) }
            assertTrue("escondidos" in d.resumo()); assertEquals(1, d.placar()[lado].lucidos); t.encerrar(); assertTrue("escondidos" !in d.resumo()); d.arquivo(id).delete(); android.os.SystemClock.sleep(60_000)
        }
    }
    private fun noiteTeste(dias: Int, lado: Int, lucidos: Int) { val id = System.currentTimeMillis() - dias * 86_400_000L; d.gravar(id, JSONObject().put("inicio", id).put("modo", "SINAIS").put("teste", d.testeId).put("lado", lado).put("relato", JSONObject().put("lucidos", lucidos).put("marcas", JSONArray()))) }
    @Test fun `placar, resultado e uso nos ajustes`() {
        d.aceito = true; val t = Robolectric.buildActivity(Tela::class.java).setup().get(); t.abrir(4); foto(t, "15-teste-vazio"); t.toca("Registrar esta manhã"); foto(t, "16-manha"); t.toca("Guardar"); assertEquals(1, d.manhas().size); assertFalse(t.textos().any { it.startsWith("Registrar esta manhã") })
        d.comecarTeste(Pergunta.HORA, 7); val frio = d.ajuste; for (i in 1..28) noiteTeste(i + 1, i % 2, if (i % 2 == 1 && i % 4 == 1) 1 else if (i % 2 == 1) 2 else 0)
        assertEquals(listOf(14, 14), d.placar().map { it.noites }); assertEquals(29, d.manhas().size); t.abrir(4); foto(t, "17-teste"); assertTrue(t.textos().any { it == "Resultado forte: Após 6 horas rende mais para você." })
        val id = System.currentTimeMillis() - 1000; d.gravar(id, JSONObject().put("inicio", id).put("toques", 9)); d.relatar(id, JSONObject().put("certo", 0).put("marcas", JSONArray(listOf("acordou")))); assertEquals(frio, d.ajuste, "ajuste automático parado no teste")
        t.encerrar(); foto(t, "18-resultado"); t.toca("Usar nos meus"); assertEquals(6, d.inicioH); assertNull(d.pergunta); assertEquals(1, d.testes.size)
    }
    @Test fun `madrugada sorteada respeita o limite`() {
        d.aceito = true; d.comecarTeste(Pergunta.JEITO, semente(0)); val t = Robolectric.buildActivity(Tela::class.java).setup().get(); assertTrue(t.textos().any { it == "Sorteado para hoje: Madrugada." }); assertTrue(t.textos().any { it == "Começar a noite" })
        for (i in 1..2) { val id = System.currentTimeMillis() - i * 86_400_000L; d.gravar(id, JSONObject().put("inicio", id).put("modo", "MADRUGADA")) }; t.inicio(); assertFalse(t.textos().any { it == "Começar a noite" }); t.chave("Noite do teste").isChecked = false; assertTrue(t.textos().any { it.startsWith("Jeito") })
    }
    @Test fun `personalizar guarda tudo e chega à noite`() {
        d.aceito = true; val t = Robolectric.buildActivity(Tela::class.java).setup().get(); for (i in 1..2) d.gravarRelato(i * 1000L, JSONObject().put("tipo", "Sonho").put("texto", "Um elevador $i"))
        t.fino(); todos(t.window.decorView).filterIsInstance<CheckBox>().first { it.text.startsWith("elevador") }.isChecked = true; assertEquals(listOf("elevador"), d.avisos)
        todos(t.window.decorView).filterIsInstance<EditText>().first().setText("a casa da minha avó"); t.toca("Adicionar aviso"); assertEquals(2, d.avisos.size); todos(t.window.decorView).filterIsInstance<EditText>().last().setText("Hoje eu percebo."); t.toca("Guardar frase"); assertEquals("Hoje eu percebo.", d.pessoal.frase); foto(t, "19-personalizar")
        assertFalse(d.guardarVoz(ShortArray(44100))); assertTrue(d.guardarVoz(ShortArray(44100 * 2) { (6000 * kotlin.math.sin(it * .05)).toInt().toShort() })); assertTrue(d.voz()!!.maxOf { it.toInt() } > 25000)
        d.sinal = Som.VOZ; d.maximo = 20; d.cada = 2; d.cochiloMin = 60; val (c, id) = comeca(Modo.COCHILO); val s = c.get(); assertEquals("VOZ", d.ler(id)!!.getString("som")); var i = 0; while (Noite.etapa == Noite.Etapa.DORMINDO && i < 200) { Noite.recebe(Epoca(1, 0.0, 58.0 + i % 9, 0.0, 70)); s.avanca(30); i++ }; assertTrue(i in 99..161, "$i"); assertTrue(Noite.toques <= 20); c.destroy()
        d.restaurar(); assertEquals(Som.PADRAO, d.sinal); assertEquals(2, d.avisos.size); assertNotNull(d.voz())
    }
    @Test fun `calibrar usa noites com Samsung Health`() {
        d.aceito = true; val r = java.util.Random(2)
        for (n in 1..5) { val id = System.currentTimeMillis() - n * 86_400_000L; val l = JSONArray(); val sam = JSONArray(); for (e in 0 until 960) { val rem = (e / 40) % 3 == 0; l.put(JSONArray().put(e).put(((if (rem) .6 else .42) + r.nextGaussian() * .1).coerceIn(0.0, 1.0)).put(0.0).put(58).put(0.0)); if (e % 40 == 0) sam.put(JSONArray().put(id + e * 30000L).put(id + (e + 40) * 30000L).put(if (rem) 3 else 1)) }; d.gravar(id, JSONObject().put("inicio", id).put("comRelogio", 960).put("linha", l).put("samsung", sam)) }
        val (n, c) = d.calibrar(); assertEquals(5, n); println(c); assertTrue(c!!.acerto > c.acertoAtual + .1); val t = Robolectric.buildActivity(Tela::class.java).setup().get(); t.fino(); t.toca("Usar a exigência"); assertTrue(d.limiar in 45..70); assertNotNull(d.estilo(true).limiar)
    }

    private fun noiteRem(dias: Int, escala: Double, samsung: Boolean = false) { val id = System.currentTimeMillis() - dias * 86_400_000L; val l = JSONArray(); val det = DetectorRem()
        File("../nucleo/src/test/resources/noite_teste.csv").readLines().map { it.split(',') }.forEachIndexed { i, x -> val q = det.epoca(x[0].toDouble(), x[1].toDoubleOrNull()); l.put(JSONArray().put(i).put(q?.times(escala) ?: -1.0).put(x[0].toDouble()).put(x[1].toDoubleOrNull() ?: -1.0).put(0.0)) }
        val j = JSONObject().put("inicio", id).put("foco", "Sonho lúcido").put("comRelogio", 940).put("linha", l); if (samsung) j.put("samsung", JSONArray().also { a -> for (k in 0..3) { val t = id + k * 90 * 60_000L; a.put(JSONArray().put(t).put(t + 70 * 60_000L).put(1)); a.put(JSONArray().put(t + 70 * 60_000L).put(t + 90 * 60_000L).put(3)) } }); d.gravar(id, j) }
    @Test fun `aprende o padrão de cada pessoa e usa no detector`() {
        d.aceito = true; val t = Robolectric.buildActivity(Tela::class.java).setup().get(); t.padrao(); foto(t, "20-padrao-vazio"); assertTrue(t.textos().any { it.startsWith("Ainda sem noites") }); assertNull(d.corte())
        for (i in 1..6) noiteRem(i, .5, i % 2 == 0); val c = d.corte()!!; println("corte aprendido $c"); assertTrue(c < .40); assertEquals(6, d.remDasNoites().size); assertEquals(listOf(70.0, 160.0, 250.0, 340.0), d.remDasNoites().first { it.second.peso == 1.0 }.second.inicios)
        t.padrao(); foto(t, "21-padrao"); assertTrue(t.textos().any { it == "Está melhorando?" }); assertTrue(t.textos().any { it.startsWith("Ajustado com as suas últimas 6") })
        d.comecarTeste(Pergunta.HORA, 5); for (i in 7..12) noiteRem(i, .2); assertEquals(c, d.corte()!!, 1e-6, "parado durante o teste"); t.encerrar(); assertTrue(d.corte()!! < c); d.aprender = false; assertNull(d.corte()); d.limiar = 55; assertEquals(.55, d.corte())
    }
    @Test fun `corte aprendido muda quando o som toca`() {
        for (i in 1..3) noiteRem(i, .5); val c = d.corte()!!; val (s, id) = comeca(Modo.SINAIS); corre(s.get(), 500, rem = (c + .40) / 2); assertTrue(Noite.toques > 0); s.destroy(); assertEquals(c, d.ler(id)!!.getDouble("corte"), 1e-6)
        d.arquivo(id).delete(); android.os.SystemClock.sleep(60_000); d.aprender = false; val (s2, _) = comeca(Modo.SINAIS); corre(s2.get(), 500, rem = (c + .40) / 2); assertEquals(0, Noite.toques); s2.destroy()
    }

    private class Falsa : Luzes { val pedidos = ArrayList<Pair<Int, Int>>(); var ok = true; var fechou = false; override fun acende(brilho: Int, pulsos: Int): Boolean { if (ok) pedidos += brilho to pulsos; return ok }; override fun apaga() = Unit; override fun fecha() { fechou = true } }
    /** Uma noite de 6 h com REM provável no fim. Devolve pedidos no treino, no sono, e a noite gravada. */
    private fun noiteDeLuz(m: Falsa): Triple<Int, Int, JSONObject> {
        val antes = Noite.abreMascara; Noite.abreMascara = { _, _ -> m }
        try {
            val c = Robolectric.buildService(Noite::class.java, Intent().setAction("noite")).create(); val s = c.get(); c.startCommand(0, 1); val id = d.ativa
            s.avanca(24 * 60); assertEquals(Noite.Momento.SONO, Noite.fase); val treino = m.pedidos.size
            for (i in 1..600) { Noite.recebe(Epoca(i, 0.0, 58.0, if (i > 500) .8 else .05, 70)); s.avanca(30) }
            c.destroy(); return Triple(treino, m.pedidos.size - treino, d.ler(id)!!)
        } finally { Noite.abreMascara = antes }
    }
    @Test fun `luz acompanha o som no treino e no REM`() {
        d.mascara = "AA:BB:CC:DD:EE:FF"; assertEquals(Canal.AMBOS, d.canal); val m = Falsa(); val (treino, sono, j) = noiteDeLuz(m)
        println("luz: treino $treino, sono $sono, toques ${j.getInt("toques")}"); assertTrue(treino > 0); assertTrue(sono > 20); assertEquals(sono, j.getInt("luzes")); assertEquals(j.getInt("toques"), sono); assertTrue(m.fechou)
        assertTrue(m.pedidos.all { it.first in 2..100 && it.second == 3 }); val b = d.brilho
        d.relatar(d.noites().first(), JSONObject().put("marcas", JSONArray(listOf("acordou")))); assertTrue(d.brilho < b)
    }
    @Test fun `sem máscara nada muda`() {
        val a = Falsa(); val (t, s, j) = noiteDeLuz(a); assertEquals(0, t + s); assertTrue(j.getInt("toques") > 20); assertFalse(j.has("canal"))
    }
    @Test fun `teste da luz fica escuro no lado sem luz`() {
        d.mascara = "AA:BB:CC:DD:EE:FF"; d.comecarTeste(Pergunta.LUZ, (1L..99L).first { Teste.lado(it, 0) == 1 }); val m = Falsa(); val (treino, sono, j) = noiteDeLuz(m)
        assertTrue(treino > 0); assertEquals(0, sono); assertTrue(j.getInt("toques") > 20); assertTrue(d.escondida(j)); assertTrue(d.configDa(d.noites().first()).luzMuda)
    }

    @Test fun `app e placa falam a mesma língua`() {
        val ino = File("../../mask/LimiarLight/LimiarLight.ino").readText(); val regra = File("../../mask/LimiarLight/light.h").readText()
        for (u in listOf(Mascara.SERVICO, Mascara.PEDIDO, Mascara.ESTADO)) assertTrue(u.toString() in ino, "$u")
        fun n(k: String) = Regex("$k = (\\d+)").find(regra)!!.groupValues[1].toInt()
        assertTrue(3 * n("PULSO_MS") + n("DESCANSO_MS") < 9000, "o teste a cada 9 s cabe no descanso da placa"); assertTrue(n("PULSOS_MAXIMO") >= 3)
    }
    @Test fun `o celular abre o relógio e confere tudo`() {
        val antes = Tela.abreRelogio; var abriu = 0; Tela.abreRelogio = { abriu++ }
        try {
            d.aceito = true; val t = Robolectric.buildActivity(Tela::class.java).setup().get(); fun todos(v: android.view.View): List<android.view.View> = listOf(v) + if (v is android.view.ViewGroup) (0 until v.childCount).flatMap { todos(v.getChildAt(it)) } else emptyList()
            todos(t.window.decorView).filterIsInstance<android.widget.Button>().first { it.text == "Conferir tudo antes de dormir" }.performClick(); assertEquals(1, abriu)
            val c = Robolectric.buildService(Noite::class.java, Intent().setAction(Noite.TESTE)).create(); c.startCommand(0, 1)
            assertTrue("○ Relógio: esperando" in t.conferir().first); Noite.recebe(Epoca(1, 0.0, 58.0, .1, 80)); assertTrue("✓ Relógio: 58 batimentos" in t.conferir().first, t.conferir().first); assertFalse("Máscara" in t.conferir().first)
            d.mascara = "AA:BB:CC:DD:EE:FF"; assertTrue("○ Máscara" in t.conferir().first); assertFalse(t.conferir().second); c.destroy()
        } finally { Tela.abreRelogio = antes }
    }

    @Test fun `trocar o idioma mantém as noites`() {
        try {
            val id = System.currentTimeMillis() - 3600_000; d.gravar(id, JSONObject().put("inicio", id).put("foco", "Sonho lúcido").put("lugar", "O riacho").put("saida", "Celular").put("relato", JSONObject().put("certo", 2).put("marcas", JSONArray(listOf("lucido")))))
            assertTrue("Sonho lúcido, O riacho, som por Celular" in d.resumo()); d.idioma = 2
            val r = d.resumo(); assertTrue("Lucid dream, The stream, sound from Phone" in r, r); assertTrue("Did it work? Yes" in r, r); assertEquals(Foco.LUCIDO, d.sessoes().first().second.foco)
            assertEquals("limiar://comecar?idioma=2", Recado.comecar()); d.idioma = 0; assertEquals("Só som", Canal.SOM.nome)
        } finally { Idioma.escolha = 0 }
    }
}
