package app.rumo

import org.json.*
import java.time.*

/** Feriados nacionais. Estaduais e municipais não entram. */
object Feriados {
    fun pascoa(a: Int): LocalDate { val b = a % 19; val c = a / 100; val d = a % 100; val e = c / 4; val f = c % 4; val g = (c + 8) / 25; val h = (c - g + 1) / 3; val i = (19 * b + c - e - h + 15) % 30; val k = d / 4; val l = d % 4; val m = (32 + 2 * f + 2 * k - i - l) % 7; val n = (b + 11 * i + 22 * m) / 451; val x = i + m - 7 * n + 114; return LocalDate.of(a, x / 31, x % 31 + 1) }
    fun doAno(a: Int) = (listOf(LocalDate.of(a, 1, 1) to tr("Ano-Novo", "New Year's Day"), pascoa(a).minusDays(2) to tr("Sexta-feira Santa", "Good Friday"), LocalDate.of(a, 4, 21) to tr("Tiradentes", "Tiradentes Day"), LocalDate.of(a, 5, 1) to tr("Dia do Trabalho", "Labor Day"), LocalDate.of(a, 9, 7) to tr("Independência", "Independence Day"), LocalDate.of(a, 10, 12) to tr("N. Sra. Aparecida", "Our Lady Aparecida"), LocalDate.of(a, 11, 2) to tr("Finados", "All Souls' Day"), LocalDate.of(a, 11, 15) to tr("Proclamação da República", "Republic Day"), LocalDate.of(a, 11, 20) to tr("Consciência Negra", "Black Awareness Day"), LocalDate.of(a, 12, 25) to tr("Natal", "Christmas"))).sortedBy { it.first }
    fun nome(d: LocalDate) = doAno(d.year).firstOrNull { it.first == d }?.second
    fun proximo(d: LocalDate) = (doAno(d.year) + doAno(d.year + 1)).first { it.first >= d }
    /** Quinto dia útil. Sábado conta, domingo e feriado nacional não. */
    fun quintoUtil(m: YearMonth) = (1..m.lengthOfMonth()).map(m::atDay).filter { it.dayOfWeek != DayOfWeek.SUNDAY && nome(it) == null }[4]
    /** Próximo pagamento: [dia] do mês, ou 0 para o quinto dia útil. */
    fun pagamento(d: LocalDate, dia: Int): LocalDate { fun no(m: YearMonth) = if (dia == 0) quintoUtil(m) else m.atDay(minOf(dia, m.lengthOfMonth()))
        val m = YearMonth.from(d); return no(m).takeIf { it >= d } ?: no(m.plusMonths(1)) }
}

/** Horário combinado, em minutos desde a meia-noite. Turno da noite: a saída fica menor que a entrada. */
data class Turno(val entrada: Int, val almoco: Int, val volta: Int, val saida: Int, val dias: Set<Int>, val tolera: Boolean) {
    private fun depois(x: Int) = if (x < entrada) x + 1440 else x
    val a = depois(almoco); val v = depois(volta); val s = depois(saida)
    val pausa = (v - a).coerceAtLeast(0); val jornada = (s - entrada - pausa).coerceAtLeast(0)
    fun trabalha(d: LocalDate) = d.dayOfWeek.value in dias && Feriados.nome(d) == null
}
/** Situação do dia. [previsao] em minutos do dia, ou null se ainda não entrou ou já saiu. */
data class Situacao(val feito: Int, val falta: Int, val dentro: Boolean, val previsao: Int?, val volta: Int?, val proximo: String)

/** Batidas de ponto por dia, com a hora da última mudança, para juntar celular e relógio sem perder nada. */
class Ponto(texto: String = "{}") {
    private val j = JSONObject(texto)
    fun texto() = j.toString()
    fun batidas(d: LocalDate): List<Int> = j.optJSONObject("$d")?.getJSONArray("m")?.let { a -> List(a.length()) { a.getInt(it) } } ?: emptyList()
    fun poe(d: LocalDate, m: List<Int>, agora: Long) { j.put("$d", JSONObject().put("t", agora).put("m", JSONArray(m.sorted()))) }
    fun bate(q: LocalDateTime, t: Turno, agora: Long) { val (d, m) = dia(q, t); val b = batidas(d); if (m !in b) poe(d, b + m, agora) }
    fun junta(o: Ponto): Boolean { var mudou = false; o.j.keySet().toList().forEach { k -> val n = o.j.getJSONObject(k); if (n.getLong("t") > (j.optJSONObject(k)?.optLong("t") ?: -1)) { j.put(k, n); mudou = true } }; return mudou }
    fun dias() = j.keySet().map(LocalDate::parse).filter { batidas(it).isNotEmpty() }.sortedDescending()
    /** Em turno que vira a noite, a madrugada ainda pertence ao dia anterior. */
    fun dia(q: LocalDateTime, t: Turno): Pair<LocalDate, Int> { val m = q.hour * 60 + q.minute; val h = q.toLocalDate(); return if (t.s > 1440 && m < t.s - 1440 + 240 && m < t.entrada) h.minusDays(1) to m + 1440 else h to m }
    fun situacao(q: LocalDateTime, t: Turno): Situacao { val (d, m) = dia(q, t); val b = batidas(d); val dentro = b.size % 2 == 1; val feito = feito(b, m); val alvo = if (t.trabalha(d)) t.jornada else 0; val falta = alvo - feito
        val volta = if (b.size == 2 && falta > 0) b[1] + t.pausa else null
        val prev = when { b.isEmpty() -> null; dentro -> m + falta.coerceAtLeast(0) + if (b.size == 1 && feito < t.a - t.entrada) t.pausa else 0; volta != null -> maxOf(m, volta) + falta; else -> null }
        return Situacao(feito, falta, dentro, prev, volta, when { b.isEmpty() -> tr("Entrada", "Clock in"); b.size == 1 -> if (feito >= t.jornada) tr("Saída", "Clock out") else tr("Saída para o almoço", "Out for lunch"); b.size == 2 -> tr("Volta do almoço", "Back from lunch"); dentro -> tr("Saída", "Clock out"); else -> tr("Entrada extra", "Extra entry") }) }
    /** Saldo do dia já fechado. A lei desconsidera até 5 minutos por batida e 10 por dia (CLT, art. 58, § 1º). */
    fun saldo(d: LocalDate, t: Turno): Int? { val b = batidas(d); if (b.isEmpty() || b.size % 2 == 1) return null; val x = feito(b, 0) - if (t.trabalha(d)) t.jornada else 0; return if (t.tolera && t.trabalha(d) && kotlin.math.abs(x) <= 10) 0 else x }
    fun saldoMes(m: YearMonth, hoje: LocalDate, t: Turno) = dias().filter { YearMonth.from(it) == m && it < hoje }.sumOf { saldo(it, t) ?: 0 }
    private fun feito(b: List<Int>, m: Int) = b.chunked(2).sumOf { if (it.size == 2) it[1] - it[0] else maxOf(0, m - it[0]) }
}
fun hm(m: Int) = "%02d:%02d".format((m / 60) % 24, m % 60)
fun dur(m: Int): String { val a = kotlin.math.abs(m); return (if (m < 0) "-" else "") + if (a < 60) "$a min" else "${a / 60} h" + if (a % 60 > 0) " ${a % 60} min" else "" }
