package app.rumo

import java.time.*
import kotlin.test.*

class InglesTest {
    private fun <T> en(f: () -> T): T { System.setProperty("rumo.idioma", "en"); try { return f() } finally { System.setProperty("rumo.idioma", "pt") } }
    private val pt = Regex("[ãõçáéíóúâêôà]")
    private fun limpo(s: String) { assertTrue(s.isNotBlank()); assertFalse(pt.containsMatchIn(s), s) }
    @Test fun `troca de idioma sem reiniciar`() { assertEquals("Sol", Astro.SOL.nome); assertEquals("Sun", en { Astro.SOL.nome }); assertEquals("Áries", Ceu.SIGNOS[0]); assertEquals("Aries", en { Ceu.SIGNOS[0] }); assertEquals("O Louco", Oraculo.CARTAS[0].nome); assertEquals("The Fool", en { Oraculo.CARTAS[0].nome }); assertEquals("5/01", dm(5, 1)); assertEquals("Jan 5", en { dm(5, 1) }) }
    @Test fun `78 cartas e runas`() = en { assertEquals(78, Oraculo.CARTAS.map { it.nome }.toSet().size); assertEquals("Seven of Cups", Oraculo.CARTAS[42].nome); Oraculo.CARTAS.forEach { limpo(it.nome); limpo(it.chave) }; assertEquals(78, Taro.LEITURAS.size); Taro.LEITURAS.forEach { limpo(it.cena); limpo(it.direita); limpo(it.invertida) }; for (i in 0..77) limpo(Taro.chaveInversa(i)); assertEquals(24, Oraculo.RUNAS.size); Oraculo.RUNAS.forEach { limpo(it.chave) } }
    @Test fun `144 entidades com posto`() { val p = (Entidades.ANJOS + Entidades.DAEMONS).map { it.nome to it.planetas }; en { val l = Entidades.ANJOS + Entidades.DAEMONS; assertEquals(144, l.size); assertEquals(p, l.map { it.nome to it.planetas }); l.forEach { limpo(it.titulo); limpo(it.serve) } } }
    @Test fun `ceu e eclipses`() = en { assertEquals(28, Magia.MANSOES.size); assertEquals(Eclipses.TODOS.size, Eclipses.TODOS.map { limpo(it.nome); it }.size); Escola.entries.forEach { limpo(it.nota) }; Intencao.entries.forEach { limpo(it.nome) }; Ferramenta.entries.forEach { limpo(it.nome) }; Tipo.entries.forEach { limpo(it.um.replace("é", "e")) } }
}
