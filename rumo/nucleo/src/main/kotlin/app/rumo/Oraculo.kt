package app.rumo

/** Carta do tarô. [naipe] 0 é arcano maior; 1 paus, 2 copas, 3 espadas, 4 ouros. */
data class Carta(val naipe: Int, val numero: Int, val nome: String, val chave: String, val inverso: String) { val roma get() = if (numero == 0) "0" else listOf(10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I").fold("" to numero) { (t, n), (v, s) -> var a = t; var r = n; while (r >= v) { a += s; r -= v }; a to r }.first }
/** Runa do futhark antigo. [traco]: riscos em uma grade de 0 a 4 na largura e 0 a 8 na altura; "x,y x,y; ..." */
data class Runa(val nome: String, val chave: String, val traco: String)
/** Palavras de uso comum nas tradições. O sorteio é acaso: serve para refletir, não para prever. */
object Oraculo {
    val NOTA get() = tr("O sorteio é acaso. Serve para refletir, não para prever nem para decidir saúde, dinheiro ou justiça.", "The draw is chance. It is for reflection, not for predicting or deciding matters of health, money or law.")
    private const val MAIORES_PT = """O Louco|começo, liberdade, salto|pressa, descuido
O Mago|vontade, habilidade, iniciar|truque, dispersão
A Sacerdotisa|intuição, segredo, espera|ouvir pouco a si, segredo que pesa
A Imperatriz|criação, cuidado, fartura|excesso, bloqueio criativo
O Imperador|ordem, firmeza, autoridade|rigidez, controle
O Papa|ensino, tradição, conselho|regra vazia, questionar o costume
Os Enamorados|escolha, união, valores|dúvida, desacordo
O Carro|avanço, direção, conquista|falta de rumo, forçar
A Força|coragem calma, domínio de si|insegurança, impulso
O Eremita|recolhimento, busca, luz própria|isolamento, demora
A Roda da Fortuna|mudança, ciclo, virada|repetir o ciclo, resistir
A Justiça|equilíbrio, verdade, decisão|parcialidade, adiar
O Enforcado|pausa, outro olhar, entrega|teimosia, espera inútil
A Morte|fim de ciclo, transformação|apego, mudança adiada
A Temperança|medida, mistura, paciência|exagero, pressa
O Diabo|apego, desejo, o que prende|soltar, ver a corrente
A Torre|ruptura, revelação|evitar o inevitável, reconstruir
A Estrela|esperança, cura, inspiração|desânimo, fé abalada
A Lua|sonho, medo, o que não se vê|névoa que passa, clareza
O Sol|alegria, clareza, vitalidade|brilho contido, vaidade
O Julgamento|chamado, balanço, renovar|autocrítica, não ouvir o chamado
O Mundo|conclusão, inteireza, chegada|falta um passo, fechar o ciclo"""
    private val MAIORES get() = (if (Idioma.en) Ingles.MAIORES else MAIORES_PT).lines()
    private val NAIPES by PorIdioma { listOf("", tr("Paus", "Wands"), tr("Copas", "Cups"), tr("Espadas", "Swords"), tr("Ouros", "Pentacles")) }; private val TEMA by PorIdioma { listOf("", tr("ação e vontade", "action and will"), tr("afeto e emoção", "affection and emotion"), tr("ideia e palavra", "ideas and words"), tr("corpo e recursos", "body and resources")) }
    private val MENORES_PT = listOf(
        "inspiração, faísca|planejar, olhar longe|expansão, esperar o retorno|celebração, casa|disputa, atrito|reconhecimento, vitória|defender o seu lugar|rapidez, notícias|resistência, guarda|carga, responsabilidade|curiosidade, mensagem|aventura, impulso|carisma, confiança|visão, liderança",
        "amor novo, sentimento que nasce|parceria, encontro|amizade, comemoração|tédio, oferta não vista|perda, olhar o que resta|lembrança, gentileza|muitas opções, ilusão|partir, buscar sentido|satisfação, desejo atendido|harmonia, família|sensibilidade, convite|romance, proposta|empatia, acolhimento|maturidade emocional",
        "clareza, verdade|impasse, decisão parada|dor, separação|descanso, trégua|conflito, vitória amarga|travessia, seguir adiante|estratégia, cautela|sentir-se preso|preocupação, insônia|fundo do poço, recomeço|vigilância, perguntas|pressa, franqueza|independência, visão clara|razão, autoridade",
        "oportunidade, semente|equilibrar contas, adaptar|trabalho em equipe, ofício|segurar, poupar|aperto, pedir ajuda|dar e receber|paciência, avaliar a colheita|treino, dedicação|conforto, autonomia|patrimônio, legado|estudo, projeto prático|constância, rotina|cuidado prático, fartura|estabilidade, prosperidade")
    private val MENORES get() = (if (Idioma.en) Ingles.MENORES else MENORES_PT).map { it.split('|') }
    private val FIGURA by PorIdioma { listOf(tr("Ás", "Ace"), tr("Dois", "Two"), tr("Três", "Three"), tr("Quatro", "Four"), tr("Cinco", "Five"), tr("Seis", "Six"), tr("Sete", "Seven"), tr("Oito", "Eight"), tr("Nove", "Nine"), tr("Dez", "Ten"), tr("Valete", "Page"), tr("Cavaleiro", "Knight"), tr("Rainha", "Queen"), tr("Rei", "King")) }
    val CARTAS: List<Carta> by PorIdioma { MAIORES.mapIndexed { i, l -> l.split('|').let { Carta(0, i, it[0], it[1], it[2]) } } + (1..4).flatMap { n -> MENORES[n - 1].mapIndexed { i, c -> Carta(n, i + 1, tr("${FIGURA[i]} de ${NAIPES[n]}", "${FIGURA[i]} of ${NAIPES[n]}"), c, tr("o mesmo tema, travado ou por dentro", "the same theme, blocked or turned inward")) } } }
    fun tema(c: Carta) = if (c.naipe == 0) tr("arcano maior", "major arcana") else TEMA[c.naipe]
    /** Atribuições da Golden Dawn para os arcanos maiores: letra p planeta, s signo, e elemento (fogo, terra, ar, água). */
    val LIGA = listOf("e2", "p2", "p1", "p3", "s0", "s1", "s2", "s3", "s4", "s5", "p5", "s6", "e3", "s7", "s8", "s9", "p4", "s10", "s11", "p0", "e0", "p6")
    private const val RUNAS_PT = """Fehu|posse, ganho, começo|1,0 1,8;1,3 4,1;1,5 4,3
Uruz|força, saúde, vigor|1,8 1,0 3,3 3,8
Thurisaz|espinho, defesa, cautela|1,0 1,8;1,2 3,4 1,6
Ansuz|palavra, conselho, sopro|1,0 1,8;1,0 3,2;1,2 3,4
Raidho|viagem, ritmo, caminho|1,8 1,0 3,2 1,4 3,8
Kenaz|tocha, saber, ofício|3,1 1,4 3,7
Gebo|presente, troca, aliança|0,1 4,7;4,1 0,7
Wunjo|alegria, harmonia|1,8 1,0 3,2 1,4
Hagalaz|granizo, ruptura|1,0 1,8;3,0 3,8;1,3 3,5
Nauthiz|necessidade, paciência|2,0 2,8;1,3 3,5
Isa|gelo, pausa, silêncio|2,0 2,8
Jera|colheita, ciclo, tempo certo|2,1 1,2.5 2,4;2,3 3,4.5 2,6
Eihwaz|teixo, resistência|3,1.5 2,0 2,8 1,6.5
Perthro|mistério, sorte, segredo|3,1.5 1,0 1,8 3,6.5
Algiz|proteção, atenção|2,0 2,8;2,4 0,1;2,4 4,1
Sowilo|sol, êxito, clareza|3,0 1,3 3,5 1,8
Tiwaz|justiça, coragem, honra|2,0 2,8;0,2 2,0 4,2
Berkano|nascimento, cuidado|1,8 1,0 3,2 1,4 3,6 1,8
Ehwaz|cavalo, parceria, avanço|1,8 1,0 2.5,2 4,0 4,8
Mannaz|pessoa, comunidade|1,8 1,0 4,4;4,8 4,0 1,4
Laguz|água, intuição, fluxo|1,8 1,0 3,2.5
Ingwaz|semente, potencial|2,1.5 4,4 2,6.5 0,4 2,1.5
Dagaz|dia, virada, despertar|0,7 0,1 4,7 4,1 0,7
Othala|herança, lar, raiz|0,8 3.5,3 2,0.5 0.5,3 4,8"""
    val RUNAS by PorIdioma { val en = Ingles.RUNAS.lines(); RUNAS_PT.lines().mapIndexed { i, l -> l.split('|').let { Runa(it[0], if (Idioma.en) en[i] else it[1], it[2]) } } }
    val PENDULO by PorIdioma { listOf(tr("Sim", "Yes"), tr("Não", "No"), tr("Pergunte de outro jeito", "Ask another way")) }
}
