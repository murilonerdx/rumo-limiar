package app.rumo

import java.time.*

/** Capitais, para escolher um lugar no relógio sem teclado e sem internet. */
data class Cidade(val nome: String, val lat: Double, val lon: Double, val fuso: String)
object Cidades { private const val SP = "America/Sao_Paulo"; private const val FO = "America/Fortaleza"
    val CAPITAIS = listOf(Cidade("Aracaju", -10.91, -37.07, "America/Maceio"), Cidade("Belém", -1.46, -48.49, "America/Belem"), Cidade("Belo Horizonte", -19.92, -43.94, SP), Cidade("Boa Vista", 2.82, -60.67, "America/Boa_Vista"), Cidade("Brasília", -15.79, -47.88, SP), Cidade("Campo Grande", -20.47, -54.62, "America/Campo_Grande"), Cidade("Cuiabá", -15.60, -56.10, "America/Cuiaba"), Cidade("Curitiba", -25.43, -49.27, SP), Cidade("Florianópolis", -27.59, -48.55, SP),
        Cidade("Fortaleza", -3.73, -38.52, FO), Cidade("Goiânia", -16.68, -49.25, SP), Cidade("João Pessoa", -7.12, -34.86, FO), Cidade("Macapá", 0.03, -51.07, "America/Belem"), Cidade("Maceió", -9.67, -35.74, "America/Maceio"), Cidade("Manaus", -3.12, -60.02, "America/Manaus"), Cidade("Natal", -5.79, -35.21, FO), Cidade("Palmas", -10.18, -48.33, "America/Araguaina"), Cidade("Porto Alegre", -30.03, -51.23, SP),
        Cidade("Porto Velho", -8.76, -63.90, "America/Porto_Velho"), Cidade("Recife", -8.05, -34.88, "America/Recife"), Cidade("Rio Branco", -9.97, -67.81, "America/Rio_Branco"), Cidade("Rio de Janeiro", -22.91, -43.17, SP), Cidade("Salvador", -12.97, -38.50, "America/Bahia"), Cidade("São Luís", -2.53, -44.30, FO), Cidade("São Paulo", -23.55, -46.63, SP), Cidade("Teresina", -5.09, -42.80, FO), Cidade("Vitória", -20.32, -40.34, SP)) }
