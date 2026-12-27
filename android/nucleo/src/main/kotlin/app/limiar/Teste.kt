package app.limiar

import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin

/** O que a pessoa pode comparar nela mesma. O lado de cada noite é sorteado. */
enum class Pergunta(val nome: String, val a: String, val b: String, val explica: String, val cego: Boolean = false) {
    SOM("O som funciona em mim?", "Com som", "Sem som", "Em metade das noites, o app fica mudo depois do treino e não avisa. Assim, a sua expectativa não influencia.", true),
    VOZ("Minha voz ou o som pronto?", "Minha voz", "Som pronto", "Troca só o sinal. O resto da noite é igual."),
    HORA("Sinais mais cedo ou mais tarde?", "Após 4 horas", "Após 6 horas", "Mais cedo toca mais vezes. Mais tarde protege o sono."),
    JEITO("Madrugada ou noite inteira?", "Madrugada", "Sinais no REM", "A madrugada segue o limite de 2 por semana."),
    LUZ("A luz funciona em mim?", "Com luz", "Só com som", "A luz aparece sempre no treino. Em metade das noites, a máscara fica apagada durante o sono e o app não avisa.", true)
}

object Teste {
    const val MINIMO = 8
    /** Lado da noite [i]: 0 ou 1. Em blocos de 4 noites, cada lado aparece 2 vezes. */
    fun lado(semente: Long, i: Int): Int = java.util.SplittableRandom(semente * 1_000_003 + i / 4).let { r -> listOf(0, 0, 1, 1).map { it to r.nextLong() } }.sortedBy { it.second }[i % 4].first

    data class Placar(val noites: Int, val lucidos: Int) {
        val porSemana get() = if (noites == 0) 0.0 else 7.0 * lucidos / noites
        /** Faixa de 90% para a taxa por semana. */
        fun faixa(): Pair<Double, Double> {
            // Posterior Gama(0,5 + lúcidos; 3 + noites), integrada em x = y² para fugir do pico no zero.
            val f = .5 + lucidos; val t = 3.0 + noites; val topo = kotlin.math.sqrt((f + 12 * kotlin.math.sqrt(f) + 12) / t); val n = 4000
            val p = DoubleArray(n) { val y = (it + .5) / n * topo; exp((2 * f - 1) * ln(y) - t * y * y) }; val s = p.sum(); var ac = 0.0; var lo = 0.0; var hi = 0.0
            for (i in 0 until n) { val y = (i + .5) / n * topo; if (ac < .05 * s) lo = y * y; if (ac < .95 * s) hi = y * y; ac += p[i] }
            return lo * 7 to hi * 7
        }
    }
    /** Chance de a taxa de [a] ser maior que a de [b], de 0 a 1. */
    fun chance(a: Placar, b: Placar): Double {
        val x = .5 + a.lucidos; val y = .5 + b.lucidos; val corte = (3.0 + a.noites) / (6.0 + a.noites + b.noites); val n = 4000
        val l = DoubleArray(n) { val q = (it + .5) / n * Math.PI / 2; (2 * x - 1) * ln(sin(q)) + (2 * y - 1) * ln(cos(q)) }; val m = l.max(); var acima = 0.0; var tudo = 0.0
        for (i in 0 until n) { val v = exp(l[i] - m); tudo += v; if (sin((i + .5) / n * Math.PI / 2).pow(2) > corte) acima += v }
        return acima / tudo
    }
    enum class Veredito { CEDO, NADA, INDICIO, FORTE }
    /** Limites simulados em detector/poder.py: com lados iguais, "forte" engana em perto de 1 em 10 testes de 60 noites por lado. */
    fun veredito(a: Placar, b: Placar): Pair<Veredito, Int> {
        val c = chance(a, b); val lado = if (c >= .5) 0 else 1; val f = maxOf(c, 1 - c)
        return (if (minOf(a.noites, b.noites) < MINIMO) Veredito.CEDO else if (f > .99) Veredito.FORTE else if (f > .95) Veredito.INDICIO else Veredito.NADA) to lado
    }
}

/** Procura o que se repete nos relatos: bons avisos de que se está sonhando. */
object Avisos {
    private val COMUNS = ("para como mais muito muita muitos muitas quando onde estava estavam estou esta este esse essa isso isto aquele aquela aquilo depois antes então entao tinha tinham havia sobre entre dentro fora também tambem porque algo alguma alguém alguem coisa coisas tudo todo toda todos todas nada " +
        "minha minhas meus nosso nossa dele dela deles delas eles elas você voce vocês eram seria fosse foram fiquei ficou ficava indo pela pelo pelas pelos mesmo mesma ainda agora aqui assim cada desde fazer fazendo feito foi gente hora lado lembro lembrei parecia parece pessoa pessoas pouco qual quem quase sempre " +
        "sonho sonhos sonhei sonhando sonhar acordei acordar acordado acordada dormir dormindo noite tive tinha comecei começou comecou outro outra outros outras apareceu aparecia seus suas tentei queria podia estar minutos momento vezes parte lugar umas algum disse falou fala falando olhei olhando cheguei chegou saindo entrei entrou andando").split(' ').toSet()
    /** Palavras em 2 relatos ou mais, das mais frequentes para as menos. */
    fun achar(textos: List<String>, quantas: Int = 8): List<Pair<String, Int>> {
        val conta = HashMap<String, Int>(); val forma = HashMap<String, HashMap<String, Int>>()
        for (t in textos) {
            val vistas = HashSet<String>()
            for (p in Regex("[\\p{L}]{4,}").findAll(t.lowercase())) { if (p.value in COMUNS) continue; val raiz = p.value.removeSuffix("s"); if (raiz in COMUNS) continue; vistas += raiz; forma.getOrPut(raiz) { HashMap() }.merge(p.value, 1, Int::plus) }
            vistas.forEach { conta.merge(it, 1, Int::plus) }
        }
        return conta.filterValues { it >= 2 }.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).take(quantas).map { (r, n) -> forma.getValue(r).maxByOrNull { it.value }!!.key to n }
    }
}

/** Ajusta a exigência do detector ao corpo da pessoa, usando as fases do Samsung Health como referência. */
object Calibragem {
    const val NOITES = 5
    data class Resultado(val limiar: Double, val acerto: Double, val acertoAtual: Double, val minutos: Double)
    /** [pares]: chance de REM do app e se o Samsung marcou REM, só nas horas em que o sinal pode tocar. */
    fun achar(pares: List<Pair<Double, Boolean>>, noites: Int, atual: Double): Resultado? {
        if (noites < NOITES || pares.none { it.second }) return null
        fun mede(l: Double) = pares.filter { it.first > l }.let { p -> (if (p.isEmpty()) 0.0 else p.count { it.second } / p.size.toDouble()) to p.size / 2.0 / noites }
        val agora = mede(atual).first
        val m = (10..35).map { it * .02 }.map { l -> mede(l).let { Resultado(l, it.first, agora, it.second) } }.filter { it.minutos >= 30 }.maxByOrNull { it.acerto } ?: return null
        return m
    }
}
