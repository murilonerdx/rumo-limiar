package app.rumo

import java.time.*
import kotlin.math.*

/** Os corpos do mapa. A ordem é a mesma dos desenhos em Glifos. [chave] são palavras de uso comum na astrologia. */
enum class Astro(val nome: String, val chave: String, val planeta: Planeta? = null) {
    SOL("Sol", "identidade, vitalidade, propósito", Planeta.SOL), LUA("Lua", "emoção, memória, ritmo do dia", Planeta.LUA), MERCURIO("Mercúrio", "palavra, estudo, troca", Planeta.MERCURIO), VENUS("Vênus", "afeto, beleza, acordo", Planeta.VENUS), MARTE("Marte", "ação, corte, coragem", Planeta.MARTE), JUPITER("Júpiter", "expansão, fé, proteção", Planeta.JUPITER), SATURNO("Saturno", "limite, tempo, estrutura", Planeta.SATURNO),
    URANO("Urano", "ruptura, invenção"), NETUNO("Netuno", "sonho, névoa, entrega"), PLUTAO("Plutão", "poder, transformação"), NODO("Nodo Norte", "caminho, encontro com o novo");
    val classico get() = planeta != null
    companion object { val CLASSICOS = entries.filter { it.classico }; fun de(p: Planeta) = entries.first { it.planeta == p } }
}
/** As três formas de ler o céu. */
enum class Escola(val nome: String, val nota: String) {
    TRADICIONAL("Tradicional", "Sete planetas visíveis, zodíaco tropical, com dignidades. É a base dos livros antigos."),
    TROPICAL("Tropical", "O zodíaco das estações, o mais usado no Ocidente, com Urano, Netuno e Plutão."),
    SIDERAL("Sideral", "O zodíaco alinhado às estrelas, com o ajuste de Lahiri, usado na Índia. Fica cerca de 24° atrás do tropical.");
    val sideral get() = this == SIDERAL; val astros get() = if (this == TRADICIONAL) Astro.CLASSICOS else Astro.entries
}
enum class Aspecto(val nome: String, val grau: Double, val chave: String) { CONJUNCAO("Conjunção", 0.0, "junta e intensifica"), SEXTIL("Sextil", 60.0, "abre oportunidade"), QUADRATURA("Quadratura", 90.0, "tensão que pede ação"), TRIGONO("Trígono", 120.0, "flui com facilidade"), OPOSICAO("Oposição", 180.0, "dois lados frente a frente") }
data class Lugarceu(val astro: Astro, val lon: Double, val retro: Boolean, val casa: Int, val dignidade: String) { val signo get() = (lon / 30).toInt() % 12; val grau get() = lon % 30
    fun posicao() = "${grau.toInt()}°${"%02d".format((grau * 60).toInt() % 60)}' ${Ceu.SIGNOS[signo]}" }
data class Contato(val a: Astro, val b: Astro, val tipo: Aspecto, val orbe: Double, val chegando: Boolean)
data class Encontro(val astro: Astro, val tipo: Aspecto, val quando: Long)
data class Mapa24(val quando: Long, val escola: Escola, val asc: Double, val meio: Double, val astros: List<Lugarceu>, val contatos: List<Contato>)

/**
 * Posições dos planetas pelos elementos orbitais aproximados do JPL (E. M. Standish, 1800 a 2050), sem internet.
 * Casas por signo inteiro: o signo do ascendente é a casa 1.
 */
object Astros {
    // a, e, inclinação, longitude média, periélio, nodo; na linha seguinte, a variação por século.
    private val E = mapOf(
        Astro.MERCURIO to doubleArrayOf(0.38709927, 0.20563593, 7.00497902, 252.25032350, 77.45779628, 48.33076593, 0.00000037, 0.00001906, -0.00594749, 149472.67411175, 0.16047689, -0.12534081),
        Astro.VENUS to doubleArrayOf(0.72333566, 0.00677672, 3.39467605, 181.97909950, 131.60246718, 76.67984255, 0.00000390, -0.00004107, -0.00078890, 58517.81538729, 0.00268329, -0.27769418),
        Astro.SOL to doubleArrayOf(1.00000261, 0.01671123, -0.00001531, 100.46457166, 102.93768193, 0.0, 0.00000562, -0.00004392, -0.01294668, 35999.37244981, 0.32327364, 0.0),
        Astro.MARTE to doubleArrayOf(1.52371034, 0.09339410, 1.84969142, -4.55343205, -23.94362959, 49.55953891, 0.00001847, 0.00007882, -0.00813131, 19140.30268499, 0.44441088, -0.29257343),
        Astro.JUPITER to doubleArrayOf(5.20288700, 0.04838624, 1.30439695, 34.39644051, 14.72847983, 100.47390909, -0.00011607, -0.00013253, -0.00183714, 3034.74612775, 0.21252668, 0.20469106),
        Astro.SATURNO to doubleArrayOf(9.53667594, 0.05386179, 2.48599187, 49.95424423, 92.59887831, 113.66242448, -0.00125060, -0.00050991, 0.00193609, 1222.49362201, -0.41897216, -0.28867794),
        Astro.URANO to doubleArrayOf(19.18916464, 0.04725744, 0.77263783, 313.23810451, 170.95427630, 74.01692503, -0.00196176, -0.00004397, -0.00242939, 428.48202785, 0.40805281, 0.04240589),
        Astro.NETUNO to doubleArrayOf(30.06992276, 0.00859048, 1.77004347, -55.12002969, 44.96476227, 131.78422574, 0.00026291, 0.00005105, 0.00035372, 218.45945325, -0.32241464, -0.00508664),
        Astro.PLUTAO to doubleArrayOf(39.48211675, 0.24882730, 17.14001206, 238.92903833, 224.06891629, 110.30393684, -0.00031596, 0.00005170, 0.00004818, 145.20780515, -0.04062942, -0.01183482))
    private fun rad(x: Double) = x * PI / 180
    private fun volta(x: Double) = Ceu.volta(x)
    private fun dif(a: Double, b: Double) = (a - b + 540) % 360 - 180
    private fun orbita(a: Astro, t: Double): DoubleArray { val e = E.getValue(a); fun x(i: Int) = e[i] + e[i + 6] * t
        val ex = x(1); val m = rad(volta(x(3) - x(4))); var u = m + ex * sin(m); repeat(6) { u -= (u - ex * sin(u) - m) / (1 - ex * cos(u)) }
        val p = x(0) * (cos(u) - ex); val q = x(0) * sqrt(1 - ex * ex) * sin(u); val w = rad(x(4) - x(5)); val o = rad(x(5)); val i = rad(x(2)); val c = cos(w) * p - sin(w) * q; val s = sin(w) * p + cos(w) * q
        return doubleArrayOf(cos(o) * c - sin(o) * cos(i) * s, sin(o) * c + cos(o) * cos(i) * s, sin(i) * s) }
    /** Longitude tropical aparente, vista da Terra. */
    fun lon(a: Astro, ms: Long) = corpo(a, ms).first
    /** Altura e direção no céu do lugar, para apontar com o relógio. */
    fun posicao(a: Astro, ms: Long, lat: Double, lon: Double) = corpo(a, ms).let { Ceu.posicao(it.first, it.second, ms, lat, lon) }
    private fun corpo(a: Astro, ms: Long): Pair<Double, Double> { val t = Ceu.seculos(ms); return when (a) { Astro.SOL -> Ceu.lonSol(ms) to 0.0; Astro.LUA -> Ceu.lua(ms); Astro.NODO -> volta(125.04452 - 1934.136261 * t) to 0.0
        else -> { var atraso = 0.0; var g = DoubleArray(3); repeat(2) { val q = t - atraso / 36525; val p = orbita(a, q); val o = orbita(Astro.SOL, q); g = DoubleArray(3) { p[it] - o[it] }; atraso = sqrt(g.sumOf { it * it }) * 0.0057755 }
            volta(atan2(g[1], g[0]) * 180 / PI + 1.396971 * t + 0.0003086 * t * t - 0.00478 * sin(rad(125.04 - 1934.136 * t))) to atan2(g[2], hypot(g[0], g[1])) * 180 / PI } } }
    /** Diferença entre os zodíacos tropical e sideral, por Lahiri. */
    fun ayanamsa(ms: Long): Double { val t = Ceu.seculos(ms); return 23.85306 + 1.396971 * t + 0.0003086 * t * t }
    fun lon(a: Astro, ms: Long, e: Escola) = if (e.sideral) volta(lon(a, ms) - ayanamsa(ms)) else lon(a, ms)
    /** Graus por dia. Negativo quando o planeta parece andar para trás. */
    fun passo(a: Astro, ms: Long) = dif(lon(a, ms + 21_600_000), lon(a, ms - 21_600_000)) * 2
    fun retro(a: Astro, ms: Long) = a.ordinal in 2..9 && passo(a, ms) < 0

    // Dignidades essenciais: regente e exaltação de cada signo, de Áries a Peixes.
    private val REGE = listOf(Astro.MARTE, Astro.VENUS, Astro.MERCURIO, Astro.LUA, Astro.SOL, Astro.MERCURIO, Astro.VENUS, Astro.MARTE, Astro.JUPITER, Astro.SATURNO, Astro.SATURNO, Astro.JUPITER)
    private val EXALTA = mapOf(0 to Astro.SOL, 1 to Astro.LUA, 3 to Astro.JUPITER, 5 to Astro.MERCURIO, 6 to Astro.SATURNO, 9 to Astro.MARTE, 11 to Astro.VENUS)
    fun regente(signo: Int) = REGE[signo]
    fun dignidade(a: Astro, signo: Int): String = when { !a.classico -> ""; REGE[signo] == a -> "domicílio"; EXALTA[signo] == a -> "exaltação"; REGE[(signo + 6) % 12] == a -> "exílio"; EXALTA[(signo + 6) % 12] == a -> "queda"; else -> "" }
    /** Perto demais do Sol: até 17 minutos de arco é "no coração do Sol", até 8,5 graus é combusto. */
    fun comSol(a: Astro, ms: Long): String { if (a.ordinal !in 1..6) return ""; val d = abs(dif(lon(a, ms), Ceu.lonSol(ms))); return if (d < 17 / 60.0) "no coração do Sol" else if (d < 8.5) "combusto" else "" }

    fun mapa(ms: Long, lat: Double, lon: Double, e: Escola): Mapa24 { val aj = if (e.sideral) ayanamsa(ms) else 0.0; val asc = volta(Ceu.ascendente(ms, lat, lon) - aj); val s0 = (asc / 30).toInt()
        val l = e.astros.map { a -> val x = lon(a, ms, e); val s = (x / 30).toInt() % 12; Lugarceu(a, x, retro(a, ms), (s - s0 + 12) % 12 + 1, dignidade(a, s)) }
        val c = ArrayList<Contato>(); for (i in l.indices) for (j in i + 1 until l.size) { val a = l[i].astro; val b = l[j].astro; if (b == Astro.NODO) continue; val d = abs(dif(l[i].lon, l[j].lon)); val limite = if (a == Astro.SOL || a == Astro.LUA) 6.0 else 4.0
            Aspecto.entries.firstOrNull { abs(d - it.grau) <= limite }?.let { t -> val depois = abs(abs(dif(lon(a, ms + 3_600_000), lon(b, ms + 3_600_000))) - t.grau); val o = abs(d - t.grau); c += Contato(a, b, t, o, depois < o) } }
        return Mapa24(ms, e, asc, volta(Ceu.meioDoCeu(ms, lon) - aj), l, c.sortedBy { it.orbe }) }

    fun trocaSigno(ms: Long, e: Escola): Long { val f = { t: Long -> lon(Astro.LUA, t, e) }; return Ceu.quando(ms, ((f(ms) / 30).toInt() + 1) % 12 * 30.0, 7_200_000, f) }
    /** Aspectos exatos que a Lua ainda faz com os planetas visíveis antes de sair do signo. Lista vazia: Lua fora de curso. */
    fun encontros(ms: Long, e: Escola): List<Encontro> { val fim = trocaSigno(ms, e); val r = ArrayList<Encontro>(); for (a in Astro.CLASSICOS) { if (a == Astro.LUA) continue; val f = { t: Long -> volta(lon(Astro.LUA, t) - lon(a, t)) }
            val falta = fim - ms; val passos = (falta / 14_400_000 + 1).toInt(); val v = DoubleArray(passos + 1) { f(ms + falta * it / passos) }
            for (g in listOf(0, 60, 90, 120, 180, 240, 270, 300)) for (i in 0 until passos) { val x = dif(v[i], g.toDouble()); val y = dif(v[i + 1], g.toDouble()); if (x < 0 && y >= 0 && y - x < 90) { r += Encontro(a, Aspecto.entries.first { it.grau == minOf(g, 360 - g).toDouble() }, Ceu.quando(ms + falta * i / passos, g.toDouble(), falta / passos + 1, f)) } } }
        return r.filter { it.quando <= fim }.sortedBy { it.quando } }
}

/** Mansões da Lua: 28 partes iguais do zodíaco, com o que cada uma favorece e atrapalha segundo Agrippa. */
data class Mansao(val numero: Int, val nome: String, val imagem: String, val favorece: String, val atrapalha: String)
data class Correspondencia(val planeta: Planeta, val favorece: String, val cor: String, val metal: String, val pedras: String, val plantas: String, val aroma: String)
object Magia {
    const val FONTE_MANSOES = "Fonte: Agrippa, Filosofia Oculta, livro II, cap. 33."
    const val FONTE = "Fontes: A Chave de Salomão, ed. Mathers, livro I, cap. 2 e 18 (usos e cores); Agrippa, Filosofia Oculta, livro I, cap. 23 a 29 e 44 (metais, pedras, plantas e aromas)."
    private fun m(n: Int, a: String, i: String, f: String, x: String) = Mansao(n, a, i, f, x)
    val MANSOES = listOf(
        m(1, "Al-Sharatan", "chifres de Áries", "viagens", "harmonia: traz discórdia"), m(2, "Al-Butain", "ventre de Áries", "achar tesouros", "liberdade: retém cativos"), m(3, "Al-Thurayya", "as Plêiades", "navegação, caça e alquimia", ""), m(4, "Al-Dabaran", "olho do Touro", "", "obras, fontes e minas; traz discórdia"),
        m(5, "Al-Haqa", "cabeça do caçador", "volta de viagem, estudo, construções, saúde e boa vontade", ""), m(6, "Al-Hana", "pequena estrela de grande luz", "caça e cerco", "colheitas e trabalho do médico"), m(7, "Al-Dhira", "braço de Gêmeos", "ganho, amizade e amor", "cargos de autoridade"),
        m(8, "Al-Nathra", "a nebulosa", "amor, amizade e companhia de viagem", "cativos"), m(9, "Al-Tarf", "olho do Leão", "", "colheitas e viagens; traz discórdia"), m(10, "Al-Jabha", "testa do Leão", "construções, amor, boa vontade e ajuda contra inimigos", ""), m(11, "Al-Zubra", "juba do Leão", "viagens, comércio e libertação", ""), m(12, "Al-Sarfa", "cauda do Leão", "colheitas, plantio e melhora de companheiros", "navegação"),
        m(13, "Al-Awwa", "asas de Virgem", "boa vontade, ganho, viagens, colheitas e liberdade", ""), m(14, "Al-Simak", "espiga de Virgem", "amor no casamento, cura e navegação", "viagens por terra"), m(15, "Al-Ghafr", "a coberta", "achar tesouros e cavar poços", "viagens; ajuda separação e discórdia"), m(16, "Al-Zubana", "chifres do Escorpião", "libertação de cativos", "viagens, casamento, colheitas e comércio"),
        m(17, "Al-Iklil", "coroa do Escorpião", "melhorar a sorte, amor durável, construções e navegação", ""), m(18, "Al-Qalb", "coração do Escorpião", "libertar cativos e construções", "harmonia: traz discórdia e conspiração"), m(19, "Al-Shaula", "cauda do Escorpião", "cercos e expulsar", "navegação e cativos"), m(20, "Al-Naaim", "a viga", "domar animais e atrair alguém a um lugar", "bens de sociedades"), m(21, "Al-Balda", "o deserto", "colheitas, ganho, construções e viajantes", "casamento: traz separação"),
        m(22, "Sad al-Dhabih", "o pastor", "fuga, libertação e cura", ""), m(23, "Sad Bula", "o que engole", "liberdade e saúde dos doentes", "casamento: traz separação"), m(24, "Sad al-Suud", "estrela da fortuna", "boa vontade entre casados e vitória", "exercício do governo"), m(25, "Sad al-Akhbiya", "a que se abre", "construções e mensagens rápidas", "casamento; ajuda cerco e vingança"), m(26, "Al-Fargh al-Muqaddam", "o primeiro jorro", "união, amor e saúde de cativos", "construções"), m(27, "Al-Fargh al-Muakhkhar", "o segundo jorro", "colheitas, renda, ganho e cura", "construções e navegação"), m(28, "Al-Risha", "os Peixes", "colheitas, comércio, viagem segura e alegria do casal", "guarda de tesouros"))
    /** Nomes das 27 nakshatras e o planeta que rege cada uma. K é Ketu e R é Rahu, os nodos da Lua. */
    val NAKSHATRAS = listOf("Ashwini", "Bharani", "Krittika", "Rohini", "Mrigashira", "Ardra", "Punarvasu", "Pushya", "Ashlesha", "Magha", "Purva Phalguni", "Uttara Phalguni", "Hasta", "Chitra", "Swati", "Vishakha", "Anuradha", "Jyeshtha", "Mula", "Purva Ashadha", "Uttara Ashadha", "Shravana", "Dhanishta", "Shatabhisha", "Purva Bhadrapada", "Uttara Bhadrapada", "Revati")
    private val DASHA = listOf("Ketu", "Vênus", "Sol", "Lua", "Marte", "Rahu", "Júpiter", "Saturno", "Mercúrio")
    fun nakshatra(ms: Long): Pair<String, String> { val i = (Astros.lon(Astro.LUA, ms, Escola.SIDERAL) / (360 / 27.0)).toInt().coerceAtMost(26); return NAKSHATRAS[i] to DASHA[i % 9] }
    private const val PARTE = 360 / 28.0
    fun mansao(ms: Long, e: Escola) = MANSOES[(Astros.lon(Astro.LUA, ms, e) / PARTE).toInt().coerceAtMost(27)]
    fun trocaMansao(ms: Long, e: Escola): Long = Ceu.quando(ms, (mansao(ms, e).numero % 28) * PARTE, 7_200_000) { Astros.lon(Astro.LUA, it, e) }

    val PLANETAS = listOf(
        Correspondencia(Planeta.SATURNO, "limites, encerramentos, contato com ancestrais", "preto", "chumbo", "ônix, safira, jaspe marrom", "cipreste, pinheiro", "raízes perfumadas"), Correspondencia(Planeta.JUPITER, "honra, riqueza, amizade, saúde", "azul-celeste", "estanho", "safira, esmeralda, jaspe verde", "manjericão, hortelã, violeta, carvalho", "noz-moscada, cravo"),
        Correspondencia(Planeta.MARTE, "coragem, disputa, vencer inimigos", "vermelho", "ferro", "ametista, jaspe, hematita", "alho, urtiga, mostarda", "sândalo, cipreste"), Correspondencia(Planeta.SOL, "ganho, fortuna, amizade, desfazer hostilidade", "dourado ou amarelo", "ouro", "crisólita, jacinto, heliotrópio", "louro, canela, açafrão, manjerona", "olíbano, benjoim, mástique"),
        Correspondencia(Planeta.VENUS, "amor, amizade, bondade, viagens", "verde", "cobre", "esmeralda, cornalina, coral, lápis-lazúli", "rosa, tomilho, violeta, verbena", "rosas, violetas, açafrão"), Correspondencia(Planeta.MERCURIO, "eloquência, estudo, negócios, adivinhação", "cores misturadas", "mercúrio (só como símbolo: é tóxico)", "ágata, topázio, esmeralda", "aveleira, manjerona, salsa", "canela, macis, casca de cidra"),
        Correspondencia(Planeta.LUA, "viagens, mensagens, reconciliação, sonhos", "prata", "prata", "cristal, pérola, selenita, berilo", "alecrim, hissopo, oliveira", "folhas de murta e louro"))
    fun de(p: Planeta) = PLANETAS.first { it.planeta == p }

    /** Palavras-chave de uso comum para a Lua em cada signo. */
    val LUA_EM = listOf("impulso, começo, pressa", "calma, corpo, prazer, constância", "conversa, curiosidade, troca", "acolhimento, casa, memória", "expressão, orgulho, brilho", "ordem, cuidado, detalhe", "acordo, beleza, diplomacia", "profundidade, segredo, intensidade", "expansão, fé, aventura", "disciplina, meta, reserva", "liberdade, grupo, ideias novas", "sonho, compaixão, entrega")
    /** O que a Chave de Salomão indica para a Lua em cada elemento: fogo, terra, ar, água. */
    val LUA_ELEMENTO = listOf("amor, graça e invisibilidade", "trabalhos próprios da Lua e recuperar o que foi roubado", "trabalhos fora do comum", "discórdia e destruição, segundo o livro")
    fun doPlaneta(p: Planeta) = when (p) { Planeta.LUA -> "da Lua"; Planeta.SOL -> "do Sol"; else -> "de ${p.nome}" }
    fun pelo(a: Astro) = when (a) { Astro.LUA -> "pela Lua"; Astro.SOL -> "pelo Sol"; else -> "por ${a.nome}" }
    /** Planeta do dia pela regra antiga: o dia começa no nascer do sol, não à meia-noite. */
    fun planetaDoDia(ms: Long, z: ZoneId, lat: Double, lon: Double): Planeta { val d = Instant.ofEpochMilli(ms).atZone(z).toLocalDate(); val n = Ceu.nascer(d, z, lat, lon); return Planeta.doDia((if (n != null && ms < n) d.minusDays(1) else d).dayOfWeek) }
}
