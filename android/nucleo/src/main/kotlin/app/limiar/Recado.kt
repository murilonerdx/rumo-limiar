package app.limiar

/** Mensagens curtas entre relógio e celular. */
object Recado {
    const val EPOCA = "/limiar/epoca"
    const val TOQUE = "/limiar/toque"
    const val FIM = "/limiar/fim"
    /** Vibração para acordar de propósito. O conteúdo é a força, de 1 a 3. */
    const val ACORDA = "/limiar/acorda"
    /** Endereço que abre o relógio já começando. */
    const val COMECAR = "limiar://comecar"
    /** O relógio usa o mesmo idioma do celular. */
    fun comecar() = "$COMECAR?idioma=" + if (Idioma.en) "2" else "1"
    const val MARCA = "/limiar/marca"
}
data class Epoca(val n: Int, val atividade: Double, val batimento: Double?, val rem: Double?, val bateria: Int) {
    fun texto() = listOf(n, "%.4f".format(java.util.Locale.ROOT, atividade), batimento?.let { "%.1f".format(java.util.Locale.ROOT, it) } ?: "", rem?.let { "%.4f".format(java.util.Locale.ROOT, it) } ?: "", bateria).joinToString(";")
    companion object {
        fun ler(s: String): Epoca? = s.split(';').takeIf { it.size == 5 }?.let {
            Epoca(it[0].toIntOrNull() ?: return null, it[1].toDoubleOrNull() ?: return null, it[2].toDoubleOrNull(), it[3].toDoubleOrNull(), it[4].toIntOrNull() ?: -1)
        }
    }
}
