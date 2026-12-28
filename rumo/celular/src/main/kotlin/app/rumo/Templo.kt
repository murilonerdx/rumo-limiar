package app.rumo

import android.app.*
import android.content.*
import android.graphics.*
import android.os.*
import android.view.*
import android.widget.*
import org.json.*
import java.security.SecureRandom
import java.time.*
import kotlin.math.ceil

/** O ritual em andamento. Fica guardado: sair do app não perde as cartas. */
class Rito(texto: String = "{}") { private val j = JSONObject(texto); fun texto() = j.toString()
    val ativo get() = ini > 0
    var ini get() = j.optLong("ini"); set(v) { j.put("ini", v) }
    var minutos get() = j.optInt("min", 15); set(v) { j.put("min", v) }
    var tema: String get() = j.optString("tema"); set(v) { j.put("tema", v) }
    var entidade: String get() = j.optString("ent"); set(v) { j.put("ent", v) }
    var tiragem get() = j.optInt("tir", -1); set(v) { j.put("tir", v) }
    /** Cada carta: número e se saiu invertida. */
    var cartas: List<Pair<Int, Boolean>> get() = j.optJSONArray("c")?.let { a -> List(a.length()) { a.getInt(it).let { n -> n / 2 to (n % 2 == 1) } } } ?: emptyList(); set(v) { j.put("c", JSONArray(v.map { it.first * 2 + if (it.second) 1 else 0 })) }
    companion object { private val sorte = SecureRandom()
        private fun p(c: Context) = c.getSharedPreferences("rito", Context.MODE_PRIVATE)
        fun abre(c: Context) = Rito(p(c).getString("r", null) ?: "{}")
        fun guarda(c: Context, r: Rito) { p(c).edit().putString("r", r.texto()).apply() }
        fun invertidas(c: Context) = p(c).getBoolean("inv", true); fun invertidas(c: Context, v: Boolean) { p(c).edit().putBoolean("inv", v).apply() }
        /** Sem repetir as que já saíram. */
        fun sorteia(c: Context, fora: List<Int>): Pair<Int, Boolean>? { val l = (0..77).filter { it !in fora }; if (l.isEmpty()) return null; return l[sorte.nextInt(l.size)] to (invertidas(c) && sorte.nextInt(4) == 0) }
        /** Carta tirada no relógio: entra no ritual aberto aqui, ou fica como a última carta. */
        fun doRelogio(c: Context, t: String) { val n = t.toIntOrNull() ?: return; if (n !in 0..155) return; val x = n / 2 to (n % 2 == 1); p(c).edit().putInt("ultima", n).putLong("quando", System.currentTimeMillis()).apply(); val r = abre(c); if (r.ativo && r.tiragem < 0 && r.cartas.none { it.first == x.first }) { r.cartas += x; guarda(c, r) }; Loja.versao++ }
        fun ultima(c: Context): Triple<Int, Boolean, Long>? = p(c).getInt("ultima", -1).let { if (it < 0) null else Triple(it / 2, it % 2 == 1, p(c).getLong("quando", 0)) } }
}

/** Ritual no celular: vela, cartas com significado, anjos e espíritos, e o céu do momento. */
class Templo : Pagina() {
    private val mao = Handler(Looper.getMainLooper()); private var vivos = ArrayList<() -> Unit>(); private val pilha = ArrayList<() -> Unit>(); internal lateinit var rito: Rito; private var vista = 0; private var aviso = 0
    private val agora get() = System.currentTimeMillis()
    override fun onCreate(s: Bundle?) { super.onCreate(s); loja = Loja(this); cfg = loja.config(); rito = Rito.abre(this); if (rito.ini == 0L && !rito.texto().contains("min")) rito.minutos = cfg.minutosRitual; window.statusBarColor = Cores.FUNDO; window.navigationBarColor = Cores.FUNDO
        if (Build.VERSION.SDK_INT >= 33) onBackInvokedDispatcher.registerOnBackInvokedCallback(0) { recua() }
        when (intent.getStringExtra("t")) { "taro" -> vai { baralho() }; "anjos" -> vai { entidades(true) }; "daemons" -> vai { entidades(false) }; "ceu" -> vai { ceuAgora() }; "ritual" -> vai { ritual() }; else -> vai { inicio() } } }
    override fun onResume() { super.onResume(); vista = Loja.versao; val g = Rito.abre(this); if (g.texto() != rito.texto() && g.ativo) { rito = g; refaz() }; mao.post(relogio) }
    override fun onPause() { super.onPause(); mao.removeCallbacksAndMessages(null) }
    private val relogio = object : Runnable { override fun run() { if (Loja.versao != vista) { vista = Loja.versao; if (rito.ativo) rito = Rito.abre(this@Templo); refaz() }; vivos.toList().forEach { it() }; mao.postDelayed(this, 1000 - agora % 1000) } }
    private fun guarda() = Rito.guarda(this, rito)
    private fun vai(f: () -> Unit) { pilha += f; mostra(f, 0) }
    private fun mostra(f: () -> Unit, y: Int) { nova(); f(); vivos.toList().forEach { it() }; if (y > 0) (lista.parent as ScrollView).let { v -> v.post { v.scrollTo(0, y) } } }
    private fun refaz() { pilha.lastOrNull()?.let { mostra(it, (lista.parent as ScrollView).scrollY) } }
    private fun recua() { if (pilha.size < 2) finish() else { pilha.removeAt(pilha.size - 1); mostra(pilha[pilha.size - 1], 0) } }
    @Deprecated("") override fun onBackPressed() = recua()
    private fun nova() { vivos = ArrayList(); lista = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(px(16), px(12), px(16), px(28)) }; setContentView(ScrollView(this).apply { isFillViewport = true; setBackgroundColor(Cores.FUNDO); fitsSystemWindows = true; addView(lista) }) }

    // Início
    internal fun inicio() { titulo("Ritual"); val c = cartao(); if (rito.ativo) { texto("Ritual em andamento", 19f, onde = c, forte = true); botao("Voltar ao ritual", true, c) { vai { ritual() } } } else { texto("Vela, cartas, entidade e o céu do momento, em uma tela só.", onde = c); botao("Preparar um ritual", true, c) { vai { prepara() } } }
        val t = cartao("Tarô"); botao("Tirar cartas", false, t) { vai { tiragens() } }; botao("As 78 cartas", false, t) { vai { baralho() } }; Rito.ultima(this)?.let { (i, inv, q) -> linha("Tirada no relógio", Oraculo.CARTAS[i].nome + if (inv) "\ninvertida" else "", t) { vai { carta(i, inv) } }; nota("Em ${dataHora(q)}.", t) }
        val e = cartao("Entidades"); botao("Os 72 anjos", false, e) { vai { entidades(true) } }; botao("Os 72 daemons", false, e) { vai { entidades(false) } }; botao("Quem rege agora", false, e) { vai { ceuAgora() } }
        val d = loja.diario().paginas; if (d.isNotEmpty()) { val p = cartao("Meus rituais"); d.sortedByDescending { it.quando }.take(20).forEach { x -> linha(dataHora(x.quando), x.texto.lineSequence().first().take(40), p) { AlertDialog.Builder(this).setTitle(dataHora(x.quando)).setMessage("${x.texto}\n\n${x.ceu}").setPositiveButton("Fechar", null).setNegativeButton("Apagar") { _, _ -> loja.guarda(loja.diario().apply { apaga(x.quando) }); refaz() }.show() } } }
        nota(Oraculo.NOTA) }

    // Ritual
    private fun nomeEntidade(id: String) = Entidades.acha(id)?.let { "${it.nome}, ${if (it.anjo) "anjo" else "daemon"} ${it.numero}" } ?: "nenhuma"
    internal fun prepara() { titulo("Preparar"); val c = cartao(); linha("Intenção", rito.tema.ifEmpty { "escrever" }, c) { digita("Para que é este ritual?", rito.tema) { rito.tema = it; guarda(); refaz() } }
        val m = listOf(5, 10, 15, 20, 30, 45, 60); linha("Tempo", "${rito.minutos} minutos", c) { escolhe("Tempo", m.map { "$it minutos" }, m.indexOf(rito.minutos)) { rito.minutos = m[it]; guarda(); refaz() } }
        linha("Entidade", nomeEntidade(rito.entidade), c) { escolhe("Entidade", listOf("Nenhuma", "Escolher um anjo", "Escolher um daemon", "Ver quem rege agora"), -1) { when (it) { 0 -> { rito.entidade = ""; guarda(); refaz() }; 1 -> vai { entidades(true) }; 2 -> vai { entidades(false) }; else -> vai { ceuAgora() } } } }
        linha("Cartas", if (rito.tiragem < 0) "livre" else Taro.TIRAGENS[rito.tiragem].nome, c) { escolhe("Cartas", listOf("Livre, quantas quiser") + Taro.TIRAGENS.map { "${it.nome}, ${it.quando}" }, rito.tiragem + 1) { rito.tiragem = it - 1; guarda(); refaz() } }
        chave("Usar cartas invertidas", Rito.invertidas(this), c) { Rito.invertidas(this, it) }
        val s = cartao("O céu agora"); momento(s); botao("Começar", true) { rito.ini = agora; rito.cartas = emptyList(); aviso = 0; guarda(); treme(longArrayOf(0, 400)); pilha.removeAt(pilha.size - 1); vai { ritual() } }; nota("Com tiragem livre, a carta que você tirar no relógio aparece aqui sozinha.") }
    private fun treme(l: LongArray) { @Suppress("DEPRECATION") getSystemService(Vibrator::class.java)?.vibrate(VibrationEffect.createWaveform(l, -1)) }
    /** Hora do planeta, Lua e quem nasce no leste, ao vivo. */
    private fun momento(o: LinearLayout) { val t = texto("", 16f, onde = o, topo = 0); vivos += { val a = agora; val hp = Ceu.horaAgora(a, z, cfg.lat, cfg.lon); val lo = Astros.lon(Astro.LUA, a, cfg.escola); t.text = (if (hp != null) "Hora ${Magia.doPlaneta(hp.planeta)} até ${h(hp.fim)}\n" else "") + "${Ceu.nomeFase(a)} em ${Ceu.signo(lo)}\nAnjo no nascente: ${Entidades.anjoNascente(a, cfg.lat, cfg.lon, cfg.escola).nome}\nDaemon no nascente: ${Entidades.daemonNascente(a, cfg.lat, cfg.lon, cfg.escola).nome}" } }
    internal fun ritual() { if (!rito.ativo) { prepara(); return }; val fimEm = rito.ini + rito.minutos * 60_000L; val v = VistaVela(this).apply { ini = rito.ini; dura = rito.minutos * 60_000L; cor = this@Templo.cor }; lista.addView(v, LinearLayout.LayoutParams(-1, px(300)))
        if (agora < fimEm) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); if (rito.tema.isNotEmpty()) texto(rito.tema, 20f, topo = 8, forte = true).gravity = Gravity.CENTER
        val r = texto("", 16f, Cores.FRACO); r.gravity = Gravity.CENTER; vivos += { val f = fimEm - agora; r.text = if (f <= 0) "Ritual completo" else if (f < 60_000) "último minuto" else "${ceil(f / 60000.0).toInt()} minutos"; if (f <= 0 && aviso == 0) { aviso = 1; if (f > -5000) treme(longArrayOf(0, 500, 250, 500, 250, 700)); window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) } }
        val c = cartao("Cartas"); mostraCartas(c)
        Entidades.acha(rito.entidade)?.let { e -> val x = cartao(if (e.anjo) "Anjo" else "Daemon"); texto(e.nome, 21f, onde = x, topo = 0, forte = true); nota(e.titulo, x); situacao(e, x); botao("Ver ${e.nome}", false, x) { vai { entidade(e) } } }
        val s = cartao("O céu agora"); roda(s, Entidades.acha(rito.entidade)); momento(s); botao("Quem rege agora", false, s) { vai { ceuAgora() } }
        botao("Encerrar e guardar", true) { digita("Quer anotar algo?", "", android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE) { encerra(it) } }; botao("Encerrar sem guardar", false) { confirma("Encerrar sem guardar?", "As cartas deste ritual serão perdidas.", "Encerrar") { sai() } } }
    private fun encerra(n: String) { val t = rito.tiragem; val casas = Taro.TIRAGENS.getOrNull(t)?.casas; val l = ArrayList<String>(); l += rito.tema.ifEmpty { "Ritual" }; if (rito.entidade.isNotEmpty()) l += "Entidade: ${nomeEntidade(rito.entidade)}"; rito.cartas.forEachIndexed { i, (c, inv) -> l += "${casas?.getOrNull(i)?.let { "$it: " } ?: ""}${Oraculo.CARTAS[c].nome}${if (inv) ", invertida" else ""}" }; if (n.isNotEmpty()) l += "\n$n"
        loja.guarda(loja.diario().apply { poe(Pagina24(agora, l.joinToString("\n"), Diario.carimbo(rito.ini, z, cfg.lat, cfg.lon, cfg.escola))) }); avisa("Guardado em Meus rituais."); sai() }
    private fun sai() { val m = rito.minutos; rito = Rito().apply { minutos = m }; guarda(); window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); pilha.clear(); vai { inicio() } }

    // Cartas
    private fun mostraCartas(o: LinearLayout) { val casas = Taro.TIRAGENS.getOrNull(rito.tiragem)?.casas; rito.cartas.forEachIndexed { i, (n, inv) -> leitura(n, inv, casas?.getOrNull(i), o) }
        val falta = if (casas == null) 78 - rito.cartas.size else casas.size - rito.cartas.size; if (falta > 0) { casas?.getOrNull(rito.cartas.size)?.let { texto("${rito.cartas.size + 1}. $it", 17f, onde = o, topo = 10, forte = true) }; botao(if (rito.cartas.isEmpty()) "Tirar carta" else "Tirar outra carta", true, o) { Rito.sorteia(this, rito.cartas.map { it.first })?.let { rito.cartas += it; guarda(); refaz() } } } }
    private fun imagem(n: Int, inv: Boolean, larg: Int) = ImageView(this).apply { setImageBitmap(assets.open("taro/%02d.webp".format(n)).use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { if (larg < 90) inSampleSize = 2 }) }); scaleType = ImageView.ScaleType.FIT_CENTER; if (inv) rotation = 180f; contentDescription = Oraculo.CARTAS[n].nome + if (inv) ", invertida" else ""; clipToOutline = true; background = fundo(Cores.CARTAO, 8) }
    /** Uma carta tirada: desenho, nome e palavras. Tocar abre o significado inteiro. */
    private fun leitura(n: Int, inv: Boolean, casa: String?, o: LinearLayout) { val c = Oraculo.CARTAS[n]; val l = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(0, px(8), 0, px(8)); setOnClickListener { vai { carta(n, inv) } } }; o.addView(l); l.addView(imagem(n, inv, 84), LinearLayout.LayoutParams(px(84), px(144)).apply { rightMargin = px(14) }); val d = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; l.addView(d, LinearLayout.LayoutParams(0, -2, 1f))
        if (casa != null) texto(casa, 14f, cor, d, 0); texto(c.nome + if (inv) ", invertida" else "", 18f, onde = d, topo = 0, forte = true); texto(if (inv) Taro.chaveInversa(n) else c.chave, 15f, onde = d); nota("Toque para o significado", d) }
    internal fun tiragens() { titulo("Tirar cartas"); chave("Usar cartas invertidas", Rito.invertidas(this), lista) { Rito.invertidas(this, it) }; Taro.TIRAGENS.forEach { t -> val c = cartao { vai(tiragem(t)) }; texto(t.nome, 19f, onde = c, topo = 0, forte = true); nota("${t.casas.size} ${if (t.casas.size == 1) "carta" else "cartas"}, ${t.quando}", c) }; nota(Oraculo.NOTA) }
    private fun tiragem(t: Tiragem): () -> Unit { val l = ArrayList<Pair<Int, Boolean>>(); return { titulo(t.nome); val c = cartao(); l.forEachIndexed { i, (n, inv) -> leitura(n, inv, t.casas[i], c) }; if (l.size < t.casas.size) { texto(if (t.casas.size > 1) "${l.size + 1}. ${t.casas[l.size]}" else "Pense no tema e tire a carta.", 17f, onde = c, topo = 6, forte = true); botao("Tirar carta", true, c) { Rito.sorteia(this, l.map { it.first })?.let { l += it; refaz() } } } else botao("Embaralhar de novo", false, c) { l.clear(); refaz() }; nota(Oraculo.NOTA) } }
    private var naipe = 0
    internal fun baralho() { titulo("As 78 cartas"); etiquetas(listOf("Maiores", "Paus", "Copas", "Espadas", "Ouros").mapIndexed { i, n -> n to (i == naipe) }, lista) { naipe = it; refaz() }; if (naipe > 0) nota("Tema do naipe: ${Oraculo.tema(Oraculo.CARTAS[22 + (naipe - 1) * 14])}.")
        val l = Oraculo.CARTAS.indices.filter { Oraculo.CARTAS[it].naipe == naipe }; l.chunked(3).forEach { q -> val r = LinearLayout(this).apply { isBaselineAligned = false }; lista.addView(r, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(12) }); for (k in 0..2) { val d = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; r.addView(d, LinearLayout.LayoutParams(0, -2, 1f).apply { if (k > 0) leftMargin = px(10) }); q.getOrNull(k)?.let { n -> val w = (resources.displayMetrics.widthPixels - px(52)) / 3; d.addView(imagem(n, false, 89), LinearLayout.LayoutParams(-1, w * 584 / 340)); texto(Oraculo.CARTAS[n].nome, 14f, onde = d).gravity = Gravity.CENTER; d.setOnClickListener { vai { carta(n, false) } } } } }; nota(Taro.FONTE) }
    internal fun carta(n: Int, inv: Boolean) { val c = Oraculo.CARTAS[n]; val x = Taro.LEITURAS[n]; titulo(c.nome + if (inv) ", invertida" else ""); lista.addView(imagem(n, inv, 260), LinearLayout.LayoutParams(px(230), px(395)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = px(10) }); nota(x.cena)
        fun lado(t: String, chave: String, w: String, forte: Boolean) { val o = cartao(t + if (forte) ", a sua" else ""); texto(chave.replaceFirstChar(Char::uppercase) + ".", 18f, onde = o, topo = 0, forte = true); if (chave != w.trimEnd('.').replaceFirstChar(Char::lowercase)) { nota("No livro de Waite:", o); texto(w, 16f, onde = o, topo = 0) } }
        val a = { lado("De pé", c.chave, x.direita, false) }; val b = { lado("Invertida", Taro.chaveInversa(n), x.invertida, inv) }; if (inv) { b(); a() } else { a(); b() }
        val s = cartao("No céu agora"); val ms = agora; val d = Taro.decanato(n); val p = Taro.astro(n); Taro.elemento(n)?.let { linha("Elemento", it, s) }; Taro.signo(n)?.let { if (d == null) linha("Signo", Ceu.SIGNOS[it], s) else linha("Decanato", Taro.nomeDecanato(d), s) }; if (p != null) { linha("Planeta", p.nome, s); onde(p, ms, s) }
        val la = Astros.lon(Astro.LUA, ms, cfg.escola); if (d != null && (la / 10).toInt() == d) texto("A Lua está neste decanato agora.", 16f, cor, s); if (p == null && d == null && Taro.signo(n) == null) nota("Pela Golden Dawn, esta carta só tem elemento.", s)
        if (d != null) { val e = cartao("Entidades do mesmo decanato"); listOf(Entidades.ANJOS[d * 2], Entidades.ANJOS[d * 2 + 1], Entidades.DAEMONS[d], Entidades.DAEMONS[d + 36]).forEach { y -> linha(if (y.anjo) "Anjo ${y.numero}" else "Daemon ${y.numero}, ${if (y.noite) "da noite" else "do dia"}", y.nome, e) { vai { entidade(y) } } } }; nota(Taro.FONTE + " " + Oraculo.NOTA) }
    /** Signo e lugar no céu de um planeta neste minuto. */
    private fun onde(a: Astro, ms: Long, o: LinearLayout) { linha("${a.nome} está em", "${Ceu.signo(Astros.lon(a, ms, cfg.escola))}${if (Astros.retro(a, ms)) ", retrógrado" else ""}", o); val q = Astros.posicao(a, ms, cfg.lat, cfg.lon); linha("No seu céu", if (q.altura > 0) "${q.altura.toInt()}° de altura, a ${Geo.ponto(q.azimute)}" else "abaixo do horizonte", o) }

    // Entidades
    private var busca = ""
    internal fun entidades(anjo: Boolean) { titulo(if (anjo) "Os 72 anjos" else "Os 72 daemons"); val l = if (anjo) Entidades.ANJOS else Entidades.DAEMONS; val ms = agora; val c = cartao("Agora"); val x = if (anjo) Entidades.anjoNascente(ms, cfg.lat, cfg.lon, cfg.escola) else Entidades.daemonNascente(ms, cfg.lat, cfg.lon, cfg.escola); linha("No nascente", x.nome, c) { vai { entidade(x) } }; val y = if (anjo) Entidades.anjoDoSol(ms, cfg.escola) else Entidades.daemonDoSol(ms, cfg.lat, cfg.lon, cfg.escola); linha("Onde está o Sol", y.nome, c) { vai { entidade(y) } }
        if (anjo) cfg.nascimento(z)?.let { q -> val n = Entidades.anjoDoSol(q, cfg.escola); linha("Do seu nascimento", n.nome, c) { vai { entidade(n) } } }
        botao(if (busca.isEmpty()) "Procurar por nome ou assunto" else "Procurando: $busca", false) { digita("Procurar", busca) { busca = it; refaz() } }; val f = l.filter { busca.isEmpty() || limpo(it.nome + it.titulo + it.serve + it.dominio).contains(limpo(busca)) }; if (busca.isNotEmpty()) botao("Ver todos", false) { busca = ""; refaz() }
        val o = cartao(); if (f.isEmpty()) texto("Nada encontrado.", onde = o); f.forEach { e -> val r = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; minimumHeight = px(48); setPadding(0, px(6), 0, px(6)); setOnClickListener { vai { entidade(e) } } }; o.addView(r); texto("${e.numero}. ${e.nome}", 17f, onde = r, topo = 0, forte = true); texto(if (anjo) e.serve else "${e.titulo}. ${e.serve}", 14f, Cores.FRACO, r, 0) }; nota(if (anjo) Entidades.FONTE_ANJOS else Entidades.FONTE_DAEMONS); nota(Entidades.NOTA) }
    private fun limpo(s: String) = java.text.Normalizer.normalize(s.lowercase(), java.text.Normalizer.Form.NFD).filter { it.code !in 0x300..0x36F }
    private fun maiusc(s: String) = s.replaceFirstChar(Char::uppercase) + "."
    /** Se o arco dela está nascendo, quando volta a nascer, e a estação do ano. */
    private fun situacao(e: Entidade, o: LinearLayout) { val q = Entidades.ceu(e, agora, z, cfg.lat, cfg.lon, cfg.escola); if (q.nascendo) texto("Nascendo no leste agora" + (q.poente?.let { ", até ${h(it)}" } ?: "") + ".", 17f, cor, o, 6, true) else q.nasce?.let { linha("Nasce no leste", dataHora(it) + if (!e.anjo) (if (Entidades.dia(it, cfg.lat, cfg.lon) == e.noite) "\nfora do seu turno" else "\nno seu turno") else "", o) }
        linha("Sol no seu arco", (if (q.comSol) "agora, até " else "de ${q.solDe.dayOfMonth}/${"%02d".format(q.solDe.monthValue)} a ") + "${q.solAte.dayOfMonth}/${"%02d".format(q.solAte.monthValue)}", o); if (q.dentro.isNotEmpty()) linha("Planetas no arco", q.dentro.joinToString(", ") { it.nome }, o) }
    internal fun entidade(e: Entidade) { titulo(e.nome); val c = cartao(if (e.anjo) "Anjo ${e.numero}, coro: ${Entidades.coro(e)}" else "Daemon ${e.numero}, ${e.titulo}"); if (e.anjo) texto(e.titulo + ".", 18f, onde = c, topo = 0, forte = true) else { texto("Aparece como", 14f, Cores.FRACO, c, 0); texto(maiusc(e.forma), 16f, onde = c, topo = 0) }
        texto(if (e.anjo) "Invocado para" else "Ofício", 14f, Cores.FRACO, c, 10); texto(maiusc(e.serve), 16f, onde = c, topo = 0); if (e.anjo) { texto("Domínio", 14f, Cores.FRACO, c, 10); texto(maiusc(e.dominio), 16f, onde = c, topo = 0); texto("Gênio contrário", 14f, Cores.FRACO, c, 10); texto(maiusc(e.sombra), 16f, onde = c, topo = 0); linha("Salmo", e.salmo, c) } else { linha("Comanda", e.dominio, c); linha("Horário do posto", Entidades.posto(e).horario, c) }
        botao(if (rito.entidade == e.id) "Tirar do ritual" else "Usar no ritual", rito.entidade != e.id, c) { rito.entidade = if (rito.entidade == e.id) "" else e.id; guarda(); avisa(if (rito.entidade.isEmpty()) "Saiu do ritual." else "${e.nome} está no seu ritual."); refaz() }
        val s = cartao("No céu"); roda(s, e); linha("Signo", Ceu.SIGNOS[e.signo], s); linha("Arco", e.arco, s); if (!e.anjo) linha("Turno", if (e.noite) "noite" else "dia", s); situacao(e, s); val ms = agora; e.planetas.forEach { p -> texto(if (e.anjo) "${p.nome}, regente do decanato" else "${p.nome}, planeta do posto", 17f, Desenho.corDe(p), s, 12, true); onde(p, ms, s) }
        val n = Taro.doDecanato(e.decanato); val t = cartao("Carta do mesmo decanato"); leitura(n, false, null, t); nota(if (e.anjo) Entidades.FONTE_ANJOS else Entidades.FONTE_DAEMONS); nota(Entidades.NOTA) }
    private fun roda(o: LinearLayout, e: Entidade?) { val v = VistaRoda(this).apply { cor = this@Templo.cor; arco = e?.let { it.ini to it.graus }; contentDescription = "Mapa do céu de agora" + (e?.let { ", com o arco de ${it.nome} em destaque" } ?: "") }; o.addView(v, LinearLayout.LayoutParams(-1, -2)); var u = 0L; vivos += { val a = agora; if (a - u > 10_000) { u = a; v.mapa = Astros.mapa(a, cfg.lat, cfg.lon, cfg.escola); v.invalidate() } }; v.mapa = Astros.mapa(agora, cfg.lat, cfg.lon, cfg.escola); if (e != null) nota("A faixa clara é o arco de ${e.nome}. ASC é o leste, onde o céu nasce.", o) }
    internal fun ceuAgora() { titulo("Quem rege agora"); val ms = agora; val e = cfg.escola; nota("${dataHora(ms)}, ${if (cfg.temLocal) cfg.cidade.ifEmpty { "onde você está" } else "local de exemplo: São Paulo"}"); val c = cartao(); roda(c, null); momento(c)
        val a = cartao("Anjos"); fun l(t: String, x: Entidade, o: LinearLayout) = linha(t, x.nome, o) { vai { entidade(x) } }
        l("No nascente", Entidades.anjoNascente(ms, cfg.lat, cfg.lon, e), a); l("Onde está o Sol", Entidades.anjoDoSol(ms, e), a); l("Dos 20 minutos de agora", Entidades.anjoDaHora(ms, z), a)
        val d = cartao("Daemons"); l("No nascente", Entidades.daemonNascente(ms, cfg.lat, cfg.lon, e), d); l("Onde está o Sol", Entidades.daemonDoSol(ms, cfg.lat, cfg.lon, e), d)
        val t = cartao("Cartas do céu"); leitura(Entidades.cartaNascente(ms, cfg.lat, cfg.lon, e), false, "Nascendo no leste", t); leitura(Entidades.cartaDaLua(ms, e), false, "Onde está a Lua", t); nota("Cada anjo tem 5° do zodíaco e cada daemon, 10°. O nascente anda o dia todo: muda de anjo a cada 20 minutos, mais ou menos."); nota(Entidades.NOTA) }
}

/** Vela que queima no tempo do ritual. Balança devagar, sem piscar. */
class VistaVela(c: Context) : View(c) { var ini = 0L; var dura = 1L; var cor = 0; private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(k: Canvas) { val h = height.toFloat(); val x = width / 2f; val feito = ((System.currentTimeMillis() - ini) / dura.toFloat()).coerceIn(0f, 1f); val topo = h * (.48f + .2f * feito); val w = h * .075f; p.style = Paint.Style.FILL
        if (feito < 1) { p.shader = RadialGradient(x, topo - h * .12f, h * .5f, 0x55FFA23C, 0, Shader.TileMode.CLAMP); k.drawCircle(x, topo - h * .12f, h * .5f, p) }; p.shader = LinearGradient(x - w, 0f, x + w, 0f, intArrayOf(0xFFB9A88C.toInt(), 0xFFF4E8D0.toInt(), 0xFFA8967A.toInt()), null, Shader.TileMode.CLAMP); k.drawRoundRect(x - w, topo, x + w, h * .86f, h * .02f, h * .02f, p); p.shader = null; p.color = 0xFF3B2A1C.toInt(); k.drawRect(x - h * .005f, topo - h * .035f, x + h * .005f, topo, p)
        if (feito < 1) { Desenho.chama(k, x, topo - h * .018f, h * .26f, SystemClock.uptimeMillis() / 1000.0, p); postInvalidateDelayed(50) }; p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeWidth = h * .018f; val r = RectF(x - h * .47f, h * .03f, x + h * .47f, h * .97f); p.color = 0xFF242C4E.toInt(); k.drawArc(r, 0f, 360f, false, p); p.color = cor; if (feito > 0) k.drawArc(r, -90f, 360 * feito, false, p) } }
