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
        val d = DetectorRem(); val m = Maestro(.02, .08); val tocou = ArrayList<Int>()
        noite.forEachIndexed { i, l -> val at = l[0].toDouble(); if (m.passo((i + 1) / 120.0, Leitura(at, d.epoca(at, l[1].toDoubleOrNull()))) != null) tocou += i }
        println("toques ${tocou.size}, em REM ${tocou.count { noite[it][3].trim() == "5" }}")
        assertTrue(tocou.isNotEmpty()); assertTrue(tocou.first() >= 479)
        tocou.forEach { i -> assertTrue((0..3).all { noite[i - it][0].toDouble() <= .10 }) }
    }
    @Test fun `sem relógio espera 6 h`() {
        val m = Maestro(.02, .08); val i = (1..1300).first { m.passo(it / 120.0, Leitura(0.0, null)) != null }; assertEquals(720, i)
        assertTrue((1201..1400).all { m.passo(it / 120.0, Leitura(0.0, null)) == null }, "para depois de 10 h")
    }
    @Test fun `volume sobe devagar, respeita o teto e recua se acordar`() {
        val m = Maestro(.02, .05); val v = (1..60).map { m.passo(7.0, Leitura(0.0, .9))!! }
        assertEquals(.02, v[0]); assertTrue(v.zipWithNext().all { (a, b) -> b >= a && b <= a * 1.061 }); assertEquals(.05, v.last(), 1e-9)
        assertNull(m.passo(7.0, Leitura(.4, .9))); assertEquals(1, m.despertares); assertTrue(m.teto < .05)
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
}
