package app.rumo

/** Edição pública: só astrologia e magia, sem internet e com localização aproximada. */
object Edicao { const val ASTRAL = true; const val NOME = "Rumo Astral"; const val BASE = "{\"ferramentasT\":\"MAGIA,ASTROS,LUA,RITUAIS,BUSSOLA\",\"avisaTrabalho\":false}"; val FERRAMENTAS = listOf(Ferramenta.MAGIA, Ferramenta.ASTROS, Ferramenta.LUA, Ferramenta.RITUAIS, Ferramenta.BUSSOLA); const val AVISOS = "Avisos de lua, horas e rituais" }
