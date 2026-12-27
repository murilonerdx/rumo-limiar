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

    @Test fun `despertador acorda no fim do REM ou no limite`() {
        val d = DetectorRem(); val w = Despertador(5.0, 6.25); val p = ArrayList<Double>(); var i = -1
        for ((k, l) in noite.withIndex()) { val at = l[0].toDouble(); val r = d.epoca(at, l[1].toDoubleOrNull()); p += r ?: 0.0; if (w.passo((k + 1) / 120.0, Leitura(at, r))) { i = k; break } }
        println("acordou em ${(i + 1) / 120.0} h, fase real antes: ${(i - 10..i).map { noite[it][3].trim() }}"); assertTrue((i + 1) / 120.0 in 5.0..6.25); assertTrue((i + 1) / 120.0 >= 6.25 || p.takeLast(24).count { it > .4 } >= 10)
        val v = Despertador(5.0, 6.25); assertEquals(750, (1..900).first { v.passo(it / 120.0, Leitura(0.0, null)) }, "sem relógio, só no limite")
        val u = Despertador(5.0, 6.25); assertEquals(650, (1..900).first { u.passo(it / 120.0, Leitura(if (it == 650) .3 else 0.0, .9)) })
    }
    @Test fun `cochilo toca com relógio a partir de 10 min e sem ele a partir de 40`() {
        fun m() = Maestro(1 / 6.0, Rigor.EQUILIBRIO, semRelogioH = 2 / 3.0, tardeH = 99.0)
        m().let { m -> assertEquals(20, (1..200).first { m.passo(it / 120.0, Leitura(0.0, .6)) != null }) }; m().let { m -> assertEquals(80, (1..200).first { m.passo(it / 120.0, Leitura(0.0, null)) != null }) }
        val a = DetectorRem(); val b = DetectorRem(inicioH = 6.0); var x = 0.0; var y = 0.0
        val n = noite.drop(600).take(180); n.forEach { l -> x = maxOf(x, a.epoca(l[0].toDouble(), l[1].toDoubleOrNull()) ?: 0.0); y = maxOf(y, b.epoca(l[0].toDouble(), l[1].toDoubleOrNull()) ?: 0.0) }; assertTrue(y > x)
    }
    @Test fun `roteiro da madrugada cabe no tempo e só diminui`() {
        for (f in Foco.entries) for (l in listOf(null, Lugar.todos[0], Lugar.todos[9])) for (g in listOf(true, false)) for (m in Roteiro.VIGILIAS) {
            val r = Roteiro.madrugada(f, l, m, g); assertTrue(r.zipWithNext().all { (a, b) -> a.t < b.t && a.volume > b.volume }); assertEquals(if (g) 1 else 0, r.count { it.grava > 0 })
            r.zipWithNext().forEach { (a, b) -> if (a.grava > 0) assertTrue(b.t - a.t > a.grava + 4) }
            assertTrue(r.last().t / 60.0 in m * .75..m * 1.25, "$f $m min: ${r.last().t / 60.0}")
        }
    }
    private fun ses(m: Modo, certo: Int, vararg k: String, sinais: Int = 50, f: Foco = Foco.LUCIDO) = Sessao(m, f, certo, k.toSet(), sinais)
    @Test fun `refino muda uma coisa por vez, com motivo e dentro dos limites`() {
        val a = Ajuste(); val S = Modo.SINAIS; val M = Modo.MADRUGADA
        assertNull(Refino.proximo(a, listOf())); assertNull(Refino.proximo(a, listOf(ses(S, 2, "acordou"), ses(S, 0, "acordou"))), "deu certo: não mexe")
        assertNull(Refino.proximo(a, listOf(ses(S, 0, "acordou")))); assertEquals(Rigor.MIRA, Refino.proximo(a, listOf(ses(S, 0, "acordou"), ses(S, 1, "acordou")))!!.ajuste.rigor)
        assertNull(Refino.proximo(a.copy(rigor = Rigor.MIRA), listOf(ses(S, 0, "acordou"), ses(S, 1, "acordou")), 1), "espera testar o ajuste novo")
        assertEquals(Rigor.MAIS, Refino.proximo(a, List(3) { ses(S, 0) })!!.ajuste.rigor); assertNull(Refino.proximo(a, List(3) { ses(S, 0, "mal") }), "sono ruim nunca aumenta sinais"); assertNull(Refino.proximo(a, List(3) { ses(S, 0, sinais = 0) }))
        assertEquals(5, Refino.proximo(a, listOf(ses(M, 0, "semDormir")))!!.ajuste.vigilia); assertNull(Refino.proximo(a.copy(vigilia = 5), listOf(ses(M, 0, "semDormir"))))
        assertEquals(2, Refino.proximo(a, listOf(ses(M, 0, "naoAcordei")))!!.ajuste.aviso); assertEquals(6.0, Refino.proximo(a, List(2) { ses(M, 0, "semSonho") })!!.ajuste.janelaH)
        assertEquals(30, Refino.proximo(a, List(2) { ses(M, 0) })!!.ajuste.vigilia); assertNull(Refino.proximo(a, listOf(ses(M, 0), ses(M, 0), ses(M, 0, "semDormir"))), "não alonga para quem já perdeu o sono")
        // Qualquer sequência respeita os limites e muda um campo por vez.
        val r = java.util.Random(4); val nomes = listOf("acordou", "ouvi", "mal", "medo", "semDormir", "naoAcordei", "semSonho"); var x = a; val h = ArrayList<Sessao>(); var desde = 0
        repeat(4000) { h.add(0, Sessao(Modo.entries[r.nextInt(3)], Foco.LUCIDO, r.nextInt(4) - 1, nomes.filter { r.nextInt(4) == 0 }.toSet(), r.nextInt(3) * 20)); desde++; Refino.proximo(x, h, desde)?.let { m -> val y = m.ajuste
            assertEquals(1, listOf(x.inicioH != y.inicioH, x.rigor != y.rigor, x.vigilia != y.vigilia, x.janelaH != y.janelaH, x.aviso != y.aviso).count { it }); assertTrue(m.texto.isNotBlank()); x = y; desde = 0 }
            assertTrue(x.inicioH in 3..6 && x.vigilia in Roteiro.VIGILIAS && x.janelaH in 5.0..6.0 && x.aviso in 1..3) }
    }
    @Test fun `sugestão compara, respeita descanso e limite semanal`() {
        val S = Modo.SINAIS; val M = Modo.MADRUGADA; val F = Foco.LUCIDO
        assertEquals(S, Refino.sugerir(F, listOf(), 0, 0).modo); assertEquals(M, Refino.sugerir(F, listOf(ses(S, 0)), 1, 0).modo); assertNull(Refino.sugerir(F, listOf(), 4, 0).modo)
        val b = List(3) { ses(M, 2) } + List(3) { ses(S, 0) }; assertEquals(M, Refino.sugerir(F, b, 1, 1).modo); assertEquals(S, Refino.sugerir(F, b, 1, 2).modo); assertEquals(S, Refino.sugerir(Foco.PROJECAO, b, 1, 0).modo, "cada treino tem a própria conta")
    }

    @Test fun `sorteio equilibrado e imprevisível`() {
        for (k in 1L..200L) for (b in 0 until 5) assertEquals(2, (0..3).sumOf { Teste.lado(k, b * 4 + it) }); val m = (1L..2000L).count { Teste.lado(it, 0) == 1 }; assertTrue(m in 850..1150, "$m")
        assertTrue((1L..50L).map { k -> (0..7).map { Teste.lado(k, it) } }.toSet().size > 20)
    }
    @Test fun `chance e faixa batem com simulação`() {
        val r = java.util.Random(3); fun gama(meio: Int): Double { var s = 0.0; repeat(meio) { val g = r.nextGaussian(); s += g * g / 2 }; return s } // Gama(meio/2)
        for ((a, b) in listOf(Teste.Placar(14, 5) to Teste.Placar(14, 1), Teste.Placar(8, 0) to Teste.Placar(9, 0), Teste.Placar(20, 2) to Teste.Placar(30, 9))) {
            val n = 60000; val x = DoubleArray(n) { gama(1 + 2 * a.lucidos) / (3 + a.noites) }; val c = x.count { it > gama(1 + 2 * b.lucidos) / (3 + b.noites) } / n.toDouble(); assertEquals(c, Teste.chance(a, b), .01); assertEquals(1.0, Teste.chance(a, b) + Teste.chance(b, a), 1e-3)
            x.sort(); val f = a.faixa(); assertEquals(x[(n * .05).toInt()] * 7, f.first, .06); assertEquals(x[(n * .95).toInt()] * 7, f.second, .15)
        }
        assertEquals(Teste.Veredito.CEDO, Teste.veredito(Teste.Placar(7, 7), Teste.Placar(20, 0)).first); assertEquals(Teste.Veredito.FORTE to 1, Teste.veredito(Teste.Placar(14, 0), Teste.Placar(14, 8))); assertEquals(Teste.Veredito.NADA, Teste.veredito(Teste.Placar(14, 3), Teste.Placar(14, 2)).first)
    }
    @Test fun `avisos de sonho saem dos relatos`() {
        val a = Avisos.achar(listOf("Eu estava na casa da minha avó e havia um elevador", "O elevador subia sem parar. Elevador, elevador!", "Duas casas e muita água", "Água na rua")); assertEquals(setOf("casa", "elevador", "água"), a.map { it.first }.toSet()); assertTrue(a.all { it.second == 2 }); assertTrue(Avisos.achar(listOf("um só relato com avião")).isEmpty())
    }
    @Test fun `calibragem acha a exigência que mais acerta`() {
        val r = java.util.Random(5); val p = List(5 * 480) { val rem = r.nextDouble() < .35; ((if (rem) .55 else .38) + r.nextGaussian() * .12).coerceIn(0.0, 1.0) to rem }
        val c = Calibragem.achar(p, 5, .40)!!; println(c); assertTrue(c.acerto > c.acertoAtual + .1 && c.minutos >= 30); assertNull(Calibragem.achar(p, 4, .4)); assertNull(Calibragem.achar(p.map { it.first to false }, 5, .4))
    }
    @Test fun `sons, voz gravada e estilo`() {
        for (s in Som.entries) { val m = Sinal.mono(s, null); assertTrue(abs(m.first().toInt()) < 20 && abs(m.last().toInt()) < 20); assertTrue(m.maxOf { abs(it.toInt()) } in 25000..30000, s.nome); assertTrue((0 until 441).maxOf { abs(m[it].toInt()) } < 8000, "começa suave: ${s.nome}") }
        val T = Sinal.TAXA; val fala = ShortArray(T * 5) { k -> if (k in T until 2 * T) (3000 * kotlin.math.sin(k * .03)).toInt().toShort() else (k % 7).toShort() }; val v = Sinal.preparaVoz(fala)!!
        assertTrue(v.size in T..(T * 1.5).toInt()); assertTrue(v.maxOf { abs(it.toInt()) } > 25000); assertEquals(0, v.first().toInt()); assertNull(Sinal.preparaVoz(ShortArray(T * 3) { 5 })); assertNull(Sinal.preparaVoz(ShortArray(0))); assertEquals(2 * (T + v.size), Sinal.estereo(v, false).size)
        val m = Maestro(estilo = Estilo(cada = 4, maximo = 10, subida = 0.0)); val q = (1..1000).filter { m.passo(4 + it / 120.0, Leitura(0.0, .9)) != null }; assertEquals(10, q.size); assertTrue(q.zipWithNext().all { (a, b) -> b - a == 4 })
        assertNull(Maestro(estilo = Estilo(limiar = .6)).passo(5.0, Leitura(0.0, .5)))
        val meu = Pessoal("Hoje eu percebo.", listOf("água"), 6, 1.4); for (r in listOf(Roteiro.montar(Foco.LUCIDO, null, false, meu), Roteiro.madrugada(Foco.LUCIDO, null, 10, false, meu))) { assertTrue(r.any { it.texto == "Quando aparecer água, vou lembrar que estou sonhando." } && r.any { it.texto == "Hoje eu percebo." }); assertTrue(r.zipWithNext().all { (a, b) -> a.t < b.t && a.volume > b.volume }) }
    }

    @Test fun `corte pessoal começa comum e chega a meio a meio em 3 noites`() {
        val baixo = List(480) { it / 480.0 * .3 }; val alto = List(480) { .5 + it / 480.0 * .5 }; val R = Rigor.EQUILIBRIO; assertNull(Perfil.corte(listOf(), R)); assertNull(Perfil.corte(listOf(baixo.take(100)), R))
        val b = (1..5).map { Perfil.corte(List(it) { baixo }, R)!! }; assertTrue(b[0] < .40 && b[1] < b[0] && b[2] < b[1]); assertEquals(b[2], b[4], 1e-3); assertEquals((.40 + .207) / 2, b[2], .005); assertTrue(Perfil.corte(List(3) { alto }, R)!! > .55)
        assertTrue(Perfil.corte(List(3) { baixo }, Rigor.MAIS)!! < b[2] && b[2] < Perfil.corte(List(3) { baixo }, Rigor.MIRA)!!); assertEquals(.70, Perfil.corte(List(3) { List(200) { 1.0 } }, R)!!, 1e-9)
    }
    @Test fun `padrão de REM aprende, prevê e mede o próprio erro`() {
        val e = BooleanArray(900); for (i in 100 until 130) e[i] = true; for (i in 150 until 170) e[i] = true; e[300] = true; for (i in 320 until 380) e[i] = true; assertEquals(listOf(50.0, 150.0), Perfil.inicios(e.toList())); assertTrue(Perfil.inicios(List(50) { it == 3 }).isEmpty())
        val z = Perfil.padrao(listOf()); assertEquals(67.0, z.primeiro); assertEquals(102.0, z.ciclo); assertEquals(5, z.previsao().size)
        val r = java.util.Random(1); val n = List(12) { val a = 110 + r.nextGaussian() * 8; NoiteRem(List(4) { k -> a + k * 85 + r.nextGaussian() * 5 }, 1.0) }; val p = Perfil.padrao(n); assertTrue(p.primeiro in 102.0..112.0 && p.ciclo in 83.0..90.0, "$p")
        val (a, b) = Perfil.erro(n)!!; println("erro comum $a, pessoal $b"); assertTrue(b < a * .7); assertNull(Perfil.erro(n.take(4)))
        val meio = Perfil.padrao(n.map { it.copy(peso = .5) }.take(1)); assertTrue(meio.primeiro < Perfil.padrao(n.take(1)).primeiro)
    }

    @Test fun `código abre só a própria cópia e acusa erros`() {
        repeat(300) { val c = Cofre.novo(); assertTrue(Regex("([0-9A-Z]{4}-){6}[0-9A-Z]{4}").matches(c.codigo)); val l = Cofre.ler(" " + c.codigo.lowercase().replace('-', ' ').replace('0', 'o').replace('1', 'l'))!!; assertEquals(c.codigo, l.codigo); assertEquals(c.acesso, l.acesso) }
        val a = Cofre.novo(); val b = Cofre.novo(); val d = "sonhei que voava, ção".repeat(50).toByteArray(); val f = a.fecha("noite/1", d); val h = a.nome("noite/1")
        val (n, v) = a.abre(h, f)!!; assertEquals("noite/1", n); assertContentEquals(d, v); assertNotEquals(Cofre.hex(f), Cofre.hex(a.fecha("noite/1", d))); assertTrue(f.size < d.size)
        assertNull(b.abre(h, f)); assertNull(a.abre(a.nome("noite/2"), f)); assertNull(a.abre(h, f.copyOf().also { it[30] = (it[30] + 1).toByte() })); assertNull(a.abre(h, ByteArray(3))); assertFalse(String(f, Charsets.ISO_8859_1).contains("noite"))
        assertNull(Cofre.ler("")); assertNull(Cofre.ler("ZZZZ".repeat(7))); val erros = (0 until 27).count { i -> val s = a.codigo.replace("-", ""); Cofre.ler(s.substring(0, i) + (if (s[i] == '7') '8' else '7') + s.substring(i + 1)) == null }; assertTrue(erros >= 25, "$erros")
        assertEquals(3, setOf(a.acesso, a.nome("acesso"), h).size)
    }

    @Test fun `treino em ingles sem sobra de portugues`() {
        try {
            Idioma.escolha = 2; val ruim = Regex("[ãõçáéíóúâêô]|\\b(não|que|para|você|com|uma|sonho)\\b", RegexOption.IGNORE_CASE); assertEquals(16, Lugar.todos.size); assertEquals("O campo", Lugar.todos[0].chave)
            for (f in Foco.entries) for (l in Lugar.todos) for (m in Roteiro.montar(f, l, true) + Roteiro.madrugada(f, l, 30, true)) m.texto?.let { assertFalse(ruim.containsMatchIn(it), it) }
            for (x in Modo.entries.flatMap { listOf(it.nome, it.explica) } + Pergunta.entries.flatMap { listOf(it.nome, it.a, it.b, it.explica) } + Som.entries.map { it.nome } + Rigor.entries.map { it.nome } + Fase.entries.map { it.nome }) assertFalse(ruim.containsMatchIn(x), x)
        } finally { Idioma.escolha = 0 }
        assertEquals("O campo", Lugar.todos[0].nome)
    }
}
