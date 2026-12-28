package app.rumo

import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.*
import android.speech.RecognizerIntent
import android.view.Gravity
import android.widget.*
import java.security.SecureRandom
import java.time.*

/** Modo ritual, melhor momento, oráculo, diário e eclipses, em listas. */
class Praticas : Lista() {
    private fun altar(t: String) = startActivity(Intent(this, Altar::class.java).putExtra("t", t))
    private fun avisa(t: String) = Toast.makeText(this, t, Toast.LENGTH_LONG).show()
    private fun hora(ms: Long) = Instant.ofEpochMilli(ms).atZone(z).let { "%02d:%02d".format(it.hour, it.minute) }
    private fun quando(ms: Long): String { val d = Instant.ofEpochMilli(ms).atZone(z).toLocalDate(); val h = LocalDate.now(z); return (when (d) { h -> "hoje"; h.plusDays(1) -> "amanhã"; else -> "${SEMANA[d.dayOfWeek.value]} ${d.dayOfMonth}/${d.monthValue}" }) + " às ${hora(ms)}" }
    private fun ceu(ms: Long) = Diario.carimbo(ms, z, cfg.lat, cfg.lon, cfg.escola)
    override fun telas() { val agora = System.currentTimeMillis(); when (tela.substringBefore(':')) {
        "vela" -> { titulo("Modo ritual"); nota(ceu(agora)); item("Acender", "${cfg.minutosRitual} minutos", forte = true) { altar("vela") }; item("Tempo", "${cfg.minutosRitual} min") { numero("Minutos", cfg.minutosRitual, 5, 5..124, { "$it min" }) { v -> muda { cfg.minutosRitual = v } } }; nota("O relógio vibra no começo, no meio e no fim.") }
        "momento" -> { val i = tela.substringAfter(':', ""); if (i.isEmpty()) { titulo("Melhor momento"); Intencao.entries.forEach { n -> item(n.nome) { vai("momento:$n") } }; val l = cfg.lembretes.filter { it.quando > agora }.sortedBy { it.quando }; if (l.isNotEmpty()) nota("Avisos marcados. Toque para tirar."); l.forEach { x -> item(x.titulo, quando(x.quando), true) { muda { cfg.lembretes = cfg.lembretes - x } } } } else momento(Intencao.valueOf(i), agora) }
        "oraculo" -> { titulo("Oráculo"); item("Carta do dia", forte = true) { altar("dia") }; item("Tirar uma carta") { altar("carta") }; item("Tirar uma runa") { altar("runa") }; item("Pêndulo", "sim ou não") { altar("pendulo") }; nota(Oraculo.NOTA) }
        "diario" -> { titulo("Diário"); item("Falar", forte = true) { falar() }; item("Escrever") { vai("escrever") }; val l = loja.diario().paginas; if (l.isEmpty()) nota("Cada anotação guarda a Lua, a hora e a mansão do momento. Fica só neste relógio."); l.take(60).forEach { x -> item(x.texto.take(60), quando2(x.quando)) { vai("pagina:${x.quando}") } } }
        "escrever" -> { titulo("Escrever"); val e = EditText(this).apply { hint = "o que você viveu"; textSize = 16f; gravity = Gravity.CENTER; setTextColor(Cores.CLARO); setHintTextColor(Cores.FRACO) }; lista.addView(e, LinearLayout.LayoutParams(-1, -2)); item("Salvar", forte = true) { if (poe(e.text.toString())) finish() } }
        "pagina" -> { val x = loja.diario().paginas.firstOrNull { it.quando == tela.substringAfter(':').toLong() } ?: return finish(); titulo(quando2(x.quando)); nota(x.texto); (lista.getChildAt(lista.childCount - 1) as TextView).apply { textSize = 16f; setTextColor(Cores.CLARO) }; nota(x.ceu); item("Apagar") { loja.guarda(loja.diario().apply { apaga(x.quando) }); finish() } }
        "eclipses" -> { titulo("Eclipses"); Eclipses.proximos(agora, 10).forEach { e -> val t = if (e.solar) e.auge(cfg.lat, cfg.lon) else e.quando; val d = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(z), Instant.ofEpochMilli(t).atZone(z).toLocalDate()); item(e.nome, "${if (d == 0L) "hoje" else if (d == 1L) "amanhã" else "faltam $d dias"}, ${data(t)}", bola = if (e.solar) Cores.SOL else Cores.LUA) { vai("eclipse:${e.quando}") } }; nota(Eclipses.FONTE) }
        "eclipse" -> { val e = Eclipses.TODOS.first { it.quando == tela.substringAfter(':').toLong() }; val t = if (e.solar) e.auge(cfg.lat, cfg.lon) else e.quando; titulo(e.nome); nota("${data(t)}, auge às ${hora(t)}"); nota(e.daqui(cfg.lat, cfg.lon).replaceFirstChar(Char::uppercase) + "."); val marcado = cfg.lembretes.any { it.titulo == e.nome && it.quando == t - 3_600_000 }; if (t - 3_600_000 > agora) item("Avisar 1 hora antes", if (marcado) "ligado" else "desligado", marcado) { marca(t - 3_600_000, e.nome, marcado) }; if (e.solar) nota("Nunca olhe para o Sol sem filtro próprio, nem durante o eclipse.") }
        else -> finish() } }
    private fun data(ms: Long) = Instant.ofEpochMilli(ms).atZone(z).let { "${it.dayOfMonth}/${"%02d".format(it.monthValue)}/${it.year}" }
    private fun quando2(ms: Long) = "${data(ms)} ${hora(ms)}"
    private fun momento(n: Intencao, agora: Long) { titulo(n.nome); val l = Momentos.proximos(n, agora, z, cfg.lat, cfg.lon); if (l.isEmpty()) nota("Sem horas boas nos próximos dias."); l.forEach { m -> val h = m.hora; val t = maxOf(h.ini, agora); val on = cfg.lembretes.any { it.quando == h.ini && it.titulo == "${n.nome}: agora" }
            item((if (h.ini <= agora) "agora, até ${hora(h.fim)}" else quando(t)), "hora ${Magia.doPlaneta(h.planeta)}" + (if (m.forca == 2) ", dia e Lua certos" else ", só a hora") + if (on) ", aviso ligado" else "", if (h.ini <= agora) null else on, Desenho.corDe(h.planeta)) { if (h.ini > agora) marca(h.ini, "${n.nome}: agora", on) else vai("vela") } }
        nota("Toque para o relógio avisar na hora."); nota("${n.fonte} ${Rituais.FONTE}") }
    private fun marca(t: Long, nome: String, tira: Boolean) { val agora = System.currentTimeMillis(); if (!tira && android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        // O celular não conhece estes lembretes, então quem avisa é o relógio.
        muda { val l = cfg.lembretes.filter { it.quando > agora && !(it.quando == t && it.titulo == nome) }; cfg.lembretes = if (tira) l else l + Lembrete(t, nome) }; avisa(if (tira) "Aviso retirado" else "Vou avisar ${quando(t)}") }
    private fun falar() = try { startActivityForResult(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR").putExtra(RecognizerIntent.EXTRA_PROMPT, "Conte o que aconteceu"), 9) } catch (e: ActivityNotFoundException) { avisa("Este relógio não tem ditado. Use Escrever.") }
    @Deprecated("") override fun onActivityResult(c: Int, r: Int, d: Intent?) { @Suppress("DEPRECATION") super.onActivityResult(c, r, d); if (c == 9 && r == RESULT_OK) d?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let(::poe) }
    private fun poe(s: String): Boolean { if (s.isBlank()) return false; val t = System.currentTimeMillis(); loja.guarda(loja.diario().apply { poe(Pagina24(t, s.trim(), ceu(t))) }); avisa("Guardado"); return true }
    companion object { private val SEMANA = listOf("", "seg", "ter", "qua", "qui", "sex", "sáb", "dom"); internal val sorte = SecureRandom() }
}
