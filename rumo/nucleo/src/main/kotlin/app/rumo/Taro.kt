package app.rumo

/** O que o livro de A. E. Waite (1911) dá para cada carta, resumido. [cena] descreve o desenho de Pamela Colman Smith (1909). */
data class Leitura(val cena: String, val direita: String, val invertida: String)
data class Tiragem(val nome: String, val quando: String, val casas: List<String>)
object Taro {
    val FONTE get() = tr("Desenhos de Pamela Colman Smith, 1909. Significados resumidos do livro de A. E. Waite, 1911. Signos e planetas seguem a Golden Dawn.", "Art by Pamela Colman Smith, 1909. Meanings summarized from A. E. Waite's book, 1911. Signs and planets follow the Golden Dawn.")
    val TIRAGENS by PorIdioma { listOf(Tiragem(tr("Uma carta", "One card"), tr("para um tema ou uma pergunta", "for a theme or a question"), listOf(tr("A carta", "The card"))), Tiragem(tr("Três cartas", "Three cards"), tr("para olhar um caminho", "to look at a path"), listOf(tr("O que passou", "What has passed"), tr("O que está aqui", "What is here"), tr("Para onde aponta", "Where it points"))), Tiragem(tr("Situação", "Situation"), tr("para decidir algo", "to decide something"), listOf(tr("A situação", "The situation"), tr("O desafio", "The challenge"), tr("O conselho", "The advice"))),
        Tiragem(tr("Cruz celta", "Celtic cross"), tr("a tiragem do livro de Waite", "the spread from Waite's book"), listOf(tr("O que envolve", "What covers you"), tr("O que atravessa", "What crosses you"), tr("O que está acima, o ideal", "What is above, the ideal"), tr("O que está embaixo, a base", "What is beneath, the base"), tr("O que ficou para trás", "What is behind"), tr("O que vem à frente", "What lies ahead"), tr("Você", "You"), tr("Sua casa e quem está perto", "Your home and those close to you"), tr("Esperanças e medos", "Hopes and fears"), tr("O desfecho", "The outcome")))) }
    private const val T = """Um jovem caminha para a beira do penhasco olhando o alto, com um cão ao lado.|Loucura, exagero, entusiasmo sem medida.|Negligência, ausência, descuido, apatia.
O mago ergue o bastão. Na mesa estão a taça, a espada, o bastão e o pentáculo.|Habilidade, diplomacia, confiança e vontade. Também ciladas e perdas.|Inquietação, descrédito, mente perturbada.
A sacerdotisa sentada entre as colunas B e J, com o rolo da lei e a Lua aos pés.|Segredos, mistério, o futuro ainda não revelado, silêncio, sabedoria.|Paixão, ardor, vaidade, saber de superfície.
A imperatriz coroada de estrelas, em um campo de trigo junto à água.|Fertilidade, ação, iniciativa, vida longa. Também dificuldade e dúvida.|Luz, verdade, assuntos que se desembaraçam. Outra leitura: hesitação.
O imperador no trono de carneiros, com cetro e armadura, diante das montanhas.|Estabilidade, poder, proteção, realização, razão e vontade.|Benevolência, compaixão, crédito. Também obstáculo e imaturidade.
O papa abençoa dois religiosos. Aos pés, as chaves cruzadas.|Aliança, casamento, bondade, inspiração, alguém a quem recorrer.|Bom convívio, concórdia, bondade demais, fraqueza.
Um anjo sobre um homem e uma mulher, entre a árvore da vida e a do conhecimento.|Atração, amor, beleza, provas vencidas.|Fracasso, planos tolos, união contrariada.
Um príncipe em seu carro, puxado por duas esfinges, uma preta e uma branca.|Socorro, providência, triunfo. Também guerra e presunção.|Briga, disputa, processo, derrota.
Uma mulher fecha com calma a boca de um leão. Sobre ela, o sinal do infinito.|Poder, energia, coragem, grandeza de alma, êxito completo.|Abuso de poder, fraqueza, discórdia.
Um velho no alto da montanha ergue a lanterna com uma estrela.|Prudência, cautela. Também dissimulação e traição.|Disfarce, medo, cautela sem razão.
A roda com letras e sinais, a esfinge no alto e quatro seres lendo nos cantos.|Destino, fortuna, sucesso, elevação, sorte.|Aumento, abundância, excesso.
A justiça sentada entre colunas, com a espada erguida e a balança.|Equidade, retidão, vitória de quem merece na lei.|Complicações legais, parcialidade, severidade demais.
Um homem suspenso por um pé, com luz em volta da cabeça e rosto calmo.|Sabedoria, discernimento, provas, sacrifício, intuição.|Egoísmo, seguir a multidão.
A morte a cavalo leva a bandeira da rosa branca. Ao fundo nasce o Sol.|Fim, perda, mudança que não volta.|Inércia, sono, estagnação, esperança desfeita.
Um anjo passa a água de uma taça a outra, com um pé na terra e outro na água.|Economia, moderação, boa administração, acomodação.|Desunião, combinações infelizes, interesses que competem.
O diabo sobre um pedestal. Duas figuras presas por correntes frouxas.|Força, veemência, esforço extraordinário, fatalidade que nem sempre é má.|Fraqueza, mesquinharia, cegueira.
Um raio derruba a coroa da torre e duas pessoas caem.|Aflição, adversidade, engano, queda imprevista.|Queda e aflição em menor grau. Também opressão.
Uma mulher ajoelhada derrama água na terra e no lago, sob oito estrelas.|Perda, privação. Outra leitura: esperança e bom futuro.|Arrogância, impotência.
A Lua entre duas torres. Um cão, um lobo e um lagostim que sai da água.|Inimigos ocultos, perigo, engano, erro, forças ocultas.|Instabilidade, silêncio, enganos menores.
Uma criança nua em um cavalo branco, com girassóis atrás do muro.|Felicidade material, casamento feliz, contentamento.|Felicidade e contentamento em menor grau.
Um anjo toca a trombeta e as pessoas se levantam dos túmulos.|Mudança de posição, renovação, resultado.|Fraqueza, simplicidade. Também deliberação e sentença.
Uma dançarina dentro da coroa de louros, com os quatro seres nos cantos.|Êxito certo, recompensa, viagem, mudança de lugar.|Inércia, estagnação, permanência.
Uma mão sai da nuvem e segura um bastão que brota.|Criação, invenção, começo, nascimento, origem, fortuna.|Queda, declínio, alegria encoberta.
Um senhor olha o mar do alto da muralha, com o globo na mão.|Riqueza e grandeza de um lado, tristeza e desgosto do outro.|Surpresa, encanto, emoção, medo.
Um mercador vê do alto seus navios cruzarem o mar.|Força firmada, empreendimento, comércio, boa parceria.|Fim das dificuldades, pausa no esforço e na decepção.
Quatro bastões com guirlandas e duas pessoas erguendo flores.|Vida no campo, refúgio, repouso, harmonia, prosperidade, paz.|Prosperidade, aumento, felicidade, como de pé.
Cinco jovens cruzam bastões, como em um jogo ou uma luta.|Imitação de luta, competição, a batalha pela fortuna.|Litígio, disputa, trapaça, contradição.
Um cavaleiro coroado de louros passa entre as pessoas.|Vitória, grandes notícias, esperança coroada.|Apreensão, medo, deslealdade, demora.
Um homem no alto defende sua posição contra seis bastões.|Valentia, discussão, negociação, sucesso de quem tem vantagem.|Perplexidade, embaraço, ansiedade, aviso contra a indecisão.
Oito bastões cruzam o céu sobre o campo aberto.|Rapidez, pressa, grande esperança, o que está em movimento.|Ciúme, briga interna, remorso, disputa em casa.
Um homem ferido se apoia no bastão e vigia, com oito atrás.|Força na oposição, resistir com coragem. Demora, suspensão.|Obstáculos, adversidade.
Um homem curvado leva dez bastões até a cidade.|Opressão, até a do próprio sucesso. Também falsa aparência.|Contrariedades, dificuldades, intrigas.
Um jovem parado no deserto parece anunciar algo.|Jovem fiel, mensageiro, bom testemunho, notícias da família.|Más notícias, indecisão, instabilidade.
Um cavaleiro parte depressa, de armadura e túnica de salamandras.|Partida, ausência, mudança de casa.|Ruptura, divisão, interrupção, discórdia.
A rainha segura um girassol, com um gato preto aos pés.|Pessoa amável, honrada e prática. Sucesso nos negócios.|Boa, econômica. Também oposição, ciúme, engano.
O rei no trono de leões e salamandras segura um bastão que brota.|Pessoa honesta, amiga e consciente. Notícia de herança.|Boa, mas severa. Austera, porém tolerante.
Uma mão oferece a taça que transborda. Uma pomba desce sobre ela.|Casa do coração verdadeiro: alegria, contentamento, fartura, fertilidade.|Casa do coração falso: mudança, instabilidade.
Um homem e uma mulher trocam taças sob o caduceu e o leão alado.|Amor, amizade, afinidade, união, concórdia.|Desencontro, no uso comum. Waite não dá sentido invertido.
Três moças erguem as taças em um jardim.|Conclusão feliz, fartura, vitória, alívio, cura.|Rapidez, fim. Também excesso nos prazeres.
Um jovem sob a árvore não olha a taça que a nuvem oferece.|Cansaço, desgosto, aborrecimento imaginário.|Novidade, novo aprendizado, novas relações.
Uma pessoa de manto preto olha três taças caídas. Duas seguem de pé.|Perda em que algo resta. Herança menor que a esperada.|Notícias, alianças, parentesco, volta.
Crianças em um jardim antigo, com taças cheias de flores.|Passado, lembranças, infância, o que já se foi.|Futuro, renovação, o que logo virá.
Sete taças nas nuvens mostram visões estranhas.|Imaginação, sentimento, imagens. Nada firme ainda.|Desejo, vontade, determinação, projeto.
Uma pessoa deixa as taças e sobe a montanha sob a Lua.|O declínio de um assunto, ou algo que importava menos do que parecia.|Grande alegria, felicidade, festa.
Um homem satisfeito, sentado diante de nove taças.|Contentamento, bem-estar, sucesso, satisfação de quem pergunta.|Verdade, lealdade, liberdade. Também erros e imperfeições.
Um casal e duas crianças sob o arco-íris de taças.|Contentamento, repouso do coração, amor e amizade completos.|Repouso do coração falso, indignação, violência.
Um jovem olha um peixe que sai da taça.|Jovem disposto a ajudar, estudo, mensagem, reflexão.|Gosto, apego, sedução, engano.
Um cavaleiro calmo oferece a taça.|Chegada, aproximação, proposta, convite.|Trapaça, artifício, fraude.
A rainha contempla uma taça fechada, à beira-mar.|Pessoa boa e honesta, inteligência amorosa, visão, felicidade.|Pessoa distinta em quem não convém confiar.
O rei em um trono sobre o mar, com cetro e taça.|Pessoa justa e responsável, disposta a ajudar. Arte, ciência, lei.|Pessoa desonesta, injustiça, escândalo, perda.
Uma mão ergue a espada, com a coroa na ponta.|Triunfo, conquista, excesso em tudo. Força no amor e no ódio.|Triunfo e conquista com resultado desastroso.
Uma mulher vendada cruza duas espadas, de costas para o mar.|Equilíbrio, coragem, amizade, trégua, afeto.|Impostura, falsidade, deslealdade.
Três espadas atravessam um coração sob a chuva.|Ausência, demora, divisão, ruptura.|Erro, perda, distração, confusão.
Um cavaleiro deitado em oração sobre o túmulo.|Vigilância, retiro, solidão, repouso, exílio.|Boa administração, cautela, economia, precaução.
Um homem junta as espadas enquanto dois se afastam.|Degradação, desonra, perda.|Degradação e perda, como de pé. Também luto.
Um barqueiro leva uma mulher e uma criança para a outra margem.|Viagem pela água, caminho, enviado, recurso.|Declaração, confissão, publicidade.
Um homem sai do acampamento com cinco espadas nos braços.|Projeto, tentativa, esperança, plano que pode falhar.|Bom conselho, instrução. Também fofoca.
Uma mulher vendada e amarrada entre espadas.|Má notícia, crise, censura, conflito, poder travado.|Inquietação, dificuldade, o imprevisto.
Uma pessoa sentada na cama cobre o rosto. Nove espadas na parede.|Fracasso, demora, decepção, desespero.|Suspeita, dúvida, medo com razão, vergonha.
Um homem caído com dez espadas, e o céu começa a clarear.|Dor, aflição, lágrimas, tristeza.|Vantagem, lucro, favor, mas nada permanente.
Um jovem atento segura a espada com as duas mãos.|Autoridade, vigilância, exame, serviço discreto.|Vigilância usada para o mal. O imprevisto, o despreparo.
Um cavaleiro avança contra o vento, com a espada erguida.|Habilidade, bravura, defesa, oposição, guerra.|Imprudência, incapacidade, extravagância.
A rainha ergue a espada e estende a outra mão.|Viuvez, tristeza, ausência, separação.|Malícia, intolerância, artifício, engano.
O rei de frente no trono, com a espada desembainhada.|Julgamento, comando, autoridade, lei, inteligência que luta.|Crueldade, perversidade, má intenção.
Uma mão oferece o pentáculo sobre um jardim.|Contentamento perfeito, felicidade, ouro.|O lado ruim da riqueza, má informação.
Um jovem dança com dois pentáculos unidos pelo infinito.|Alegria, diversão. Também notícias por escrito, obstáculos, agitação.|Alegria forçada, cartas, escrita.
Um escultor trabalha no mosteiro diante de dois observadores.|Ofício, trabalho especializado, nobreza, renome.|Mediocridade no trabalho, puerilidade, fraqueza.
Um homem coroado abraça um pentáculo e pisa em outros dois.|Segurança das posses, apego ao que se tem, presente, herança.|Suspense, demora, oposição.
Duas pessoas pobres na neve passam por um vitral iluminado.|Dificuldade material. Para alguns, também amor e afinidade.|Desordem, caos, ruína, discórdia.
Um mercador pesa o dinheiro na balança e dá aos necessitados.|Presentes, gratificação, atenção, prosperidade presente.|Desejo, cobiça, inveja, ilusão.
Um jovem apoiado na enxada olha os pentáculos na planta.|Dinheiro, negócios, troca. Também discussão.|Preocupação com dinheiro a emprestar.
Um artesão grava pentáculos no banco de trabalho.|Trabalho, emprego, ofício, habilidade em formação.|Ambição vazia, vaidade, cobiça, usura.
Uma mulher com um falcão, no jardim de uvas.|Prudência, segurança, sucesso, realização, discernimento.|Trapaça, engano, projeto anulado.
Um velho com cães, um casal e uma criança no portão da casa.|Ganho, riqueza, assuntos e casa de família.|Acaso, perda, roubo, jogo. Às vezes dote ou pensão.
Um jovem olha o pentáculo que ergue com cuidado.|Aplicação, estudo, reflexão. Também notícias e quem as traz.|Desperdício, luxo, notícia desfavorável.
Um cavaleiro parado em um cavalo pesado, com o pentáculo na mão.|Utilidade, serviço, responsabilidade, retidão.|Inércia, ócio, estagnação, desânimo.
A rainha contempla o pentáculo entre flores, com um coelho perto.|Opulência, generosidade, segurança, liberdade.|Suspeita, suspense, medo, desconfiança.
O rei coberto de uvas, no trono de touros diante do castelo.|Valor, inteligência prática, negócios, sucesso.|Vício, fraqueza, perversidade, perigo."""
    val LEITURAS by PorIdioma { (if (Idioma.en) Ingles.LEITURAS else T).lines().map { l -> l.split('|').let { Leitura(it[0], it[1], it[2]) } } }
    /** Palavras curtas da carta invertida. Nas menores vêm do livro de Waite. */
    fun chaveInversa(i: Int) = Oraculo.CARTAS[i].let { if (it.naipe == 0) it.inverso else LEITURAS[i].invertida.trimEnd('.').replaceFirstChar(Char::lowercase) }

    /** Ordem caldaica dos decanatos, a partir de Áries. */
    private val CALDEU = listOf(Astro.MARTE, Astro.SOL, Astro.VENUS, Astro.MERCURIO, Astro.LUA, Astro.SATURNO, Astro.JUPITER)
    fun regente(decanato: Int) = CALDEU[decanato % 7]
    private val NAIPE = listOf(1, 4, 3, 2)
    /** Carta numerada (2 a 10) do decanato 0 a 35. */
    fun doDecanato(d: Int): Int { val s = d / 3; return 22 + (NAIPE[s % 4] - 1) * 14 + 1 + 3 * (s % 3) + d % 3 }
    private val DECANATO = (0..35).associateBy { doDecanato(it) }
    /** Decanato da carta, ou null para maiores, ases e figuras. */
    fun decanato(i: Int) = DECANATO[i]
    fun nomeDecanato(d: Int) = tr("${d % 3 * 10}° a ${d % 3 * 10 + 10}° de ${Ceu.SIGNOS[d / 3]}", "${d % 3 * 10}° to ${d % 3 * 10 + 10}° of ${Ceu.SIGNOS[d / 3]}")
    private val ELEMENTO by PorIdioma { listOf(tr("fogo", "fire"), tr("terra", "earth"), tr("ar", "air"), tr("água", "water")) }
    fun astro(i: Int) = decanato(i)?.let(::regente) ?: if (i < 22 && Oraculo.LIGA[i][0] == 'p') Astro.entries[Oraculo.LIGA[i].drop(1).toInt()] else null
    fun signo(i: Int) = decanato(i)?.let { it / 3 } ?: if (i < 22 && Oraculo.LIGA[i][0] == 's') Oraculo.LIGA[i].drop(1).toInt() else null
    fun elemento(i: Int) = if (i >= 22) ELEMENTO[NAIPE.indexOf(Oraculo.CARTAS[i].naipe)] else if (Oraculo.LIGA[i][0] == 'e') ELEMENTO[Oraculo.LIGA[i].drop(1).toInt()] else signo(i)?.let { ELEMENTO[it % 4] }
}
