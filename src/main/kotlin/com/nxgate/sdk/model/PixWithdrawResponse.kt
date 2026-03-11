package com.nxgate.sdk.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Resposta do saque PIX (cash-out).
 */
@Serializable
data class PixWithdrawResponse(
    @SerialName("status") val status: String? = null,
    @SerialName("message") val message: String? = null,
    @SerialName("internalreference") val internalReference: String? = null,
)
