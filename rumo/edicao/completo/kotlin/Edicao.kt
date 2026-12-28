package app.rumo

/** Edição completa: trabalho, lugares, mapa e proteção, além do céu. */
object Edicao { const val ASTRAL = false; const val NOME = "Rumo"; const val BASE = "{}"; val FERRAMENTAS = Ferramenta.entries.toList(); val AVISOS get() = tr("Avisos de trabalho, lua e rituais", "Work, moon and ritual alerts") }
