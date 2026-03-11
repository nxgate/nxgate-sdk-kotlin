package com.nxgate.sdk

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Gera assinaturas HMAC-SHA256 para autenticacao de requisicoes.
 *
 * O payload assinado segue o formato:
 * ```
 * METHOD\nPATH\nTIMESTAMP\nNONCE\nBODY
 * ```
 */
internal class HmacSigner(
    private val hmacSecret: String,
    private val clientId: String,
) {
    /**
     * Gera os headers HMAC para uma requisicao.
     *
     * @param method metodo HTTP (GET, POST, etc.)
     * @param path caminho da requisicao (ex: /pix/gerar)
     * @param body corpo da requisicao (null para GET)
     * @return mapa com os headers HMAC necessarios
     */
    fun sign(method: String, path: String, body: String?): Map<String, String> {
        val timestamp = ISO_FORMATTER.format(Instant.now())
        val nonce = UUID.randomUUID().toString()
        val signature = computeSignature(method, path, timestamp, nonce, body)

        return mapOf(
            "X-Client-ID" to clientId,
            "X-HMAC-Signature" to signature,
            "X-HMAC-Timestamp" to timestamp,
            "X-HMAC-Nonce" to nonce,
        )
    }

    /**
     * Computa a assinatura HMAC-SHA256 e retorna em Base64.
     */
    internal fun computeSignature(
        method: String,
        path: String,
        timestamp: String,
        nonce: String,
        body: String?,
    ): String {
        val payload = buildString {
            append(method.uppercase())
            append('\n')
            append(path)
            append('\n')
            append(timestamp)
            append('\n')
            append(nonce)
            append('\n')
            append(body.orEmpty())
        }

        val mac = Mac.getInstance(HMAC_ALGORITHM)
        val keySpec = SecretKeySpec(hmacSecret.toByteArray(Charsets.UTF_8), HMAC_ALGORITHM)
        mac.init(keySpec)

        val rawHmac = mac.doFinal(payload.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(rawHmac)
    }

    companion object {
        private const val HMAC_ALGORITHM = "HmacSHA256"

        private val ISO_FORMATTER: DateTimeFormatter =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
                .withZone(ZoneOffset.UTC)
    }
}
