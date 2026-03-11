package com.nxgate.sdk.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Resposta da geracao de cobranca PIX (cash-in).
 */
@Serializable
data class PixGenerateResponse(
    @SerialName("status") val status: String? = null,
    @SerialName("message") val message: String? = null,
    @SerialName("paymentCode") val paymentCode: String? = null,
    @SerialName("idTransaction") val idTransaction: String? = null,
    @SerialName("paymentCodeBase64") val paymentCodeBase64: String? = null,
)
