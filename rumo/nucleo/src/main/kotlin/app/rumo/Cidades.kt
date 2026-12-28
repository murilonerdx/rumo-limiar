package app.rumo

import java.time.*

/** Capitais, para escolher um lugar no relógio sem teclado e sem internet. */
data class Cidade(val nome: String, val lat: Double, val lon: Double, val fuso: String, val estado: String)
object Cidades { private const val SP = "America/Sao_Paulo"; private const val FO = "America/Fortaleza"
    val CAPITAIS = listOf(Cidade("Aracaju", -10.91, -37.07, "America/Maceio", "Sergipe"), Cidade("Belém", -1.46, -48.49, "America/Belem", "Pará"), Cidade("Belo Horizonte", -19.92, -43.94, SP, "Minas Gerais"), Cidade("Boa Vista", 2.82, -60.67, "America/Boa_Vista", "Roraima"), Cidade("Brasília", -15.79, -47.88, SP, "Distrito Federal"), Cidade("Campo Grande", -20.47, -54.62, "America/Campo_Grande", "Mato Grosso do Sul"), Cidade("Cuiabá", -15.60, -56.10, "America/Cuiaba", "Mato Grosso"), Cidade("Curitiba", -25.43, -49.27, SP, "Paraná"), Cidade("Florianópolis", -27.59, -48.55, SP, "Santa Catarina"),
        Cidade("Fortaleza", -3.73, -38.52, FO, "Ceará"), Cidade("Goiânia", -16.68, -49.25, SP, "Goiás"), Cidade("João Pessoa", -7.12, -34.86, FO, "Paraíba"), Cidade("Macapá", 0.03, -51.07, "America/Belem", "Amapá"), Cidade("Maceió", -9.67, -35.74, "America/Maceio", "Alagoas"), Cidade("Manaus", -3.12, -60.02, "America/Manaus", "Amazonas"), Cidade("Natal", -5.79, -35.21, FO, "Rio Grande do Norte"), Cidade("Palmas", -10.18, -48.33, "America/Araguaina", "Tocantins"), Cidade("Porto Alegre", -30.03, -51.23, SP, "Rio Grande do Sul"),
        Cidade("Porto Velho", -8.76, -63.90, "America/Porto_Velho", "Rondônia"), Cidade("Recife", -8.05, -34.88, "America/Recife", "Pernambuco"), Cidade("Rio Branco", -9.97, -67.81, "America/Rio_Branco", "Acre"), Cidade("Rio de Janeiro", -22.91, -43.17, SP, "Rio de Janeiro"), Cidade("Salvador", -12.97, -38.50, "America/Bahia", "Bahia"), Cidade("São Luís", -2.53, -44.30, FO, "Maranhão"), Cidade("São Paulo", -23.55, -46.63, SP, "São Paulo"), Cidade("Teresina", -5.09, -42.80, FO, "Piauí"), Cidade("Vitória", -20.32, -40.34, SP, "Espírito Santo"))
    /** Fuso de "cidade, estado", ou vazio se o estado não for conhecido. */
    fun fuso(nome: String) = CAPITAIS.firstOrNull { it.estado == nome.substringAfterLast(", ") }?.fuso ?: ""
    /** Nome aproximado do lugar, sem internet. */
    fun perto(lat: Double, lon: Double) = CAPITAIS.map { it to Geo.metros(lat, lon, it.lat, it.lon) }.minBy { it.second }.let { (c, d) -> if (d < 60_000) tr("Região de ${c.nome}", "Near ${c.nome}") else tr("Perto de você", "Near you") }
}
