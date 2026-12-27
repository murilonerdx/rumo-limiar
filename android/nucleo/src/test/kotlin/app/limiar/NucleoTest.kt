package app.limiar

import kotlin.math.abs
import kotlin.test.*

class NucleoTest {
    private val noite = recurso("noite_teste.csv").trim().lines().map { it.split(',') }

    @Test fun `detector em Kotlin repete o treino em Python`() {
        val d = DetectorRem(); var pior = 0.0
        noite.forEach { val p = d.epoca(it[0].toDouble(), it[1].toDoubleOrNull()); if (p != null) pior = maxOf(pior, abs(p - it[2].toDouble())) }
        println("épocas ${noite.size}, maior diferença $pior"); assertTrue(pior < 1e-6)
    }
    @Test fun `sem batimento por 5 min o detector se cala`() {
        val d = DetectorRem(); assertNull(d.epoca(0.0, null)); assertNotNull(d.epoca(0.0, 60.0))
        val r = (1..10).map { d.epoca(0.0, null) }; assertNotNull(r[8]); assertNull(r[9])
    }
    @Test fun `noite real toca só depois de 4 h e nunca logo após movimento`() {
        val d = DetectorRem(); val m = Maestro(); val tocou = ArrayList<Int>()
        noite.forEachIndexed { i, l -> val at = l[0].toDouble(); if (m.passo((i + 1) / 120.0, Leitura(at, d.epoca(at, l[1].toDoubleOrNull()))) != null) tocou += i }
        println("toques ${tocou.size}, em REM ${tocou.count { noite[it][3].trim() == "5" }}")
        assertTrue(tocou.isNotEmpty()); assertTrue(tocou.first() >= 479)
        tocou.forEach { i -> assertTrue((0..3).all { noite[i - it][0].toDouble() <= .10 }) }
    }
    @Test fun `sem relógio espera 6 h`() {
        val m = Maestro(); val i = (1..1300).first { m.passo(it / 120.0, Leitura(0.0, null)) != null }; assertEquals(720, i)
        assertTrue((1201..1400).all { m.passo(it / 120.0, Leitura(0.0, null)) == null }, "para depois de 10 h")
    }
    @Test fun `volume sobe devagar, respeita o teto e recua se acordar`() {
        val m = Maestro(tetoInicial = 2.5); val v = (1..60).map { m.passo(7.0, Leitura(0.0, .9))!! }
        assertEquals(1.0, v[0]); assertTrue(v.zipWithNext().all { (a, b) -> b >= a && b <= a * 1.061 }); assertEquals(2.5, v.last(), 1e-9)
        assertNull(m.passo(7.0, Leitura(.4, .9))); assertEquals(1, m.despertares); assertTrue(m.teto < 2.5)
        val silencio = generateSequence { m.passo(7.0, Leitura(0.0, .9)) ?: -1.0 }.takeWhile { it < 0 }.count(); assertEquals(19, silencio)
        repeat(80) { m.passo(7.0, Leitura(0.0, .9)) }; assertTrue(m.passo(7.0, Leitura(0.0, .9))!! <= m.teto + 1e-9)
    }
    @Test fun `coletor separa parado de movimento em qualquer posição`() {
        val c = Coletor(); for (i in 0 until 750) c.aceleracao(i * 40L, 0.0, .6, .8); c.batimento(0.0); c.batimento(58.0); c.batimento(60.0); c.batimento(90.0)
        assertEquals(0.0 to 60.0, c.fechar())
        for (i in 750 until 1500) c.aceleracao(i * 40L, 0.0, .6 + if (i in 1000 until 1125 && i % 2 == 0) .2 else 0.0, .8)
        val (a, f) = c.fechar(); assertTrue(a in .15..0.24, "$a"); assertNull(f)
    }
    @Test fun `roteiros completos, na ordem e com volume decrescente`() {
        assertEquals(16, Lugar.todos.size)
        for (f in Foco.entries) for (l in Lugar.todos + null) for (c in listOf(true, false)) {
            val r = Roteiro.montar(f, l, c); assertTrue(r.zipWithNext().all { (a, b) -> a.t < b.t && a.volume > b.volume }); assertEquals(if (c) 16 else 13, r.count { it.texto == null })
            assertTrue(Roteiro.duracao(r) / 60 in 15..30); r.forEach { assertTrue(it.texto?.isNotBlank() ?: true) }
        }
        println("treino completo ${Roteiro.duracao(Roteiro.montar(Foco.LUCIDO, Lugar.todos[0], true)) / 60} min, curto ${Roteiro.duracao(Roteiro.montar(Foco.LUCIDO, Lugar.todos[0], false)) / 60} min")
    }
    @Test fun `sinal começa e termina em silêncio, sem estourar`() {
        val p = Sinal.pcm; assertTrue(abs(p.first().toInt()) < 20 && abs(p.last().toInt()) < 20); assertTrue(p.maxOf { abs(it.toInt()) } in 25000..30000)
    }
    @Test fun `cuidado entre noites`() {
        assertTrue(Cuidado.pausar(true, listOf())); assertTrue(Cuidado.pausar(false, listOf(true, true, false, true))); assertFalse(Cuidado.pausar(false, listOf(true, true, false, false, true)))
        assertTrue(Cuidado.ajustar(.02, true, true) < .02); assertTrue(Cuidado.ajustar(.02, false, false) > .02); assertEquals(.02, Cuidado.ajustar(.02, false, true))
    }

    @Test fun `fases em Kotlin repetem o Python e geram resumo`() {
        val n = recurso("fases_teste.csv").trim().lines().map { it.split(',') }; val at = n.map { it[0].toDouble() }; val fc = n.map { it[1].toDoubleOrNull() }
        val p = Fases.probabilidades(at, fc)!!; var pior = 0.0; p.forEachIndexed { i, x -> for (k in 0..3) pior = maxOf(pior, abs(x[k] - n[i][2 + k].toDouble())) }
        println("fases: maior diferença $pior"); assertTrue(pior < 1e-3)
        val t = Fases.trechos(at, fc)!!; assertEquals(0, t.first().ini); assertEquals(n.size, t.last().fim); assertTrue(t.zipWithNext().all { (a, b) -> a.fim == b.ini && a.fase != b.fase })
        val r = Resumo(t, listOf(10, 500)); println("REM ${r.minutos(Fase.REM)} min, real ${n.count { it[6].trim() == "5" } / 2} min; acordou ${r.despertares.size} vezes"); assertTrue(r.dormindo > 200)
        assertNull(Fases.trechos(at, fc.map { null })); assertNull(Fases.trechos(at.take(5), fc.take(5)))
        assertNotNull(Fases.trechos(at, fc.mapIndexed { i, v -> if (i < 30) null else v }))
    }
    @Test fun `acordar do sonho gera no máximo 3 frases, espaçadas`() {
        val m = Maestro(); var v = 0; val quando = ArrayList<Double>()
        for (i in 1..1200) { val l = Leitura(if (i % 20 == 0) .3 else 0.0, .9); val h = i / 120.0; m.passo(h, l); if (m.acordouDoSonho(h, l)) { v++; quando += h } }
        assertEquals(3, v); assertTrue(quando.first() >= 4 && quando.zipWithNext().all { (a, b) -> b - a >= .65 })
        val s = Maestro(); for (i in 1..1200) { val l = Leitura(if (i % 20 == 0) .3 else 0.0, .05); s.passo(i / 120.0, l); assertFalse(s.acordouDoSonho(i / 120.0, l)) }
    }
    @Test fun `rigor, início e silêncio pedido`() {
        fun primeira(m: Maestro, rem: Double) = (1..1300).firstOrNull { m.passo(it / 120.0, Leitura(0.0, rem)) != null }
        assertEquals(360, primeira(Maestro(3.0), .9)); assertEquals(600, primeira(Maestro(5.0), .9)); assertEquals(720, primeira(Maestro(), .3)); assertNull(primeira(Maestro(4.0, Rigor.MIRA), .44)); assertEquals(480, primeira(Maestro(4.0, Rigor.MAIS), .3))
        val m = Maestro(); m.passo(7.0, Leitura(0.0, .9)); m.silenciar(15); assertEquals(29, (1..60).indexOfFirst { m.passo(7.0, Leitura(0.0, .9)) != null })
    }
    @Test fun `sons de fone sem estouro e com os dois lados`() {
        for (p in listOf(Sinal.fone, Balanco.pcm)) { val e = p.filterIndexed { i, _ -> i % 2 == 0 }.maxOf { abs(it.toInt()) }; val d = p.filterIndexed { i, _ -> i % 2 == 1 }.maxOf { abs(it.toInt()) }; assertTrue(e in 3000..32000 && d in 3000..32000, "$e $d") }
        val b = Balanco.pcm; val salto = abs(b[0] - b[b.size - 2]); assertTrue(salto < 1500, "emenda $salto")
    }
    @Test fun `padrões só comparam grupos com 3 noites`() {
        fun n(f: String, s: String, l: Boolean) = NoiteContada(f, "", s, true, 50, l, false)
        assertTrue(Padroes.comparar(listOf(n("a", "x", true), n("b", "y", false))).isEmpty())
        val r = Padroes.comparar(List(3) { n("a", "x", it == 0) } + List(4) { n("b", "x", true) }); assertEquals(setOf("Treino"), r.keys); assertEquals(listOf(4, 1), r["Treino"]!!.map { it.lucido })
    }
}
