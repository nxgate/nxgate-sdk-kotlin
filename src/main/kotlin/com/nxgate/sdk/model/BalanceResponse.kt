package com.nxgate.sdk.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Resposta da consulta de saldo.
 */
@Serializable
data class BalanceResponse(
    @SerialName("balance") val balance: Double? = null,
    @SerialName("blocked") val blocked: Double? = null,
    @SerialName("available") val available: Double? = null,
)
