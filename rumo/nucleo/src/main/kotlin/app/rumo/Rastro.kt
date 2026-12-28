package app.rumo

import java.nio.ByteBuffer
import java.security.*
import java.util.Base64
import javax.crypto.*
import javax.crypto.spec.*

data class Marca(val quando: Long, val lat: Double, val lon: Double, val precisao: Int, val bateria: Int, val sos: Boolean)

/** Código que abre a localização ao vivo. Dele saem a chave de leitura e a de cifra; o servidor só vê a de leitura. */
class Rastro(codigo: String) {
    val codigo = limpa(codigo); private val semente = desfaz(this.codigo) ?: throw IllegalArgumentException("codigo")
    val leitura = hex(hmac("rumo-leitura")); private val cifra = SecretKeySpec(hmac("rumo-cifra"), "AES")
    fun fecha(m: Marca): String { val b = ByteBuffer.allocate(8 + 4 + 4 + 2 + 1 + 1).putLong(m.quando).putInt(Math.round(m.lat * 1e6).toInt()).putInt(Math.round(m.lon * 1e6).toInt()).putShort(m.precisao.coerceIn(0, 32000).toShort()).put(m.bateria.toByte()).put(if (m.sos) 1 else 0).array(); val iv = ByteArray(12).also(sorte::nextBytes)
        return Base64.getEncoder().encodeToString(iv + Cipher.getInstance("AES/GCM/NoPadding").run { init(Cipher.ENCRYPT_MODE, cifra, GCMParameterSpec(128, iv)); doFinal(b) }) }
    fun abre(s: String): Marca? = try { val x = Base64.getDecoder().decode(s); val b = ByteBuffer.wrap(Cipher.getInstance("AES/GCM/NoPadding").run { init(Cipher.DECRYPT_MODE, cifra, GCMParameterSpec(128, x, 0, 12)); doFinal(x, 12, x.size - 12) }); Marca(b.long, b.int / 1e6, b.int / 1e6, b.short.toInt(), b.get().toInt(), b.get() == 1.toByte()) } catch (e: Exception) { null }
    private fun hmac(n: String) = Mac.getInstance("HmacSHA256").run { init(SecretKeySpec(semente, "HmacSHA256")); doFinal(n.toByteArray()) }
    companion object {
        private val sorte = SecureRandom(); private const val LETRAS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789X" // sem I, L, O, 0 e 1
        private val A = LETRAS.dropLast(1)
        fun chaveEscrita() = hex(ByteArray(32).also(sorte::nextBytes))
        /** 26 letras: cerca de 128 bits. */
        fun novo() = Rastro(String(CharArray(26) { A[sorte.nextInt(A.length)] }))
        fun limpa(s: String) = s.uppercase().filter { it in A }
        fun bonito(c: String) = c.chunked(5).joinToString("-")
        private fun desfaz(c: String) = if (c.length == 26) c.toByteArray() else null
        private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
    }
}
