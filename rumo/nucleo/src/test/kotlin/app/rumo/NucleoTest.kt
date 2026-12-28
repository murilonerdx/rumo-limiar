package app.rumo

import java.time.*
import kotlin.math.abs
import kotlin.test.*

class NucleoTest {
    private val z = ZoneId.of("America/Sao_Paulo"); private val la = -23.5505; private val lo = -46.6333
    private fun ms(s: String) = LocalDateTime.parse(s).atZone(z).toInstant().toEpochMilli()
    private fun dif(a: Double, b: Double) = abs((a - b + 540) % 360 - 180)
    @Test fun `ceu bate com o programa de astronomia`() { val pior = DoubleArray(8)
        javaClass.getResource("/ceu.csv")!!.readText().trim().lines().map { it.split(',').map(String::toDouble) }.forEach { x -> val t = x[0].toLong(); val s = Ceu.sol(t, x[1], x[2]); fun p(i: Int, v: Double) { pior[i] = maxOf(pior[i], v) }
            p(0, dif(Ceu.lonSol(t), x[3])); p(1, dif(Ceu.lua(t).first, x[4])); p(2, abs(s.altura - x[5])); if (abs(x[5]) < 75) p(3, dif(s.azimute, x[6])); p(4, abs(Ceu.iluminada(t) - x[7]))
            p(5, abs(Ceu.proxima(Fase.NOVA, t) - x[8]) / 60000); p(6, abs(Ceu.proxima(Fase.CHEIA, t) - x[9]) / 60000)
            val u = ZoneOffset.UTC; for ((k, f) in listOf<Pair<Int, (LocalDate) -> Long?>>(10 to { d -> Ceu.nascer(d, u, x[1], x[2]) }, 11 to { d -> Ceu.ocaso(d, u, x[1], x[2]) })) p(7, abs(f(Instant.ofEpochMilli(x[k].toLong()).atZone(u).toLocalDate())!! - x[k]) / 60000) }
        println("piores diferenças: sol %.3f°, lua %.3f°, altura %.3f°, azimute %.3f°, luz %.4f, nova %.1f min, cheia %.1f min, nascer/pôr %.1f min".format(*pior.toTypedArray()))
        assertTrue(pior[0] < .02 && pior[1] < .1 && pior[2] < .05 && pior[3] < .2 && pior[4] < .02 && pior[5] < 10 && pior[6] < 10 && pior[7] < 1) }
    @Test fun `ascendente fica no horizonte leste`() { for (h in 0..23) for (l in listOf(la, 40.0, -3.0)) { val t = ms("2000-05-10T00:00:00") + h * 3600_000L; val a = Ceu.ascendente(t, l, lo); val m = Ceu::class.java.getDeclaredMethod("posicao", *Array(5) { if (it == 2) Long::class.java else Double::class.java }).apply { isAccessible = true }
        val p = m.invoke(Ceu, a, 0.0, t, l, lo) as Posicao; assertTrue(abs(p.altura) < .01 && p.azimute in 30.0..150.0, "$h $l $p") } }
    @Test fun `horas planetarias comecam no planeta do dia`() { var d = LocalDate.of(2026, 12, 28); repeat(14) { val h = Ceu.horas(d, z, la, lo); assertEquals(24, h.size); assertEquals(Planeta.doDia(d.dayOfWeek), h[0].planeta); d = d.plusDays(1); assertEquals(h[23].fim / 60000, Ceu.horas(d, z, la, lo)[0].ini / 60000)
        assertEquals(Planeta.doDia(d.dayOfWeek), Planeta.entries[(h[23].planeta.ordinal + 1) % 7]) }; assertEquals(Planeta.SOL, Planeta.doDia(DayOfWeek.SUNDAY)); assertNotNull(Ceu.horaAgora(ms("2026-12-28T03:00:00"), z, la, lo)); assertEquals(emptyList(), Ceu.horas(LocalDate.of(2026, 6, 21), ZoneOffset.UTC, 80.0, 0.0)) }
    @Test fun `dias de ritual seguem a fonte`() { for (i in Intencao.entries) { val ds = Rituais.dias(i, LocalDate.of(2026, 12, 28), z, la, lo); assertEquals(3, ds.size); ds.forEach { assertTrue(it.planeta in i.planetas && Planeta.doDia(it.dia.dayOfWeek) == it.planeta && it.horas.isNotEmpty() && it.horas.all { h -> h.planeta == it.planeta }); val a = Ceu.angulo(it.dia.atTime(12, 0).atZone(z).toInstant().toEpochMilli()); assertTrue(a in 12.0..180.0) } }
        val c = Rituais.proximo(Ritual("x", 3, 0), LocalDate.of(2026, 12, 28), z)!!; assertEquals(LocalDate.of(2027, 1, 22), c); assertEquals(DayOfWeek.FRIDAY, Rituais.proximo(Ritual("x", 1, 5), LocalDate.of(2026, 12, 28), z)!!.dayOfWeek) }
    private val t = Turno(480, 720, 780, 1020, setOf(1, 2, 3, 4, 5), true)
    @Test fun `ponto do dia`() { val p = Ponto(); val d = LocalDate.of(2026, 12, 28); fun as_(h: String) = LocalDateTime.of(d, LocalTime.parse(h))
        fun s(h: String) = p.situacao(as_(h), t)
        assertEquals("Entrada", s("08:00").proximo); assertNull(s("08:00").previsao); p.bate(as_("08:10"), t, 1); assertEquals(1030, s("10:00").previsao); assertEquals(110, s("10:00").feito); p.bate(as_("08:10"), t, 2); assertEquals(1, p.batidas(d).size)
        p.bate(as_("12:00"), t, 3); assertEquals(780, s("12:30").volta); assertEquals(1030, s("12:30").previsao); p.bate(as_("13:15"), t, 4); assertEquals(1045, s("15:00").previsao); p.bate(as_("18:00"), t, 5); assertEquals(515, s("20:00").feito); assertEquals(35, p.saldo(d, t))
        p.poe(d, listOf(480, 720, 780, 1028), 6); assertEquals(0, p.saldo(d, t)); assertEquals(8, p.saldo(d, t.copy(tolera = false))); assertEquals(0, p.saldoMes(YearMonth.of(2026, 12), d, t)) }
    @Test fun `turno da noite`() { val n = Turno(1320, 120, 180, 420, setOf(1), true); assertEquals(480, n.jornada); val p = Ponto(); val d = LocalDate.of(2026, 12, 28); p.bate(d.atTime(22, 0), n, 1); p.bate(d.plusDays(1).atTime(2, 0), n, 2); p.bate(d.plusDays(1).atTime(3, 0), n, 3); p.bate(d.plusDays(1).atTime(7, 0), n, 4); assertEquals(4, p.batidas(d).size); assertEquals(0, p.saldo(d, n)); assertEquals(d.plusDays(1), p.dia(d.plusDays(1).atTime(22, 0), n).first) }
    @Test fun `juntar celular e relogio`() { val a = Ponto(); val b = Ponto(); val d = LocalDate.of(2026, 12, 28); a.poe(d, listOf(480), 10); b.poe(d, listOf(480, 720), 20); b.poe(d.plusDays(1), listOf(481), 5); assertTrue(a.junta(b)); assertFalse(a.junta(b)); assertEquals(2, a.batidas(d).size); assertFalse(b.junta(a)); assertEquals(a.dias(), b.dias()) }
    @Test fun `feriados e pagamento`() { assertEquals(LocalDate.of(2027, 3, 28), Feriados.pascoa(2027)); assertEquals(LocalDate.of(2026, 4, 3), Feriados.pascoa(2026).minusDays(2)); assertEquals("Ano-Novo", Feriados.proximo(LocalDate.of(2026, 12, 28)).second); assertEquals(LocalDate.of(2027, 1, 7), Feriados.quintoUtil(YearMonth.of(2027, 1))); assertEquals(LocalDate.of(2027, 1, 7), Feriados.pagamento(LocalDate.of(2026, 12, 28), 0)); assertEquals(LocalDate.of(2027, 2, 28), Feriados.pagamento(LocalDate.of(2027, 2, 1), 31)) }
    @Test fun `avisos na ordem`() { val c = Config(); val p = Ponto(); var t = ms("2026-12-28T06:00:00"); val l = ArrayList<String>(); repeat(5) { val a = Avisos.proximo(t, c, p, z)!!; l += a.titulo; t = a.quando }; assertEquals(listOf("Entrada às 08:00", "Hora do almoço", "Almoço acabando", "Hora de sair", "Entrada às 08:00"), l)
        p.poe(LocalDate.of(2026, 12, 28), listOf(490, 720, 800), 1); val a = Avisos.proximo(ms("2026-12-28T14:00:00"), c, p, z)!!; assertEquals(ms("2026-12-28T17:30:00"), a.quando); c.ferias = LocalDate.of(2026, 12, 28); assertTrue(Avisos.proximo(ms("2026-12-28T06:00:00"), c, p, z)!!.titulo.startsWith("Hoje é lua"))
        c.avisaTrabalho = false; c.avisaLua = false; assertNull(Avisos.proximo(t, c, p, z)); assertNull(Feriados.nome(LocalDate.of(2026, 12, 28))) }
    @Test fun `configuracao vai e volta`() { val c = Config(); assertFalse(c.temLocal); c.tipos = setOf(Tipo.CAFE); c.rituais = listOf(Ritual("Banho de ervas", 1, 5)); c.ferramentas = listOf(Ferramenta.PERTO, Ferramenta.LUA); c.lat = -8.06; c.ferias = LocalDate.of(2027, 2, 1); c.dias = setOf(6, 1); val d = Config(c.texto()); assertEquals(c.rituais, d.rituais); assertEquals(c.ferramentas, d.ferramentas); assertEquals(setOf(Tipo.CAFE), d.tipos); assertEquals(-8.06, d.lat); assertTrue(d.temLocal); assertEquals(c.ferias, d.ferias); assertEquals(setOf(1, 6), d.dias); c.tipos = emptySet(); assertEquals(emptySet(), Config(c.texto()).tipos) }
    @Test fun `lugares do mapa da Paulista`() { val a = -23.5613; val b = -46.6560; val (x, y) = Lugares.quadro(a, b); val i = System.nanoTime(); val q = Lugares.le(javaClass.getResource("/paulista.pbf")!!.readBytes(), x, y); println("lugares ${q.lugares.size}, ruas ${q.ruas.size}, ${(System.nanoTime() - i) / 1_000_000} ms")
        val m = Lugares.perto(listOf(q), a, b, 1500.0, setOf(Tipo.METRO)); println(m.joinToString { "${it.first.nome} ${Geo.distancia(it.second)} ${Geo.ponto(Geo.rumo(a, b, it.first.lat, it.first.lon))}" }); assertEquals("Trianon-Masp", m[0].first.nome); assertTrue(m[0].second < 400); assertEquals(m.size, m.map { it.first.nome.removePrefix("Estação ") }.distinct().size)
        assertTrue(Lugares.perto(listOf(q), a, b, 500.0, setOf(Tipo.COMER)).size > 20); assertTrue(q.ruas.all { r -> r.p.indices.all { k -> if (k % 2 == 0) abs(r.p[k] - a) < .04 else abs(r.p[k] - b) < .04 } }); assertTrue(Lugares.quadros(a, b, 1500.0).size in 2..9); assertEquals(x to y, Lugares.quadros(a, b, 1500.0)[0]) }
}
class RastroTest {
    @Test fun `so o codigo abre`() { val r = Rastro.novo(); val m = Marca(1798400000000, -23.550521, -46.633308, 12, 87, true); val f = r.fecha(m); assertEquals(m, Rastro(Rastro.bonito(r.codigo).lowercase()).abre(f)); assertNull(Rastro.novo().abre(f)); assertNotEquals(f, r.fecha(m)); assertEquals(64, r.leitura.length); assertTrue(java.util.Base64.getDecoder().decode(f).size in 29..400); assertFails { Rastro("ABC") }
        java.io.File("build/vetor.txt").writeText("${r.codigo}\n${r.leitura}\n$f\n${Rastro.novo().codigo}") }
    @Test fun `estilos do mapa sao json valido`() { for (m in 0..2) { val s = Estilo.json(m, true, 95.0, 20.0); org.json.JSONObject(s); java.io.File("build/estilo$m.json").writeText(s) } }
}
