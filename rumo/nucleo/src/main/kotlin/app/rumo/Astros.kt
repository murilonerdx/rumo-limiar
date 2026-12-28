package app.rumo

import java.time.*
import kotlin.math.*

/** Os corpos do mapa. A ordem é a mesma dos desenhos em Glifos. [chave] são palavras de uso comum na astrologia. */
enum class Astro(private val nomeT: Nome, private val chaveT: Nome, val planeta: Planeta? = null) {
    SOL(Nome("Sol", "Sun"), Nome("identidade, vitalidade, propósito", "identity, vitality, purpose"), Planeta.SOL), LUA(Nome("Lua", "Moon"), Nome("emoção, memória, ritmo do dia", "emotion, memory, the rhythm of the day"), Planeta.LUA), MERCURIO(Nome("Mercúrio", "Mercury"), Nome("palavra, estudo, troca", "words, study, exchange"), Planeta.MERCURIO), VENUS(Nome("Vênus", "Venus"), Nome("afeto, beleza, acordo", "affection, beauty, agreement"), Planeta.VENUS), MARTE(Nome("Marte", "Mars"), Nome("ação, corte, coragem", "action, cutting, courage"), Planeta.MARTE), JUPITER(Nome("Júpiter", "Jupiter"), Nome("expansão, fé, proteção", "expansion, faith, protection"), Planeta.JUPITER), SATURNO(Nome("Saturno", "Saturn"), Nome("limite, tempo, estrutura", "limits, time, structure"), Planeta.SATURNO),
    URANO(Nome("Urano", "Uranus"), Nome("ruptura, invenção", "rupture, invention")), NETUNO(Nome("Netuno", "Neptune"), Nome("sonho, névoa, entrega", "dream, mist, surrender")), PLUTAO(Nome("Plutão", "Pluto"), Nome("poder, transformação", "power, transformation")), NODO(Nome("Nodo Norte", "North Node"), Nome("caminho, encontro com o novo", "path, meeting the new")); val nome get() = nomeT.v; val chave get() = chaveT.v;
    val classico get() = planeta != null
    companion object { val CLASSICOS = entries.filter { it.classico }; fun de(p: Planeta) = entries.first { it.planeta == p } }
}
/** As três formas de ler o céu. */
enum class Escola(private val nomeT: Nome, private val notaT: Nome) {
    TRADICIONAL(Nome("Tradicional", "Traditional"), Nome("Sete planetas visíveis, zodíaco tropical, com dignidades. É a base dos livros antigos.", "Seven visible planets, tropical zodiac, with dignities. The basis of the old books.")),
    TROPICAL(Nome("Tropical", "Tropical"), Nome("O zodíaco das estações, o mais usado no Ocidente, com Urano, Netuno e Plutão.", "The zodiac of the seasons, the most used in the West, with Uranus, Neptune and Pluto.")),
    SIDERAL(Nome("Sideral", "Sidereal"), Nome("O zodíaco alinhado às estrelas, com o ajuste de Lahiri, usado na Índia. Fica cerca de 24° atrás do tropical.", "The zodiac aligned with the stars, with the Lahiri adjustment, used in India. About 24° behind the tropical one.")); val nome get() = nomeT.v; val nota get() = notaT.v;
    val sideral get() = this == SIDERAL; val astros get() = if (this == TRADICIONAL) Astro.CLASSICOS else Astro.entries
}
enum class Aspecto(private val nomeT: Nome, val grau: Double, private val chaveT: Nome) { CONJUNCAO(Nome("Conjunção", "Conjunction"), 0.0, Nome("junta e intensifica", "joins and intensifies")), SEXTIL(Nome("Sextil", "Sextile"), 60.0, Nome("abre oportunidade", "opens an opportunity")), QUADRATURA(Nome("Quadratura", "Square"), 90.0, Nome("tensão que pede ação", "tension that calls for action")), TRIGONO(Nome("Trígono", "Trine"), 120.0, Nome("flui com facilidade", "flows with ease")), OPOSICAO(Nome("Oposição", "Opposition"), 180.0, Nome("dois lados frente a frente", "two sides face to face")); val nome get() = nomeT.v; val chave get() = chaveT.v }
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
    fun dignidade(a: Astro, signo: Int): String = when { !a.classico -> ""; REGE[signo] == a -> tr("domicílio", "domicile"); EXALTA[signo] == a -> tr("exaltação", "exaltation"); REGE[(signo + 6) % 12] == a -> tr("exílio", "detriment"); EXALTA[(signo + 6) % 12] == a -> tr("queda", "fall"); else -> "" }
    /** Perto demais do Sol: até 17 minutos de arco é "no coração do Sol", até 8,5 graus é combusto. */
    fun comSol(a: Astro, ms: Long): String { if (a.ordinal !in 1..6) return ""; val d = abs(dif(lon(a, ms), Ceu.lonSol(ms))); return if (d < 17 / 60.0) tr("no coração do Sol", "in the heart of the Sun") else if (d < 8.5) tr("combusto", "combust") else "" }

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
    val FONTE_MANSOES get() = tr("Fonte: Agrippa, Filosofia Oculta, livro II, cap. 33.", "Source: Agrippa, Occult Philosophy, book II, ch. 33.")
    val FONTE get() = tr("Fontes: A Chave de Salomão, ed. Mathers, livro I, cap. 2 e 18 (usos e cores); Agrippa, Filosofia Oculta, livro I, cap. 23 a 29 e 44 (metais, pedras, plantas e aromas).", "Sources: The Key of Solomon, ed. Mathers, book I, ch. 2 and 18 (uses and colors); Agrippa, Occult Philosophy, book I, ch. 23 to 29 and 44 (metals, stones, plants and scents).")
    private fun m(n: Int, a: String, i: String, f: String, x: String) = Mansao(n, a, i, f, x)
    val MANSOES by PorIdioma { listOf(
        m(1, "Al-Sharatan", tr("chifres de Áries", "horns of Aries"), tr("viagens", "travel"), tr("harmonia: traz discórdia", "harmony: brings discord")), m(2, "Al-Butain", tr("ventre de Áries", "belly of Aries"), tr("achar tesouros", "finding treasure"), tr("liberdade: retém cativos", "freedom: holds captives")), m(3, "Al-Thurayya", tr("as Plêiades", "the Pleiades"), tr("navegação, caça e alquimia", "sailing, hunting and alchemy"), ""), m(4, "Al-Dabaran", tr("olho do Touro", "eye of Taurus"), "", tr("obras, fontes e minas; traz discórdia", "works, springs and mines; brings discord")),
        m(5, "Al-Haqa", tr("cabeça do caçador", "head of the hunter"), tr("volta de viagem, estudo, construções, saúde e boa vontade", "return from travel, study, buildings, health and goodwill"), ""), m(6, "Al-Hana", tr("pequena estrela de grande luz", "small star of great light"), tr("caça e cerco", "hunting and siege"), tr("colheitas e trabalho do médico", "harvests and the physician's work")), m(7, "Al-Dhira", tr("braço de Gêmeos", "arm of Gemini"), tr("ganho, amizade e amor", "gain, friendship and love"), tr("cargos de autoridade", "positions of authority")),
        m(8, "Al-Nathra", tr("a nebulosa", "the nebula"), tr("amor, amizade e companhia de viagem", "love, friendship and travel company"), tr("cativos", "captives")), m(9, "Al-Tarf", tr("olho do Leão", "eye of Leo"), "", tr("colheitas e viagens; traz discórdia", "harvests and travel; brings discord")), m(10, "Al-Jabha", tr("testa do Leão", "forehead of Leo"), tr("construções, amor, boa vontade e ajuda contra inimigos", "buildings, love, goodwill and help against enemies"), ""), m(11, "Al-Zubra", tr("juba do Leão", "mane of Leo"), tr("viagens, comércio e libertação", "travel, trade and release"), ""), m(12, "Al-Sarfa", tr("cauda do Leão", "tail of Leo"), tr("colheitas, plantio e melhora de companheiros", "harvests, planting and improving companions"), tr("navegação", "sailing")),
        m(13, "Al-Awwa", tr("asas de Virgem", "wings of Virgo"), tr("boa vontade, ganho, viagens, colheitas e liberdade", "goodwill, gain, travel, harvests and freedom"), ""), m(14, "Al-Simak", tr("espiga de Virgem", "spike of Virgo"), tr("amor no casamento, cura e navegação", "love in marriage, healing and sailing"), tr("viagens por terra", "travel by land")), m(15, "Al-Ghafr", tr("a coberta", "the covering"), tr("achar tesouros e cavar poços", "finding treasure and digging wells"), tr("viagens; ajuda separação e discórdia", "travel; helps separation and discord")), m(16, "Al-Zubana", tr("chifres do Escorpião", "horns of Scorpio"), tr("libertação de cativos", "release of captives"), tr("viagens, casamento, colheitas e comércio", "travel, marriage, harvests and trade")),
        m(17, "Al-Iklil", tr("coroa do Escorpião", "crown of Scorpio"), tr("melhorar a sorte, amor durável, construções e navegação", "improving luck, lasting love, buildings and sailing"), ""), m(18, "Al-Qalb", tr("coração do Escorpião", "heart of Scorpio"), tr("libertar cativos e construções", "freeing captives and buildings"), tr("harmonia: traz discórdia e conspiração", "harmony: brings discord and conspiracy")), m(19, "Al-Shaula", tr("cauda do Escorpião", "tail of Scorpio"), tr("cercos e expulsar", "sieges and driving out"), tr("navegação e cativos", "sailing and captives")), m(20, "Al-Naaim", tr("a viga", "the beam"), tr("domar animais e atrair alguém a um lugar", "taming animals and drawing someone to a place"), tr("bens de sociedades", "the goods of partnerships")), m(21, "Al-Balda", tr("o deserto", "the desert"), tr("colheitas, ganho, construções e viajantes", "harvests, gain, buildings and travelers"), tr("casamento: traz separação", "marriage: brings separation")),
        m(22, "Sad al-Dhabih", tr("o pastor", "the shepherd"), tr("fuga, libertação e cura", "escape, release and healing"), ""), m(23, "Sad Bula", tr("o que engole", "the swallower"), tr("liberdade e saúde dos doentes", "freedom and health of the sick"), tr("casamento: traz separação", "marriage: brings separation")), m(24, "Sad al-Suud", tr("estrela da fortuna", "star of fortune"), tr("boa vontade entre casados e vitória", "goodwill between spouses and victory"), tr("exercício do governo", "the exercise of government")), m(25, "Sad al-Akhbiya", tr("a que se abre", "the one that opens"), tr("construções e mensagens rápidas", "buildings and fast messages"), tr("casamento; ajuda cerco e vingança", "marriage; helps siege and revenge")), m(26, "Al-Fargh al-Muqaddam", tr("o primeiro jorro", "the first spout"), tr("união, amor e saúde de cativos", "union, love and health of captives"), tr("construções", "buildings")), m(27, "Al-Fargh al-Muakhkhar", tr("o segundo jorro", "the second spout"), tr("colheitas, renda, ganho e cura", "harvests, income, gain and healing"), tr("construções e navegação", "buildings and sailing")), m(28, "Al-Risha", tr("os Peixes", "the Fishes"), tr("colheitas, comércio, viagem segura e alegria do casal", "harvests, trade, safe travel and joy of the couple"), tr("guarda de tesouros", "keeping of treasure"))) }
    /** Nomes das 27 nakshatras e o planeta que rege cada uma. K é Ketu e R é Rahu, os nodos da Lua. */
    val NAKSHATRAS = listOf("Ashwini", "Bharani", "Krittika", "Rohini", "Mrigashira", "Ardra", "Punarvasu", "Pushya", "Ashlesha", "Magha", "Purva Phalguni", "Uttara Phalguni", "Hasta", "Chitra", "Swati", "Vishakha", "Anuradha", "Jyeshtha", "Mula", "Purva Ashadha", "Uttara Ashadha", "Shravana", "Dhanishta", "Shatabhisha", "Purva Bhadrapada", "Uttara Bhadrapada", "Revati")
    private val DASHA by PorIdioma { listOf("Ketu", tr("Vênus", "Venus"), tr("Sol", "Sun"), tr("Lua", "Moon"), tr("Marte", "Mars"), "Rahu", tr("Júpiter", "Jupiter"), tr("Saturno", "Saturn"), tr("Mercúrio", "Mercury")) }
    fun nakshatra(ms: Long): Pair<String, String> { val i = (Astros.lon(Astro.LUA, ms, Escola.SIDERAL) / (360 / 27.0)).toInt().coerceAtMost(26); return NAKSHATRAS[i] to DASHA[i % 9] }
    private const val PARTE = 360 / 28.0
    fun mansao(ms: Long, e: Escola) = MANSOES[(Astros.lon(Astro.LUA, ms, e) / PARTE).toInt().coerceAtMost(27)]
    fun trocaMansao(ms: Long, e: Escola): Long = Ceu.quando(ms, (mansao(ms, e).numero % 28) * PARTE, 7_200_000) { Astros.lon(Astro.LUA, it, e) }

    val PLANETAS by PorIdioma { listOf(
        Correspondencia(Planeta.SATURNO, tr("limites, encerramentos, contato com ancestrais", "limits, endings, contact with ancestors"), tr("preto", "black"), tr("chumbo", "lead"), tr("ônix, safira, jaspe marrom", "onyx, sapphire, brown jasper"), tr("cipreste, pinheiro", "cypress, pine"), tr("raízes perfumadas", "fragrant roots")), Correspondencia(Planeta.JUPITER, tr("honra, riqueza, amizade, saúde", "honor, wealth, friendship, health"), tr("azul-celeste", "sky blue"), tr("estanho", "tin"), tr("safira, esmeralda, jaspe verde", "sapphire, emerald, green jasper"), tr("manjericão, hortelã, violeta, carvalho", "basil, mint, violet, oak"), tr("noz-moscada, cravo", "nutmeg, clove")),
        Correspondencia(Planeta.MARTE, tr("coragem, disputa, vencer inimigos", "courage, contest, overcoming enemies"), tr("vermelho", "red"), tr("ferro", "iron"), tr("ametista, jaspe, hematita", "amethyst, jasper, hematite"), tr("alho, urtiga, mostarda", "garlic, nettle, mustard"), tr("sândalo, cipreste", "sandalwood, cypress")), Correspondencia(Planeta.SOL, tr("ganho, fortuna, amizade, desfazer hostilidade", "gain, fortune, friendship, undoing hostility"), tr("dourado ou amarelo", "gold or yellow"), tr("ouro", "gold"), tr("crisólita, jacinto, heliotrópio", "chrysolite, jacinth, heliotrope"), tr("louro, canela, açafrão, manjerona", "laurel, cinnamon, saffron, marjoram"), tr("olíbano, benjoim, mástique", "frankincense, benzoin, mastic")),
        Correspondencia(Planeta.VENUS, tr("amor, amizade, bondade, viagens", "love, friendship, kindness, travel"), tr("verde", "green"), tr("cobre", "copper"), tr("esmeralda, cornalina, coral, lápis-lazúli", "emerald, carnelian, coral, lapis lazuli"), tr("rosa, tomilho, violeta, verbena", "rose, thyme, violet, vervain"), tr("rosas, violetas, açafrão", "roses, violets, saffron")), Correspondencia(Planeta.MERCURIO, tr("eloquência, estudo, negócios, adivinhação", "eloquence, study, business, divination"), tr("cores misturadas", "mixed colors"), tr("mercúrio (só como símbolo: é tóxico)", "mercury (only as a symbol: it is toxic)"), tr("ágata, topázio, esmeralda", "agate, topaz, emerald"), tr("aveleira, manjerona, salsa", "hazel, marjoram, parsley"), tr("canela, macis, casca de cidra", "cinnamon, mace, citron peel")),
        Correspondencia(Planeta.LUA, tr("viagens, mensagens, reconciliação, sonhos", "travel, messages, reconciliation, dreams"), tr("prata", "silver"), tr("prata", "silver"), tr("cristal, pérola, selenita, berilo", "crystal, pearl, selenite, beryl"), tr("alecrim, hissopo, oliveira", "rosemary, hyssop, olive tree"), tr("folhas de murta e louro", "myrtle and laurel leaves"))) }
    fun de(p: Planeta) = PLANETAS.first { it.planeta == p }

    /** Palavras-chave de uso comum para a Lua em cada signo. */
    val LUA_EM by PorIdioma { listOf(tr("impulso, começo, pressa", "impulse, beginning, haste"), tr("calma, corpo, prazer, constância", "calm, body, pleasure, constancy"), tr("conversa, curiosidade, troca", "conversation, curiosity, exchange"), tr("acolhimento, casa, memória", "care, home, memory"), tr("expressão, orgulho, brilho", "expression, pride, shine"), tr("ordem, cuidado, detalhe", "order, care, detail"), tr("acordo, beleza, diplomacia", "agreement, beauty, diplomacy"), tr("profundidade, segredo, intensidade", "depth, secrecy, intensity"), tr("expansão, fé, aventura", "expansion, faith, adventure"), tr("disciplina, meta, reserva", "discipline, goals, reserve"), tr("liberdade, grupo, ideias novas", "freedom, group, new ideas"), tr("sonho, compaixão, entrega", "dream, compassion, surrender")) }
    /** O que a Chave de Salomão indica para a Lua em cada elemento: fogo, terra, ar, água. */
    val LUA_ELEMENTO by PorIdioma { listOf(tr("amor, graça e invisibilidade", "love, grace and invisibility"), tr("trabalhos próprios da Lua e recuperar o que foi roubado", "works proper to the Moon and recovering what was stolen"), tr("trabalhos fora do comum", "unusual works"), tr("discórdia e destruição, segundo o livro", "discord and destruction, according to the book")) }
    fun doPlaneta(p: Planeta) = when (p) { Planeta.LUA -> tr("da Lua", "of the Moon"); Planeta.SOL -> tr("do Sol", "of the Sun"); else -> tr("de ${p.nome}", "of ${p.nome}") }
    fun pelo(a: Astro) = when (a) { Astro.LUA -> tr("pela Lua", "by the Moon"); Astro.SOL -> tr("pelo Sol", "by the Sun"); else -> tr("por ${a.nome}", "by ${a.nome}") }
    /** Planeta do dia pela regra antiga: o dia começa no nascer do sol, não à meia-noite. */
    fun planetaDoDia(ms: Long, z: ZoneId, lat: Double, lon: Double): Planeta { val d = Instant.ofEpochMilli(ms).atZone(z).toLocalDate(); val n = Ceu.nascer(d, z, lat, lon); return Planeta.doDia((if (n != null && ms < n) d.minusDays(1) else d).dayOfWeek) }
}
