package com.nxgate.sdk.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Resposta da consulta de transacao.
 */
@Serializable
data class TransactionResponse(
    @SerialName("idTransaction") val idTransaction: String? = null,
    @SerialName("status") val status: String? = null,
    @SerialName("amount") val amount: Double? = null,
    @SerialName("paidAt") val paidAt: String? = null,
    @SerialName("endToEnd") val endToEnd: String? = null,
    @SerialName("type") val type: String? = null,
    @SerialName("createdAt") val createdAt: String? = null,
    @SerialName("updatedAt") val updatedAt: String? = null,
    @SerialName("magic_id") val magicId: String? = null,
    @SerialName("fee") val fee: Double? = null,
)
