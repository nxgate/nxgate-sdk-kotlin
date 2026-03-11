package com.nxgate.sdk.model

import com.nxgate.sdk.NXGateDsl
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Request para saque PIX (cash-out).
 *
 * ```kotlin
 * val request = pixWithdrawRequest {
 *     valor = 50.00
 *     chavePix = "12345678901"
 *     tipoChave = PixKeyType.CPF
 * }
 * ```
 */
@Serializable
data class PixWithdrawRequest(
    @SerialName("valor") val valor: Double,
    @SerialName("chave_pix") val chavePix: String,
    @SerialName("tipo_chave") val tipoChave: String,
    @SerialName("documento") val documento: String? = null,
    @SerialName("webhook") val webhook: String? = null,
    @SerialName("magic_id") val magicId: String? = null,
    @SerialName("api_key") val apiKey: String? = null,
)

/**
 * DSL builder para [PixWithdrawRequest].
 */
@NXGateDsl
class PixWithdrawRequestBuilder {
    /** Valor do saque em reais (obrigatorio, > 0). */
    var valor: Double = 0.0

    /** Chave PIX do destinatario (obrigatorio). */
    var chavePix: String = ""

    /** Tipo da chave PIX (obrigatorio). */
    var tipoChave: PixKeyType? = null

    /** CPF/CNPJ do destinatario. */
    var documento: String? = null

    /** URL do webhook para notificacoes. */
    var webhook: String? = null

    /** ID magico para rastreamento. */
    var magicId: String? = null

    /** Chave de API. */
    var apiKey: String? = null

    fun build(): PixWithdrawRequest {
        require(valor > 0) { "valor e obrigatorio e deve ser maior que zero" }
        require(chavePix.isNotBlank()) { "chavePix e obrigatorio" }
        requireNotNull(tipoChave) { "tipoChave e obrigatorio" }
        return PixWithdrawRequest(
            valor = valor,
            chavePix = chavePix,
            tipoChave = tipoChave!!.value,
            documento = documento,
            webhook = webhook,
            magicId = magicId,
            apiKey = apiKey,
        )
    }
}

/**
 * Cria um [PixWithdrawRequest] usando DSL.
 */
inline fun pixWithdrawRequest(block: PixWithdrawRequestBuilder.() -> Unit): PixWithdrawRequest =
    PixWithdrawRequestBuilder().apply(block).build()
