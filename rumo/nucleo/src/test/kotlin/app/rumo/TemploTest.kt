package app.rumo

import java.time.*
import kotlin.math.abs
import kotlin.test.*

class TemploTest {
    private val z = ZoneId.of("America/Sao_Paulo"); private val lat = -23.55; private val lon = -46.63; private val agora = LocalDateTime.of(2026, 12, 28, 10, 0).atZone(z).toInstant().toEpochMilli()
    @Test fun `78 cartas com leitura completa`() { assertEquals(78, Taro.LEITURAS.size); assertEquals(78, Taro.LEITURAS.map { it.cena }.toSet().size); Taro.LEITURAS.forEach { for (s in listOf(it.cena, it.direita, it.invertida)) assertTrue(s.length > 5 && s.endsWith("."), s) }
        fun acha(n: String) = Taro.LEITURAS[Oraculo.CARTAS.indexOfFirst { it.nome == n }]
        assertTrue("espada" in acha("Ás de Espadas").cena); assertTrue("pentáculo" in acha("Ás de Ouros").cena); assertTrue("coelho" in acha("Rainha de Ouros").cena); assertTrue("gato" in acha("Rainha de Paus").cena); assertTrue("Nove espadas" in acha("Nove de Espadas").cena) }
    @Test fun `decanatos da golden dawn`() { fun c(g: Int) = Oraculo.CARTAS[Taro.doDecanato(g / 10)].nome to Taro.regente(g / 10)
        // Áries, Touro, Gêmeos, Câncer, Leão e Peixes, como no Livro T.
        assertEquals("Dois de Paus" to Astro.MARTE, c(0)); assertEquals("Quatro de Paus" to Astro.VENUS, c(20)); assertEquals("Cinco de Ouros" to Astro.MERCURIO, c(30)); assertEquals("Oito de Espadas" to Astro.JUPITER, c(60)); assertEquals("Dois de Copas" to Astro.VENUS, c(90)); assertEquals("Cinco de Paus" to Astro.SATURNO, c(120)); assertEquals("Dez de Copas" to Astro.MARTE, c(350))
        assertEquals(36, (0..35).map { Taro.doDecanato(it) }.toSet().size); assertEquals(Astro.MERCURIO, Taro.astro(1)); assertEquals(Astro.SATURNO, Taro.astro(21)); assertEquals(4, Taro.signo(8)); assertEquals("ar", Taro.elemento(0)); assertEquals("terra", Taro.elemento(77)) }
    @Test fun `72 anjos e 72 daemons`() { for (l in listOf(Entidades.ANJOS, Entidades.DAEMONS)) { assertEquals(72, l.size); l.forEach { assertTrue(it.nome.isNotEmpty() && it.serve.isNotEmpty()); assertTrue(it.planetas.isNotEmpty(), it.nome); assertSame(it, Entidades.acha(it.id)) } }; assertEquals(72, Entidades.DAEMONS.map { it.nome }.toSet().size); assertEquals("Mumiah", Entidades.ANJOS[71].nome); assertEquals("Andromalius", Entidades.DAEMONS[71].nome)
        assertEquals(listOf(Astro.SOL), Entidades.DAEMONS[8].planetas); assertEquals("25° a 30° de Peixes", Entidades.ANJOS[71].arco); assertNull(Entidades.acha("")); assertNull(Entidades.acha("a73")) }
    @Test fun `quem nasce agora bate com o ascendente`() { for (e in Escola.entries) for (i in 0..47) { val t = agora + i * 1_800_000L; val m = Astros.mapa(t, lat, lon, e); val a = Entidades.anjoNascente(t, lat, lon, e); assertTrue(Ceu.volta(m.asc - a.ini) < 5); assertTrue(Entidades.ceu(a, t, z, lat, lon, e).nascendo); val d = Entidades.daemonNascente(t, lat, lon, e); assertTrue(Ceu.volta(m.asc - d.ini) < 10); assertEquals(Ceu.sol(t, lat, lon).altura < -0.833, d.noite) } }
    @Test fun `nasce uma vez por dia e o sol passa uma vez por ano`() { for (x in Entidades.ANJOS + Entidades.DAEMONS) { val c = Entidades.ceu(x, agora, z, lat, lon, Escola.TRADICIONAL); val n = c.nasce!!; assertTrue(n - agora in 0..86_400_000L, x.nome); assertTrue(abs((Ceu.ascendente(n, lat, lon) - x.ini + 540) % 360 - 180) < .1); val dias = java.time.temporal.ChronoUnit.DAYS.between(c.solDe, c.solAte); assertTrue(dias in (if (x.anjo) 4..6 else 9..12), "${x.nome} $dias") }
        val v = Entidades.ceu(Entidades.ANJOS[0], agora, z, lat, lon, Escola.TRADICIONAL); assertEquals(LocalDate.of(2027, 3, 20), v.solDe); assertNull(Entidades.ceu(Entidades.ANJOS[0], agora, z, 70.0, lon, Escola.TRADICIONAL).nasce) }
}
