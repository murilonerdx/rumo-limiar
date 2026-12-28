package app.rumo

/** Um eclipse. [vista] diz, para cada capital, quanto do Sol some e a que horas; vazio nos da Lua. */
data class Eclipse(val quando: Long, val solar: Boolean, val tipo: String, private val vista: String) {
    val nome get() = tr("Eclipse ${if (solar) "do Sol" else "da Lua"} $tipo", "${tipo.replaceFirstChar(Char::uppercase)} ${if (solar) "solar" else "lunar"} eclipse")
    /** Como aparece no lugar. Do Sol: conta feita para a capital mais próxima, até 300 km. */
    fun daqui(lat: Double, lon: Double): String { if (!solar) return if (Ceu.posLua(quando, lat, lon).altura > 0) (if (tipo == tr("penumbral", "penumbral")) tr("Lua acima do horizonte, mas a sombra é quase imperceptível", "Moon above the horizon, but the shadow is almost invisible") else tr("visível daqui, se o céu estiver limpo", "visible from here, if the sky is clear")) else tr("no auge, a Lua está abaixo do horizonte daqui", "at its peak, the Moon is below the horizon here")
        val (i, d) = Cidades.CAPITAIS.mapIndexed { i, c -> i to Geo.metros(lat, lon, c.lat, c.lon) }.minBy { it.second }; if (d > 300_000) return tr("sem cálculo para este lugar", "no calculation for this place"); val p = vista.split(',').firstOrNull { it.startsWith("$i:") }?.split(':') ?: return tr("não aparece daqui", "not visible from here")
        return tr("daqui, some ${p[1]}% do Sol", "from here, hides ${p[1]}% of the Sun") }
    /** Auge visto daqui, para os do Sol. */
    fun auge(lat: Double, lon: Double): Long { val i = Cidades.CAPITAIS.indices.minBy { Geo.metros(lat, lon, Cidades.CAPITAIS[it].lat, Cidades.CAPITAIS[it].lon) }; return quando + (vista.split(',').firstOrNull { it.startsWith("$i:") }?.split(':')?.get(2)?.toLong() ?: 0) * 60_000 }
    fun visivel(lat: Double, lon: Double) = daqui(lat, lon).let { it.startsWith(tr("visível", "visible")) || it.startsWith(tr("daqui", "from here")) }
}
/** Eclipses até 2045. Datas e tipos: tabelas de Fred Espenak, NASA/GSFC. Vista das capitais: calculada com PyEphem. */
object Eclipses { val FONTE get() = tr("Datas: Fred Espenak, NASA/GSFC.", "Dates: Fred Espenak, NASA/GSFC.")
    private val T by PorIdioma { mapOf('T' to tr("total", "total"), 'A' to tr("anular", "annular"), 'P' to tr("parcial", "partial"), 'H' to tr("híbrido", "hybrid"), 'N' to tr("penumbral", "penumbral")) }
    val TODOS: List<Eclipse> by PorIdioma { DADOS.trim().lines().map { l -> val x = l.trim().split(' '); Eclipse(x[0].toLong() * 60_000, x[1][0] == 'S', T.getValue(x[1][1]), x.getOrElse(2) { "" }) } }
    fun proximos(de: Long, n: Int) = TODOS.filter { it.quando > de }.take(n)
    private const val DADOS = """
30032159 SA 0:73:68,1:26:72,2:76:36,4:58:40,5:53:12,6:38:22,7:77:12,8:83:8,9:53:82,10:56:34,11:69:78,12:18:72,13:73:72,14:8:46,15:65:82,16:44:52,17:83:-2,18:10:18,19:71:76,20:7:2,21:84:30,22:74:62,23:37:76,24:78:22,25:46:74,26:85:42
30052752 LN
30265442 LN
30286686 ST
30308113 LN
30521053 LP
30541867 SA 0:27:8,1:74:0,2:19:-24,3:77:-32,4:35:-28,5:31:-50,6:46:-48,7:13:-44,8:8:-44,9:46:20,10:34:-32,11:31:22,12:82:-4,13:27:14,14:85:-38,15:34:24,16:50:-18,17:6:-52,18:74:-60,19:29:20,20:72:-70,21:12:-28,22:25:0,23:62:8,24:14:-36,25:52:8,26:13:-18
30775339 LP
30797455 ST
31031572 LT
31051752 SP
31265525 SP
31285642 LT
31307976 SP
31519622 SP
31541682 LT
31775428 SA
31796313 LP
32030330 ST
32051427 LN
32264870 LN
32285234 SA
32307104 LN
32518545 LN
32540946 SH 18:4:66,20:17:84
32775313 LT
32795365 SA 2:2:-60,7:7:-70,8:11:-70,17:14:-74,21:8:-60,24:6:-66,26:6:-54
33028982 LT
33051213 SP
33263641 ST
33285312 LT
33518273 SP
33539695 LT
33774377 ST 0:62:-102,1:15:-58,2:12:-76,4:3:-60,9:89:-98,11:78:-102,12:1:-46,13:67:-104,15:83:-102,16:6:-58,19:74:-102,21:8:-78,22:53:-98,23:43:-74,25:51:-80,26:23:-90
33795065 LN
34028178 SA 0:17:80,1:8:38,2:52:74,3:15:-6,4:44:62,5:70:52,6:57:42,7:78:68,8:84:70,9:3:68,10:49:60,11:7:80,12:8:28,13:13:82,14:29:8,15:5:78,16:28:54,17:94:66,18:52:8,19:9:80,20:63:-2,21:60:78,22:24:80,23:6:52,24:67:72,25:9:60,26:48:82
34050406 LP
34262465 LN
34284904 SA
34518311 LP
34538515 ST
34773011 LT
34795005 SP
35007030 SP
35028171 LT
35049204 SP
35261867 SP
35283720 LT
35517759 ST
35538008 LP
35771865 SA 0:46:-36,1:66:-70,2:14:-48,3:62:-90,4:21:-58,5:5:-66,6:14:-72,9:70:-44,10:18:-60,11:61:-32,12:67:-76,13:52:-34,14:43:-88,15:66:-34,16:37:-64,18:22:-88,19:58:-32,20:14:-90,21:8:-44,22:38:-40,23:68:-60,24:5:-50,25:61:-54,26:15:-40
35794308 LN
36005923 LN
36028171 SA 1:33:-96,3:66:-106,4:1:-98,6:8:-108,9:14:-76,11:4:-66,12:41:-98,13:1:-70,14:46:-110,15:7:-66,16:10:-98,18:34:-114,19:3:-66,20:36:-114,23:24:-88,25:16:-86
36048214 LN
36261703 LN
36282298 ST
36516653 LP
36538151 SA
36771415 LP
36792982 ST
37005341 SP
37027425 LT
37261147 SP
37281303 LT
37515591 ST 2:10:-98,5:4:-102,7:19:-102,8:26:-102,10:1:-98,17:31:-102,21:18:-98,22:2:-88,24:16:-100,26:15:-96
37537961 LP
37771295 SA
37791633 LP
38005348 LN
38026216 ST
38260004 LN
38281079 SA
38515110 LT
38536976 ST
38770670 LT
38790900 SA
39005063 SA 2:35:58,4:30:70,5:41:76,6:30:84,7:53:68,8:58:64,10:35:76,14:5:100,16:15:70,17:61:62,18:13:94,20:13:92,21:42:56,24:50:70,26:22:44
39025177 LT
39258795 ST
39280999 LT
39515034 SA
39535662 LN
39769541 ST 0:89:98,1:100:86,2:44:102,3:86:68,4:52:98,5:25:98,6:37:94,7:19:102,8:14:104,9:98:92,10:47:98,11:100:96,12:100:82,13:95:98,14:69:78,15:99:96,16:71:94,17:6:102,18:42:82,19:100:96,20:29:78,21:35:104,22:79:100,23:100:88,24:28:102,25:99:92,26:48:104
39790913 LN
"""
}
