package app.rumo

import android.content.*
import android.graphics.*
import android.graphics.drawable.Icon
import androidx.concurrent.futures.CallbackToFutureAdapter
import androidx.wear.protolayout.*
import androidx.wear.protolayout.ActionBuilders.*
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.*
import androidx.wear.protolayout.LayoutElementBuilders.*
import androidx.wear.protolayout.ModifiersBuilders.*
import androidx.wear.protolayout.ResourceBuilders.*
import androidx.wear.protolayout.TimelineBuilders.Timeline
import androidx.wear.protolayout.TimelineBuilders as LinhaTempo
import androidx.wear.tiles.*
import androidx.wear.watchface.complications.data.*
import androidx.wear.watchface.complications.datasource.*
import com.google.common.util.concurrent.ListenableFuture
import java.io.ByteArrayOutputStream
import java.time.*

/** Contas usadas pelos cartões e pelos dados de outros mostradores. */
internal object Dados {
    /** Horas planetárias de agora em diante, do dia em que estamos até o fim do seguinte. */
    fun horas(c: Config, ms: Long, z: ZoneId): List<HoraPlanetaria> { val d = Instant.ofEpochMilli(ms).atZone(z).toLocalDate(); return (-1L..1L).flatMap { Ceu.horas(d.plusDays(it), z, c.lat, c.lon) }.filter { it.fim > ms } }
    /** As 24 horas do dia planetário de [h], que começa no nascer do sol, não à meia-noite. */
    fun volta(h: HoraPlanetaria, c: Config, z: ZoneId): List<HoraPlanetaria> { val d = Instant.ofEpochMilli(h.ini).atZone(z).toLocalDate(); return listOf(d, d.minusDays(1)).map { Ceu.horas(it, z, c.lat, c.lon) }.firstOrNull { l -> l.any { it.ini == h.ini } } ?: listOf(h) }
    fun hm(ms: Long, z: ZoneId) = Instant.ofEpochMilli(ms).atZone(z).let { "%02d:%02d".format(it.hour, it.minute) }
    fun dia(d: LocalDate, hoje: LocalDate) = when (d) { hoje -> tr("hoje", "today"); hoje.plusDays(1) -> tr("amanhã", "tomorrow"); else -> tr("${d.dayOfMonth}/${"%02d".format(d.monthValue)}", "${Idioma.MESES[d.monthValue - 1]} ${d.dayOfMonth}") }
    fun ritual(c: Config, hoje: LocalDate, z: ZoneId): Pair<String, LocalDate>? = (c.rituais.mapNotNull { r -> Rituais.proximo(r, hoje, z)?.let { r.nome to it } } + c.intencoes.mapNotNull { n -> Rituais.dias(n, hoje, z, c.lat, c.lon, 1).firstOrNull()?.let { n.nome to it.dia } }).minByOrNull { it.second }
    fun imagem(tam: Int, f: (Canvas) -> Unit): Bitmap = Bitmap.createBitmap(tam, tam, Bitmap.Config.ARGB_8888).also { f(Canvas(it)) }
    fun glifo(a: Planeta, cor: Int = Desenho.corDe(a)) = imagem(96) { Glifos.astro(it, Astro.de(a), 48f, 48f, 84f, cor) }
    fun lua(ms: Long, c: Config) = imagem(180) { Desenho.lua(it, 90f, 90f, 84f, Ceu.angulo(ms), c.lat < 0, false) }
    private val CARTOES get() = listOf(CartaoHora::class.java, CartaoLua::class.java, CartaoRitual::class.java) + if (Edicao.ASTRAL) emptyList() else listOf(CartaoTrabalho::class.java, CartaoSos::class.java)
    /** Pede desenho novo quando a pessoa muda algo no app. */
    fun atualiza(c: Context) { try { CARTOES.forEach { TileService.getUpdater(c).requestUpdate(it) }; listOf(DadoHora::class.java, DadoLua::class.java, DadoMansao::class.java, DadoMapa::class.java).forEach { ComplicationDataSourceUpdateRequester.create(c, ComponentName(c, it)).requestUpdateAll() } } catch (e: Exception) { } }
}

/** Base dos cartões que aparecem ao deslizar o mostrador. */
abstract class Cartao : TileService() {
    protected val z: ZoneId get() = ZoneId.systemDefault(); internal var agora: () -> Long = System::currentTimeMillis
    private fun <T> pronto(x: T): ListenableFuture<T> = CallbackToFutureAdapter.getFuture { it.set(x); "cartao" }
    internal abstract fun linha(c: Config, ms: Long): Timeline
    internal open fun imagens(c: Config, ms: Long): Map<String, Bitmap> = emptyMap()
    /** Muda quando a imagem precisa mudar. */
    protected open fun versao(ms: Long) = "1"
    protected open val validade = 3_600_000L
    override fun onTileRequest(r: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> { val ms = agora(); return pronto(TileBuilders.Tile.Builder().setResourcesVersion(versao(ms)).setFreshnessIntervalMillis(validade).setTileTimeline(linha(Loja(this).config(), ms)).build()) }
    override fun onTileResourcesRequest(r: RequestBuilders.ResourcesRequest): ListenableFuture<Resources> = pronto(recursos(r.version))
    internal fun recursos(v: String) = Resources.Builder().setVersion(v).also { b -> imagens(Loja(this).config(), agora()).forEach { (n, i) -> val o = ByteArrayOutputStream(); i.compress(Bitmap.CompressFormat.PNG, 100, o); b.addIdToImageMapping(n, ImageResource.Builder().setInlineResource(InlineImageResource.Builder().setData(o.toByteArray()).setWidthPx(i.width).setHeightPx(i.height).setFormat(IMAGE_FORMAT_UNDEFINED).build()).build()) } }.build()

    protected fun texto(s: String, tam: Float, cor: Int = Cores.CLARO, forte: Boolean = false, linhas: Int = 1): LayoutElement = Text.Builder().setText(s).setMaxLines(linhas).setMultilineAlignment(TEXT_ALIGN_CENTER).setFontStyle(FontStyle.Builder().setSize(sp(tam)).setColor(argb(cor)).setWeight(if (forte) FONT_WEIGHT_BOLD else FONT_WEIGHT_NORMAL).build()).build()
    protected fun vao(h: Float): LayoutElement = Spacer.Builder().setHeight(dp(h)).build()
    protected fun figura(id: String, tam: Float): LayoutElement = Image.Builder().setResourceId(id).setWidth(dp(tam)).setHeight(dp(tam)).build()
    protected fun botao(s: String, cor: Int, letra: Int): LayoutElement = Box.Builder().setWidth(wrap()).setHeight(dp(34f)).setModifiers(Modifiers.Builder().setBackground(Background.Builder().setColor(argb(cor)).setCorner(Corner.Builder().setRadius(dp(17f)).build()).build()).setPadding(Padding.Builder().setStart(dp(18f)).setEnd(dp(18f)).build()).build()).addContent(texto(s, 14f, letra, true)).build()
    /** Fundo preto que abre a página [pagina] do app. [fala] é lido em voz alta. */
    protected fun tudo(pagina: String, fala: String, anel: LayoutElement?, vararg l: LayoutElement): LayoutElement { val q = Column.Builder().setHorizontalAlignment(HORIZONTAL_ALIGN_CENTER); l.forEach(q::addContent)
        val b = Box.Builder().setWidth(expand()).setHeight(expand()).setModifiers(Modifiers.Builder().setBackground(Background.Builder().setColor(argb(Color.BLACK)).build()).setSemantics(Semantics.Builder().setContentDescription(fala).build()).setClickable(Clickable.Builder().setId("abre").setOnClick(LaunchAction.Builder().setAndroidActivity(AndroidActivity.Builder().setPackageName(packageName).setClassName(TelaRelogio::class.java.name).addKeyToExtraMapping("p", AndroidStringExtra.Builder().setValue(pagina).build()).build()).build()).build()).build()); if (anel != null) b.addContent(anel); return b.addContent(q.build()).build() }
    protected fun arco(partes: List<Triple<Float, Int, Float>>): LayoutElement { val a = Arc.Builder().setAnchorAngle(degrees(0f)).setAnchorType(ARC_ANCHOR_START); partes.forEach { (g, c, e) -> a.addContent(ArcLine.Builder().setLength(degrees(g - 2f)).setThickness(dp(e)).setColor(argb(c)).build()).addContent(ArcSpacer.Builder().setLength(degrees(2f)).setThickness(dp(e)).build()) }; return a.build() }
    protected fun uma(l: LayoutElement) = Timeline.Builder().addTimelineEntry(LinhaTempo.TimelineEntry.Builder().setLayout(Layout.Builder().setRoot(l).build()).build()).build()
    protected fun varias(l: List<Triple<Long, Long, LayoutElement>>): Timeline { val t = Timeline.Builder(); l.forEach { (a, b, e) -> t.addTimelineEntry(LinhaTempo.TimelineEntry.Builder().setValidity(LinhaTempo.TimeInterval.Builder().setStartMillis(a).setEndMillis(b).build()).setLayout(Layout.Builder().setRoot(e).build()).build()) }; return t.build() }
}
/** Hora planetária, com as 24 do dia no anel. Troca sozinho a cada hora. */
class CartaoHora : Cartao() {
    override fun imagens(c: Config, ms: Long) = Planeta.entries.associate { "p${it.ordinal}" to Dados.glifo(it) }
    override val validade = 6 * 3_600_000L
    override fun linha(c: Config, ms: Long): Timeline { val l = Dados.horas(c, ms, z); if (l.isEmpty()) return uma(tudo("MAGIA", tr("Sem horas planetárias aqui hoje", "No planetary hours here today"), null, texto(tr("Sem horas aqui hoje", "No hours here today"), 15f)))
        return varias(l.take(16).mapIndexed { i, h -> val todas = Dados.volta(h, c, z); val n = l.getOrNull(i + 1)
            Triple(if (i == 0) 0L else h.ini, h.fim, tudo("MAGIA", tr("Hora ${Magia.doPlaneta(h.planeta)} até ${Dados.hm(h.fim, z)}", "Hour ${Magia.doPlaneta(h.planeta)} until ${Dados.hm(h.fim, z)}"), arco(todas.map { q -> val on = q.ini == h.ini; Triple(15f, Desenho.corDe(q.planeta).let { if (on) it else Cores.mistura(it, 0xFF0E1326.toInt(), .6f) }, if (on) 9f else 5f) }),
                figura("p${h.planeta.ordinal}", 44f), vao(3f), texto(tr("Hora ${Magia.doPlaneta(h.planeta)}", "Hour ${Magia.doPlaneta(h.planeta)}"), 19f, Desenho.corDe(h.planeta), true), texto(tr("até ${Dados.hm(h.fim, z)}", "until ${Dados.hm(h.fim, z)}"), 15f), vao(5f), texto(Magia.de(h.planeta).favorece.split(", ").take(2).joinToString(", "), 12f, Cores.FRACO, linhas = 2), if (n != null) texto(tr("depois, ${n.planeta.nome}", "then, ${n.planeta.nome}"), 12f, Cores.FRACO) else vao(1f))) }) }
}
class CartaoLua : Cartao() {
    override fun versao(ms: Long) = "lua${ms / 10_800_000}"
    override fun imagens(c: Config, ms: Long) = mapOf("lua" to Dados.lua(ms, c))
    override fun linha(c: Config, ms: Long): Timeline { val (f, q) = Ceu.proximas(ms).first { it.first == Fase.NOVA || it.first == Fase.CHEIA }; val hoje = Instant.ofEpochMilli(ms).atZone(z).toLocalDate(); val nome = Ceu.nomeFase(ms); val sig = Ceu.signo(Astros.lon(Astro.LUA, ms, c.escola)); val m = Magia.mansao(ms, c.escola)
        return uma(tudo("LUA", tr("$nome em $sig", "$nome in $sig"), null, figura("lua", 68f), vao(4f), texto(nome, 17f, Cores.CLARO, true), texto(tr("em $sig, mansão ${m.numero}", "in $sig, mansion ${m.numero}"), 13f, Cores.LUA), vao(4f), texto(tr("${if (f == Fase.NOVA) "Nova" else "Cheia"} ${Dados.dia(Instant.ofEpochMilli(q).atZone(z).toLocalDate(), hoje)}", "${if (f == Fase.NOVA) "New" else "Full"} ${Dados.dia(Instant.ofEpochMilli(q).atZone(z).toLocalDate(), hoje)}"), 13f, Cores.destaque(c)))) }
}
class CartaoRitual : Cartao() {
    override fun linha(c: Config, ms: Long): Timeline { val hoje = Instant.ofEpochMilli(ms).atZone(z).toLocalDate(); val r = Dados.ritual(c, hoje, z); val e = Eclipses.proximos(ms, 9).firstOrNull { it.visivel(c.lat, c.lon) }; val cor = Cores.destaque(c); val fim = e?.let { tr("Eclipse visível: ${Instant.ofEpochMilli(it.quando).atZone(z).toLocalDate().let { d -> "${d.dayOfMonth}/${d.monthValue}/${d.year % 100}" }}", "Visible eclipse: ${Instant.ofEpochMilli(it.quando).atZone(z).toLocalDate().let { d -> "${dm(d.dayOfMonth, d.monthValue)}, ${d.year}" }}") } ?: ""
        return uma(if (r == null) tudo("MOMENTO", tr("Escolher uma intenção", "Choose an intention"), null, texto(tr("Próximo ritual", "Next ritual"), 13f, Cores.FRACO), vao(6f), texto(tr("Escolha uma intenção", "Choose an intention"), 16f, linhas = 2), vao(8f), botao(tr("Melhor momento", "Best moment"), cor, 0xFF15100A.toInt())) else tudo("VELA", tr("Próximo ritual, ${r.first}, ${Dados.dia(r.second, hoje)}", "Next ritual, ${r.first}, ${Dados.dia(r.second, hoje)}"), null, texto(tr("Próximo ritual", "Next ritual"), 13f, Cores.FRACO), vao(4f), texto(r.first, 18f, Cores.CLARO, true, 2), texto(Dados.dia(r.second, hoje), 16f, cor), vao(6f), texto(fim, 11f, Cores.FRACO), vao(6f), botao(tr("Acender", "Light"), cor, 0xFF15100A.toInt()))) }
}
class CartaoTrabalho : Cartao() {
    override val validade = 300_000L
    override fun linha(c: Config, ms: Long): Timeline { val q = LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), z); val u = c.turno; val s = Loja(this).ponto().situacao(q, u); val cor = Cores.destaque(c); val f = if (u.jornada > 0) (s.feito / u.jornada.toFloat()).coerceIn(0f, 1f) else 0f; val linha = if (s.volta != null) tr("Volta ${hm(s.volta!!)}", "Back ${hm(s.volta!!)}") else if (s.dentro && s.previsao != null) tr("Saída ${hm(s.previsao!!)}", "Out ${hm(s.previsao!!)}") else tr("Entrada ${hm(u.entrada)}", "In at ${hm(u.entrada)}")
        val anel = arco(listOfNotNull(Triple(360 * f, cor, 6f).takeIf { f > .01f }, Triple(360 * (1 - f), 0xFF242C4E.toInt(), 6f).takeIf { f < .99f })); return uma(tudo("TRABALHO", tr("Trabalho, ${dur(s.feito)}. $linha", "Work, ${dur(s.feito)}. $linha"), anel, texto(if (s.dentro) tr("Trabalhando", "Working") else tr("Trabalho", "Work"), 14f, Cores.FRACO), texto(dur(s.feito), 30f, Cores.CLARO, true), texto(linha, 15f, cor), vao(8f), botao(s.proximo, cor, 0xFF15100A.toInt()))) }
}
/** Só abre a página do SOS: ligar continua pedindo 2 segundos de toque, para não disparar sem querer. */
class CartaoSos : Cartao() {
    override fun linha(c: Config, ms: Long): Timeline { val on = Guarda.prefs(this).getBoolean("sos", false); return uma(tudo("SOS", if (on) tr("SOS ligado", "SOS is on") else tr("Abrir o SOS", "Open SOS"), null, Box.Builder().setWidth(dp(104f)).setHeight(dp(104f)).setModifiers(Modifiers.Builder().setBackground(Background.Builder().setColor(argb(0xFF8D1F2D.toInt())).setCorner(Corner.Builder().setRadius(dp(52f)).build()).build()).build()).addContent(texto(if (on) tr("LIGADO", "ON") else "SOS", if (on) 20f else 32f, Color.WHITE, true)).build(), vao(8f), texto(if (Guarda.protegido(this)) tr("toque para abrir", "tap to open") else tr("toque para ativar", "tap to activate"), 13f, Cores.FRACO))) }
}

/** Base dos dados que outros mostradores podem exibir. */
abstract class Dado : ComplicationDataSourceService() {
    protected val z: ZoneId get() = ZoneId.systemDefault(); internal var agora: () -> Long = System::currentTimeMillis
    protected fun tx(s: String): ComplicationText = PlainComplicationText.Builder(s).build()
    protected abstract val pagina: String
    private fun toque() = android.app.PendingIntent.getActivity(this, pagina.hashCode(), Intent(this, TelaRelogio::class.java).putExtra("p", pagina), android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
    protected fun faz(t: ComplicationType, curto: String, titulo: String, longo: String, i: Bitmap, v: Float, max: Float): ComplicationData? { val icone = MonochromaticImage.Builder(Icon.createWithBitmap(i)).build(); val fala = tx(longo); return when (t) {
        ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(tx(curto), fala).setTitle(tx(titulo)).setMonochromaticImage(icone).setTapAction(toque()).build()
        ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(tx(longo), fala).setMonochromaticImage(icone).setTapAction(toque()).build()
        ComplicationType.RANGED_VALUE -> RangedValueComplicationData.Builder(v, 0f, max, fala).setText(tx(curto)).setTitle(tx(titulo)).setMonochromaticImage(icone).setTapAction(toque()).build()
        else -> null } }
    /** Trechos com começo e fim, para o mostrador trocar na hora certa sem acordar o app. */
    internal abstract fun trechos(c: Config, ms: Long, t: ComplicationType): List<Triple<Long, Long, ComplicationData>>
    override fun getPreviewData(type: ComplicationType) = trechos(Loja(this).config(), agora(), type).firstOrNull()?.third
    override fun onComplicationRequest(request: ComplicationRequest, listener: ComplicationRequestListener) { val l = trechos(Loja(this).config(), agora(), request.complicationType); if (l.isEmpty()) listener.onComplicationData(null) else if (l.size == 1) listener.onComplicationData(l[0].third) else listener.onComplicationDataTimeline(ComplicationDataTimeline(l.last().third, l.map { (a, b, d) -> TimelineEntry(TimeInterval(Instant.ofEpochMilli(a), Instant.ofEpochMilli(b)), d) })) }
}
class DadoHora : Dado() { override val pagina = "MAGIA"
    override fun trechos(c: Config, ms: Long, t: ComplicationType) = Dados.horas(c, ms, z).take(14).mapNotNull { h -> val n = Dados.volta(h, c, z).indexOfFirst { it.ini == h.ini }; faz(t, h.planeta.nome, tr("até ${Dados.hm(h.fim, z)}", "until ${Dados.hm(h.fim, z)}"), tr("Hora ${Magia.doPlaneta(h.planeta)}, até ${Dados.hm(h.fim, z)}", "Hour ${Magia.doPlaneta(h.planeta)}, until ${Dados.hm(h.fim, z)}"), Dados.glifo(h.planeta, Color.WHITE), n + 1f, 24f)?.let { Triple(h.ini, h.fim, it) } }
}
class DadoLua : Dado() { override val pagina = "LUA"
    override fun trechos(c: Config, ms: Long, t: ComplicationType): List<Triple<Long, Long, ComplicationData>> { val n = (Ceu.iluminada(ms) * 100).toInt(); val s = Ceu.signo(Astros.lon(Astro.LUA, ms, c.escola)); return listOfNotNull(faz(t, "$n%", if (s.length > 7) s.take(6) + "." else s, tr("${Ceu.nomeFase(ms)} em $s, $n%", "${Ceu.nomeFase(ms)} in $s, $n%"), Dados.lua(ms, c), n.toFloat(), 100f)?.let { Triple(ms, ms + 3_600_000, it) }) }
}
class DadoMansao : Dado() { override val pagina = "MAGIA"
    override fun trechos(c: Config, ms: Long, t: ComplicationType): List<Triple<Long, Long, ComplicationData>> { val m = Magia.mansao(ms, c.escola); return listOfNotNull(faz(t, "${m.numero}ª", tr("mansão", "mansion"), tr("Mansão ${m.numero}, ${m.nome}", "Mansion ${m.numero}, ${m.nome}"), Dados.lua(ms, c), m.numero.toFloat(), 28f)?.let { Triple(ms, ms + 3_600_000, it) }) }
}
/** O mapa de agora como imagem de fundo do mostrador Rumo Mapa. Vai comprimido, para caber na conversa com o relógio. */
class DadoMapa : ComplicationDataSourceService() { internal var agora: () -> Long = System::currentTimeMillis
    internal fun figura(c: Config, ms: Long) = Dados.imagem(450) { Desenho.fundoMapa(it, 225f, 225f, 224f, Astros.mapa(ms, c.lat, c.lon, c.escola), Cores.destaque(c)) }
    private fun dado(t: ComplicationType): ComplicationData? { if (t != ComplicationType.PHOTO_IMAGE) return null; val c = Loja(this).config(); val b = java.io.ByteArrayOutputStream().also { figura(c, agora()).compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
        return PhotoImageComplicationData.Builder(Icon.createWithData(b, 0, b.size), PlainComplicationText.Builder(tr("Mapa astral de agora", "Sky chart now")).build()).setTapAction(android.app.PendingIntent.getActivity(this, "ASTROS".hashCode(), Intent(this, TelaRelogio::class.java).putExtra("p", "ASTROS"), android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)).build() }
    override fun getPreviewData(type: ComplicationType) = dado(type)
    override fun onComplicationRequest(request: ComplicationRequest, listener: ComplicationRequestListener) = listener.onComplicationData(dado(request.complicationType))
}
