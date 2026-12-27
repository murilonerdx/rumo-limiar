package app.limiar

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Cifra a cópia de segurança dentro do celular. Tudo nasce do código de recuperação, com 128 bits sorteados.
 * O servidor recebe só [acesso], os nomes embaralhados e os dados cifrados (AES-256-GCM).
 */
class Cofre private constructor(private val semente: ByteArray) {
    private fun deriva(para: String) = hmac(semente, "limiar 1 $para".toByteArray())
    /** Abre a gaveta no servidor, mas não decifra nada. */
    val acesso = hex(deriva("acesso"))
    private val cifra = SecretKeySpec(deriva("cifra"), "AES")
    private val nomes = deriva("nomes")
    /** O código como a pessoa o vê, em grupos de 4. */
    val codigo: String = (base32(semente) + confere(semente)).chunked(4).joinToString("-")
    fun nome(n: String) = hex(hmac(nomes, n.toByteArray()))

    fun fecha(n: String, d: ByteArray): ByteArray {
        val claro = ByteArrayOutputStream().also { o -> GZIPOutputStream(o).use { g -> val b = n.toByteArray(); g.write(b.size shr 8); g.write(b.size); g.write(b); g.write(d) } }.toByteArray()
        val iv = ByteArray(12).also(SecureRandom()::nextBytes)
        return iv + Cipher.getInstance("AES/GCM/NoPadding").run { init(Cipher.ENCRYPT_MODE, cifra, GCMParameterSpec(128, iv)); updateAAD(nome(n).toByteArray()); doFinal(claro) }
    }
    /** Devolve nome e conteúdo, ou null se o item foi alterado, trocado ou é de outro código. */
    fun abre(nome: String, d: ByteArray): Pair<String, ByteArray>? = runCatching {
        val c = Cipher.getInstance("AES/GCM/NoPadding").run { init(Cipher.DECRYPT_MODE, cifra, GCMParameterSpec(128, d, 0, 12)); updateAAD(nome.toByteArray()); doFinal(d, 12, d.size - 12) }
        val b = GZIPInputStream(ByteArrayInputStream(c)).use { it.readBytes() }; val t = (b[0].toInt() and 255 shl 8) or (b[1].toInt() and 255)
        String(b, 2, t) to b.copyOfRange(2 + t, b.size)
    }.getOrNull()?.takeIf { nome(it.first) == nome }

    companion object {
        private const val LETRAS = "0123456789ABCDEFGHJKMNPQRSTVWXYZ" // sem I, L, O e U, que confundem
        fun novo() = Cofre(ByteArray(16).also(SecureRandom()::nextBytes))
        /** Aceita minúsculas, espaços e trocas comuns. Null se o código tiver erro de digitação. */
        fun ler(s: String): Cofre? {
            val c = s.uppercase().filter { it.isLetterOrDigit() }.replace('O', '0').replace('I', '1').replace('L', '1')
            if (c.length != 28 || c.any { it !in LETRAS }) return null
            var x = java.math.BigInteger.ZERO; c.take(26).forEach { x = x.shiftLeft(5).or(java.math.BigInteger.valueOf(LETRAS.indexOf(it).toLong())) }
            if (x.bitLength() > 128) return null
            val b = x.toByteArray(); val r = ByteArray(16); for (i in 1..minOf(16, b.size)) r[16 - i] = b[b.size - i]
            return if (confere(r) == c.takeLast(2)) Cofre(r) else null
        }
        private fun base32(b: ByteArray): String { val x = java.math.BigInteger(1, b); return (25 downTo 0).map { LETRAS[x.shiftRight(it * 5).toInt() and 31] }.joinToString("") }
        private fun confere(b: ByteArray) = sha(b).let { "${LETRAS[it[0].toInt() and 31]}${LETRAS[it[1].toInt() and 31]}" }
        fun sha(b: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(b)
        fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
        private fun hmac(k: ByteArray, d: ByteArray) = Mac.getInstance("HmacSHA256").run { init(SecretKeySpec(k, "HmacSHA256")); doFinal(d) }
    }
}
