package app.rumo

import java.time.*
import kotlin.math.*

/** Um dos 72 anjos do nome de Deus ou dos 72 espíritos da Goetia, só com o que os livros antigos dizem. */
data class Entidade(val anjo: Boolean, val numero: Int, val nome: String, val titulo: String, val forma: String, val serve: String, val dominio: String, val sombra: String, val salmo: String) {
    /** Começo e tamanho do arco no zodíaco, em graus. */
    val ini get() = if (anjo) (numero - 1) * 5.0 else (numero - 1) % 36 * 10.0
    val graus get() = if (anjo) 5.0 else 10.0
    val noite get() = !anjo && numero > 36
    val decanato get() = (ini / 10).toInt(); val signo get() = (ini / 30).toInt()
    /** Planetas do posto do espírito, pelo metal do selo; ou o regente do decanato do anjo. */
    val planetas get() = if (anjo) listOf(Taro.regente(decanato)) else Entidades.POSTOS.filter { titulo.startsWith(it.nome) }.flatMap { it.planetas }
    val arco get() = tr("${(ini % 30).toInt()}° a ${(ini % 30 + graus).toInt()}° de ${Ceu.SIGNOS[signo]}", "${(ini % 30).toInt()}° to ${(ini % 30 + graus).toInt()}° of ${Ceu.SIGNOS[signo]}")
    val id get() = (if (anjo) "a" else "d") + numero
}
data class Posto(val nome: String, val planetas: List<Astro>, val horario: String)
/** Quando a entidade está no céu: [nasce] é a próxima passagem do arco pelo horizonte leste. */
data class CeuEntidade(val nascendo: Boolean, val nasce: Long?, val poente: Long?, val comSol: Boolean, val solDe: LocalDate, val solAte: LocalDate, val dentro: List<Astro>)
object Entidades {
    val FONTE_ANJOS get() = tr("Resumo de Papus, A Cabala, 1903, que reúne a lista de Lenain. Salmos na numeração da Vulgata: em outras Bíblias, em geral, some 1.", "Summary of Papus, The Qabalah, 1903, which gathers Lenain's list. Psalms use the Vulgate numbering: in other Bibles, usually add 1.")
    val FONTE_DAEMONS get() = tr("Resumo do Lemegeton, Goetia, manuscrito do século 17, na edição de Joseph Peterson. A ligação com os decanatos é moderna (Crowley, 777) e varia entre autores.", "Summary of the Lemegeton, Goetia, a 17th-century manuscript, in Joseph Peterson's edition. The link with the decans is modern (Crowley, 777) and varies between authors.")
    val NOTA get() = tr("É o que dizem os livros antigos, não um fato comprovado. O app mostra a tradição e o céu. Ele não fala em nome de nenhuma entidade.", "This is what the old books say, not a proven fact. The app shows the tradition and the sky. It does not speak for any entity.")
    val POSTOS by PorIdioma { listOf(Posto(tr("Rei", "King"), listOf(Astro.SOL), tr("das 9h ao meio-dia e das 15h ao pôr do sol", "from 9 to noon and from 15:00 to sunset")), Posto(tr("Duque", "Duke"), listOf(Astro.VENUS), tr("do nascer do sol ao meio-dia", "from sunrise to noon")), Posto(tr("Príncipe", "Prince"), listOf(Astro.JUPITER), tr("qualquer hora do dia", "any hour of the day")), Posto(tr("Marquês", "Marquis"), listOf(Astro.LUA), tr("das 15h ao nascer do sol", "from 15:00 to sunrise")), Posto(tr("Presidente", "President"), listOf(Astro.MERCURIO), tr("qualquer hora, menos no crepúsculo", "any hour, except twilight")), Posto(tr("Conde", "Earl"), listOf(Astro.VENUS, Astro.LUA), tr("qualquer hora, em lugar quieto e sem gente", "any hour, in a quiet, empty place")), Posto(tr("Cavaleiro", "Knight"), listOf(Astro.SATURNO), tr("da alvorada ao nascer do sol e das 16h ao pôr do sol", "from dawn to sunrise and from 16:00 to sunset"))) }
    private val COROS by PorIdioma { listOf(tr("Serafins", "Seraphim"), tr("Querubins", "Cherubim"), tr("Tronos", "Thrones"), tr("Dominações", "Dominions"), tr("Potências", "Powers"), tr("Virtudes", "Virtues"), tr("Principados", "Principalities"), tr("Arcanjos", "Archangels"), tr("Anjos", "Angels")) }
    fun coro(e: Entidade) = COROS[(e.numero - 1) / 8]
    // nome|atributo|serve para|domínio e jeito de quem nasce|gênio contrário|salmo
    private val A = """Vehuiah|Deus elevado acima de tudo|receber a luz do espírito|espírito sutil, sagaz, ciências e artes, empreender o difícil|turbulência, cólera|3:4
Jeliel|Deus que socorre|acalmar revoltas e vencer ataques injustos|bom humor, modos agradáveis|o que faz mal aos seres vivos|21:20
Sitael|Deus, esperança de todas as criaturas|enfrentar adversidades, proteção contra armas e feras|verdade, palavra cumprida|hipocrisia, ingratidão, perjúrio|90:2
Elemiah|Deus oculto|aliviar o tormento e reconhecer traidores|viagens, expedições no mar, trabalho|má educação, entraves|6:5
Mahasiah|Deus salvador|viver em paz com todos|alta ciência, filosofia oculta, teologia, artes|ignorância, libertinagem|33:5
Lelahel|Deus louvável|obter luz e curar doenças|amor, renome, ciência, artes, fortuna|má ambição, ganho ilícito|9:12
Achaiah|Deus bom e paciente|ter paciência e conhecer os segredos da natureza|gosto por aprender, trabalhos difíceis|inimigo das luzes|102:8
Cahetel|Deus adorável|obter bênção e afastar maus espíritos|colheitas, campo, trabalho|o que prejudica a terra, blasfêmia|94:6
Haziel|Deus de misericórdia|misericórdia, amizade, cumprir uma promessa|boa-fé, reconciliação|ódio, hipocrisia|24:6
Aladiah|Deus propício|quem guarda faltas ocultas e teme ser descoberto|cura, boa saúde, bons negócios|má saúde, maus negócios|32:22
Lauviah|Deus louvado e exaltado|vencer e proteger contra raios|renome, talento, saber|orgulho, inveja, calúnia|17:47
Hahaiah|Deus refúgio|enfrentar adversidades|sonhos, mistérios ocultos, discrição|indiscrição, mentira, abuso de confiança|9:22
Iezalel|Deus glorificado em tudo|amizade, reconciliação, fidelidade|aprender com facilidade, destreza|ignorância, mentira, erro|97:4
Mebahel|Deus conservador|defender-se de quem quer tomar seus bens|justiça, verdade, liberdade, presos|calúnia, falso testemunho|9:10
Hariel|Deus criador|combater a impiedade|ciências e artes, sentimento religioso|cismas, guerras de religião|93:22
Hakamiah|Deus que ergue o universo|vencer traidores e opressores|governantes, comando, franqueza, lealdade|traição|87:2
Lauviah|Deus admirável|aliviar tristeza e tormento do espírito|altas ciências, revelações em sonho, música, poesia|ateísmo|8:2
Caliel|Deus pronto a atender|obter socorro rápido|verdade nos processos, inocência, justiça|processos escandalosos|7:9
Leuviah|Deus que atende os pecadores|obter a graça|memória, inteligência, modéstia|perdas, desregramento, desespero|39:2
Pahaliah|Deus redentor|converter e defender a fé|religião, moral, castidade, piedade|falta de fé, renegação|119:2
Nelchael|Deus só e único|enfrentar calúnias, feitiços e maus espíritos|astronomia, matemática, geografia, estudo|ignorância, erro, preconceito|30:15
Ieiaiel|A direita de Deus|proteção contra tempestades e naufrágios|fortuna, renome, diplomacia, comércio, viagens|pirataria, escravidão|120:5
Melahel|Deus que livra dos males|viajar com segurança, proteção contra armas|águas, colheitas, plantas que curam|pestes, dano às plantas|120:8
Hahuiah|Deus bom por si mesmo|obter graça e misericórdia|exilados, presos, fugitivos, sinceridade|domina os seres nocivos|32:18
Nith-Haiah|Deus que dá sabedoria|ter sabedoria e descobrir mistérios|ciências ocultas, revelação em sonho|magia negra|9:2
Haaiah|Deus oculto|ganhar um processo|busca da verdade, política, diplomacia|traição, conspiração|118:145
Ierathel|Deus que pune os maus|confundir caluniadores e livrar de inimigos|luz, civilização, paz, ciências, literatura|ignorância, intolerância|139:2
Seheiah|Deus que cura os doentes|enfrentar enfermidade e raios, proteção contra fogo e quedas|saúde, simplicidade, bom juízo|catástrofes|70:12
Reiiel|Deus pronto a socorrer|livrar de inimigos visíveis e invisíveis|virtude, zelo pela verdade|fanatismo, hipocrisia|53:6
Omael|Deus paciente|enfrentar tristeza e desespero, ter paciência|reino animal, química, medicina|fenômenos monstruosos|70:5
Lecabel|Deus que inspira|ter luzes para o trabalho|vegetação, agricultura, astronomia, matemática|avareza, usura|70:16
Vasariah|Deus justo|defender-se de quem ataca na justiça|justiça, boa memória, fala fácil|más qualidades do corpo e da alma|32:4
Iehuiah|Deus que conhece tudo|reconhecer traidores|Papus não traz domínio|incita revoltas|93:11
Lehahiah|Deus clemente|acalmar a cólera|talentos, fervor na oração|discórdia, guerra, traição|130:3
Chavakiah|Deus que dá alegria|voltar às boas com quem se ofendeu|testamentos, heranças, partilhas amigáveis, paz|Papus não traz|114:1
Menadel|Deus adorável|manter o emprego e o sustento|calúnias desfeitas, libertação de presos|protege quem foge da justiça|25:8
Aniel|Deus das virtudes|vencer e levantar um cerco|ciências, artes, segredos da natureza|perversidade, charlatães|79:8
Haamiah|Deus, esperança dos filhos da Terra|obter os tesouros do céu e da terra|tudo o que se refere a Deus, proteção contra fraude|mentira|90:9
Rehael|Deus que recebe os pecadores|curar doenças|saúde, vida longa, amor entre pais e filhos|crueldade entre pais e filhos|29:11
Ieiazel|Deus que alegra|ter consolo, libertar presos|livros, impressão, letras, artes|espírito sombrio, isolamento|87:15
Hahahel|Deus em três pessoas|enfrentar impiedade e calúnia|cristianismo, grandeza de alma|apostasia|119:2
Mikael|Semelhante a Deus|viajar com segurança e descobrir conspirações|política, diplomacia|traição, falsas notícias|120:7
Veualiah|Rei dominador|livrar da escravidão e do inimigo|glória, vida militar|discórdia entre governantes|87:14
Ielahiah|Deus eterno|êxito em um projeto útil|processos, proteção contra armas, viagens de estudo|guerras|118:108
Sealiah|Motor de todas as coisas|levantar os humilhados e confundir os orgulhosos|vegetação, facilidade para aprender|domina a atmosfera|93:18
Ariel|Deus revelador|ter revelações e agradecer pelos bens|tesouros ocultos, segredos da natureza, sonhos|tribulação do espírito|144:9
Asaliah|Deus justo que indica a verdade|louvar e elevar-se|justiça, verdade nos processos, caráter agradável|ações escandalosas|103:24
Mihael|Deus pai que socorre|manter a paz entre os casados|pressentimentos, inspirações, amor|luxo, inconstância|97:2
Vehuel|Deus grande e elevado|elevar-se na tristeza e na contrariedade|alma sensível e generosa, literatura, direito|egoísmo, ódio, hipocrisia|144:3
Daniel|O sinal das misericórdias|ter consolo e misericórdia|justiça, eloquência, decisão para quem hesita|vive de golpes|102:8
Hahasiah|Deus oculto|elevar a alma e descobrir a sabedoria|química, física, medicina, pedra filosofal|charlatanismo|103:31
Imamiah|Deus elevado acima de tudo|vencer o poder dos inimigos|viagens, presos que buscam liberdade, vigor|orgulho, blasfêmia, maldade|7:18
Nanael|Deus que abaixa os orgulhosos|estudar as altas ciências|meditação, repouso, ciências abstratas|ignorância|118:75
Nithael|Rei dos céus|obter misericórdia e viver muito|governantes, escrita, eloquência|ruína de impérios|102:19
Mebahiah|Deus eterno|ter consolo e ter filhos|moral, religião, bondade|inimigos da virtude|101:13
Poiel|Deus que sustenta o universo|obter o que se pede|renome, fortuna, filosofia, modéstia|ambição, orgulho|144:14
Nemamiah|Deus louvável|prosperar em tudo, libertar presos|comando, atividade, coragem no cansaço|traição|113:19
Ieialel|Deus que atende as gerações|enfrentar tristeza, curar, sobretudo os olhos|ferro e seu comércio, franqueza, coragem|cólera, homicídio|6:4
Harahel|Deus que conhece tudo|fertilidade, filhos respeitosos|tesouros, bancos, livros, gosto por aprender|falência fraudulenta, ruína|112:3
Mitzrael|Deus que alivia os oprimidos|curar males do espírito e livrar de perseguição|virtude, vida longa|insubordinação|144:17
Umabel|Deus acima de todas as coisas|obter a amizade de alguém|viagens, prazeres honestos, coração sensível|libertinagem|112:2
Iah-hel|Ser supremo|adquirir sabedoria|filósofos, retiro, modéstia|escândalo, luxo, divórcio|118:159
Anauel|Deus infinitamente bom|proteção contra acidentes, cura|comércio, bancos, engenho|loucura, gasto sem medida|2:11
Mehiel|Deus que dá vida a tudo|enfrentar adversidades, proteção contra feras|sábios, professores, oradores, literatura|falsos sábios|32:18
Damabiah|Deus, fonte de sabedoria|enfrentar sortilégios e ter êxito útil|mares, rios, fontes, marinheiros|tempestade, naufrágio|89:13
Manakel|Deus que mantém todas as coisas|acalmar a cólera de Deus|vegetação, animais da água, sonhos, doçura|más qualidades|37:22
Eiael|Deus, delícia dos filhos dos homens|ter consolo e sabedoria|ciência oculta, verdade, solidão|erro, preconceito|36:4
Habuhiah|Deus que dá com generosidade|manter a saúde e curar|agricultura, fecundidade, jardins|esterilidade, fome, peste|105:1
Rochel|Deus que tudo vê|achar o que se perdeu ou foi roubado|direito, costumes dos povos|disputa por testamentos e legados|15:5
Jabamiah|Verbe que produz todas as coisas|regenerar-se|geração dos seres, fenômenos da natureza, filosofia|ateísmo|Gênesis 1:1
Haiaiel|Deus, senhor do universo|confundir os maus e livrar da opressão|ferro, bravura, proteção|discórdia, traidores|108:30
Mumiah|Alfa e ômega|operações misteriosas, êxito em tudo|química, física, medicina, vida longa|desespero|114:7""".replace("Verbe que", "Verbo que")
    // nome|posto|forma|ofício|legiões
    private val D = """Bael|Rei, do leste|gato, sapo, homem, ou os três juntos, de voz rouca|invisibilidade|66
Agares|Duque, do leste|velho sereno sobre um crocodilo, com um falcão no punho|para quem corre, traz de volta quem fugiu, ensina línguas, derruba cargos, causa tremores|31
Vassago|Príncipe|de boa natureza, sem forma descrita|conta o passado e o futuro, acha o que está oculto ou perdido|26
Gamigin|Marquês|cavalo pequeno ou asno, depois forma humana|artes liberais, notícias dos mortos|30
Marbas|Presidente|leão, depois homem|responde sobre coisas ocultas, traz e cura doenças, artes mecânicas, muda formas|36
Valefar|Duque|leão com cabeça de homem|bom familiar, mas tenta a roubar|10
Amon|Marquês|lobo com cauda de serpente que solta fogo, depois homem com cabeça de corvo|conta passado e futuro, traz amor, reconcilia amigos e inimigos|40
Barbatos|Duque|vem com quatro reis e grandes tropas|entende a voz dos animais, abre tesouros encantados, reconcilia amigos e poderosos|30
Paimon|Rei, do noroeste|homem coroado sobre um dromedário, com músicos à frente|artes, ciências e segredos, dá dignidade e bons familiares|200
Buer|Presidente|o manuscrito dá só o signo de Sagitário|filosofia, lógica, virtudes das ervas, cura|50
Gusion|Duque|descrito só como um xenófilo, palavra obscura no texto|conta passado, presente e futuro, explica perguntas, reconcilia, dá honra|40
Sitri|Príncipe|rosto de leopardo e asas de grifo, depois humano e belo|paixão entre homens e mulheres|60
Beleth|Rei|em um cavalo pálido, com trombetas e música, furioso na chegada|amor entre homens e mulheres|85
Leraje|Marquês|arqueiro vestido de verde, com arco e aljava|batalhas, disputas, feridas de flecha|30
Eligos|Duque|belo cavaleiro com lança, estandarte e serpente|coisas ocultas, futuro das guerras, favor dos poderosos|60
Zepar|Duque|soldado de armadura vermelha|amor de mulheres por homens, esterilidade|26
Botis|Presidente e conde|víbora, depois humano com dentes grandes, dois chifres e espada|conta passado e futuro, reconcilia amigos e inimigos|60
Bathin|Duque|homem forte com cauda de serpente em um cavalo pálido|ervas e pedras preciosas, transporte súbito entre países|30
Saleos|Duque|soldado galante e coroado, em um crocodilo, em paz|amor entre homens e mulheres|30
Purson|Rei|homem com rosto de leão, víbora na mão, em um urso, com trombetas|coisas ocultas, tesouros, passado e futuro, a criação do mundo|22
Marax|Conde e presidente|touro com rosto de homem|astronomia e artes liberais, ervas e pedras, bons familiares|36
Ipos|Conde e príncipe|anjo com cabeça de leão, pés de ganso e cauda de lebre|conta passado e futuro, dá engenho e ousadia|36
Aim|Duque|homem belo de três cabeças: serpente, homem com duas estrelas e gato|incêndios, engenho, respostas sobre assuntos privados|26
Naberius|Marquês|corvo preto que voa em volta do círculo, de voz rouca|artes e ciências, sobretudo retórica, devolve honras perdidas|19
Glasya-Labolas|Presidente|cão com asas de grifo|ensina artes em um instante, autor de sangue derramado, invisibilidade, passado e futuro|36
Bune|Duque|dragão de três cabeças: cão, grifo e homem|riqueza, sabedoria, eloquência, move os mortos de lugar|30
Ronove|Marquês e conde|monstro|retórica, línguas, bons ajudantes, favor de amigos e inimigos|19
Berith|Duque|soldado de vermelho, coroa de ouro, cavalo vermelho|transforma metais em ouro, dá dignidade. O texto avisa que mente muito|26
Astaroth|Duque|anjo feio em um dragão, víbora na mão, hálito perigoso|passado, presente e futuro, segredos, artes liberais, a queda dos espíritos|40
Forneus|Marquês|grande monstro do mar|retórica, bom nome, línguas, ser amado por amigos e inimigos|29
Foras|Presidente|homem forte|ervas e pedras, lógica, ética, vida longa, achar o perdido|29
Asmoday|Rei|três cabeças: touro, homem e carneiro, cauda de serpente, em um dragão|aritmética, geometria, astronomia, ofícios manuais, tesouros, invisibilidade|72
Gaap|Presidente e príncipe|humano, à frente de quatro grandes reis|filosofia, artes liberais, amor ou ódio, transporte rápido|66
Furfur|Conde|cervo com cauda de fogo, depois anjo de voz rouca|amor entre casais, raios, trovões e tempestades. Só diz a verdade dentro do triângulo|26
Marchosias|Marquês|lobo com asas de grifo que solta fogo, depois homem|lutador forte, respostas verdadeiras, fiel|30
Stolas|Príncipe|corvo da noite, depois homem|astronomia, ervas e pedras preciosas|26
Phenex|Marquês|pássaro fênix com voz de criança, que canta|ciências, poesia|20
Halphas|Conde|pomba, de voz rouca|ergue torres, arma e envia guerreiros|26
Malphas|Presidente|corvo, depois homem de voz rouca|casas e torres, artesãos, desfaz planos de inimigos. Engana quem lhe faz sacrifício|40
Raum|Conde|corvo, depois homem|rouba tesouros de reis, destrói cidades e dignidades, passado e futuro, amor entre inimigos|30
Focalor|Duque|homem com asas de grifo|ventos, mares, naufrágios. Não fere se for proibido|3
Vepar|Duque|sereia|guia águas e navios, tempestades, feridas|29
Sabnock|Marquês|soldado armado com cabeça de leão, em um cavalo pálido|torres, castelos e cidades, feridas, bons familiares|50
Shax|Marquês|pomba, de voz rouca e sutil|tira a visão, a audição e o entendimento, rouba dinheiro de reis, acha o oculto. Mente fora do triângulo|30
Vine|Rei e conde|leão em um cavalo preto, com uma víbora|coisas ocultas, feiticeiros, passado e futuro, torres, tempestades|35
Bifrons|Conde|monstro, depois homem|astrologia, geometria, ervas, pedras e madeiras, muda os mortos de lugar|6
Vual|Duque|dromedário, depois homem, fala egípcio imperfeito|amor de mulheres, passado e futuro, amizade entre inimigos|37
Haagenti|Presidente|touro com asas de grifo, depois homem|sabedoria, metais em ouro, água em vinho e vinho em água|33
Procel|Duque|anjo|geometria e artes liberais, som de águas, aquece águas|48
Furcas|Cavaleiro|velho cruel de barba longa, em um cavalo pálido, com arma afiada|filosofia, astronomia, retórica, lógica, quiromancia, piromancia|20
Balam|Rei|três cabeças: touro, homem e carneiro, olhos de fogo, em um urso|passado, presente e futuro, invisibilidade, engenho|40
Alloces|Duque|soldado com rosto de leão vermelho, em um grande cavalo|astronomia e artes liberais, bons familiares|36
Caim|Presidente|tordo, depois homem com espada|voz dos pássaros, dos animais e das águas, o futuro, bom debatedor|30
Murmur|Duque e conde|soldado coroado sobre um grifo, com trombetas à frente|filosofia, faz as almas responderem perguntas|30
Orobas|Príncipe|cavalo, depois homem|passado, presente e futuro, dignidades, favor de todos. Fiel, não engana|20
Gemory|Duque|mulher bela com coroa de duquesa na cintura, em um camelo|passado, presente e futuro, tesouros, amor de mulheres|26
Ose|Presidente|leopardo, depois homem|artes liberais, segredos, muda a forma das pessoas|3
Amy|Presidente|fogo em chamas, depois homem|astrologia e artes liberais, bons familiares, tesouros|36
Orias|Marquês|leão em um cavalo forte, cauda de serpente, duas serpentes na mão|virtudes das estrelas, mansões dos planetas, dignidades, favor|30
Vapula|Duque|leão com asas de grifo|ofícios manuais, filosofia e ciências|36
Zagan|Rei e presidente|touro com asas de grifo, depois homem|engenho, água em vinho, metais em moedas, faz sábio o tolo|33
Valac|Presidente|menino com asas de anjo em um dragão de duas cabeças|tesouros ocultos, onde há serpentes|30
Andras|Marquês|anjo com cabeça de corvo, em um lobo preto, com espada|semeia discórdia. O texto o trata como perigoso para quem o chama|30
Flauros|Duque|leopardo, depois homem de olhos de fogo|passado, presente e futuro, a criação, destrói inimigos. Mente fora do triângulo|36
Andrealphus|Marquês|pavão ruidoso, depois homem|geometria, medidas, astronomia, muda pessoas em pássaros|30
Cimeies|Marquês|soldado valente em um cavalo preto|gramática, retórica, lógica, tesouros e coisas perdidas|20
Amduscias|Duque|unicórnio, depois homem|música sem músicos à vista, inclina as árvores, bons familiares|29
Belial|Rei|anjo belo em um carro de fogo, de voz agradável|distribui cargos, favor de amigos e inimigos. Pede oferendas e engana|80
Decarabia|Marquês|estrela no pentáculo, depois homem|ervas e pedras preciosas, imagens de pássaros que voam e cantam|30
Seere|Príncipe|homem belo em um cavalo alado|vai e volta em um instante, leva e traz coisas, revela roubos e tesouros|26
Dantalion|Duque|homem com muitos rostos, um livro na mão direita|artes e ciências, conhece e muda pensamentos, amor, mostra pessoas em visão|36
Andromalius|Conde|homem com uma serpente na mão|traz de volta o ladrão e o que foi roubado, descobre a maldade, tesouros|36"""
    val ANJOS by PorIdioma { val en = Ingles.ANJOS.lines(); A.lines().mapIndexed { i, l -> val p = l.split('|'); val t = if (Idioma.en) en[i].split('|') else p.subList(1, 5); Entidade(true, i + 1, p[0], t[0], "", t[1], t[2], t[3], if (Idioma.en) p[5].replace("Gênesis", "Genesis") else p[5]) } }
    val DAEMONS by PorIdioma { val en = Ingles.DAEMONS.lines(); D.lines().mapIndexed { i, l -> val p = l.split('|'); val t = if (Idioma.en) en[i].split('|') else p.subList(1, 4); Entidade(false, i + 1, p[0], t[0], t[1], t[2], tr("${p[4]} legiões", "${p[4]} legions"), "", "") } }
    fun acha(id: String): Entidade? = id.drop(1).toIntOrNull()?.let { n -> (if (id[0] == 'a') ANJOS else DAEMONS).getOrNull(n - 1) }
    fun posto(e: Entidade) = POSTOS.first { e.titulo.startsWith(it.nome) }

    private fun asc(ms: Long, lat: Double, lon: Double, e: Escola) = Ceu.volta(Ceu.ascendente(ms, lat, lon) - if (e.sideral) Astros.ayanamsa(ms) else 0.0)
    private fun anjoEm(g: Double) = ANJOS[(g / 5).toInt().coerceIn(0, 71)]
    /** De dia valem os 36 primeiros; com o Sol abaixo do horizonte, os 36 seguintes. */
    fun daemonEm(g: Double, dia: Boolean) = DAEMONS[(g / 10).toInt().coerceIn(0, 35) + if (dia) 0 else 36]
    fun dia(ms: Long, lat: Double, lon: Double) = Ceu.sol(ms, lat, lon).altura > -0.833
    fun anjoNascente(ms: Long, lat: Double, lon: Double, e: Escola) = anjoEm(asc(ms, lat, lon, e))
    fun anjoDoSol(ms: Long, e: Escola) = anjoEm(Astros.lon(Astro.SOL, ms, e))
    /** Contagem usual: 20 minutos para cada um, a partir da meia-noite do relógio. */
    fun anjoDaHora(ms: Long, z: ZoneId) = ANJOS[Instant.ofEpochMilli(ms).atZone(z).let { it.hour * 60 + it.minute } / 20]
    fun daemonNascente(ms: Long, lat: Double, lon: Double, e: Escola) = daemonEm(asc(ms, lat, lon, e), dia(ms, lat, lon))
    fun daemonDoSol(ms: Long, lat: Double, lon: Double, e: Escola) = daemonEm(Astros.lon(Astro.SOL, ms, e), dia(ms, lat, lon))
    /** Carta do decanato que nasce, e a do decanato onde está a Lua. */
    fun cartaNascente(ms: Long, lat: Double, lon: Double, e: Escola) = Taro.doDecanato((asc(ms, lat, lon, e) / 10).toInt().coerceIn(0, 35))
    fun cartaDaLua(ms: Long, e: Escola) = Taro.doDecanato((Astros.lon(Astro.LUA, ms, e) / 10).toInt().coerceIn(0, 35))

    fun ceu(x: Entidade, ms: Long, z: ZoneId, lat: Double, lon: Double, e: Escola): CeuEntidade { val f = { t: Long -> asc(t, lat, lon, e) }; fun em(g: Double) = Ceu.volta(g - x.ini) < x.graus
        // Perto dos polos o ascendente dá saltos: melhor não prometer horário.
        val firme = abs(lat) < 60; val agora = em(f(ms)); val nasce = if (!firme) null else Ceu.quando(ms, x.ini, 240_000, f); val fim = if (firme && agora) Ceu.quando(ms, (x.ini + x.graus) % 360, 240_000, f) else null
        val s = { t: Long -> Astros.lon(Astro.SOL, t, e) }; val comSol = em(s(ms)); val de = Ceu.quando(if (comSol) ms - 12 * 86_400_000L else ms, x.ini, 86_400_000, s); val ate = Ceu.quando(de, (x.ini + x.graus) % 360, 86_400_000, s); fun d(t: Long) = Instant.ofEpochMilli(t).atZone(z).toLocalDate()
        return CeuEntidade(agora, nasce, fim, comSol, d(de), d(ate), Astro.entries.filter { it in e.astros && em(Astros.lon(it, ms, e)) }) }
}
