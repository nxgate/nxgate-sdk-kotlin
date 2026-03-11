package com.nxgate.sdk.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Tipos de chave PIX suportados.
 */
@Serializable
enum class PixKeyType(val value: String) {
    @SerialName("CPF") CPF("CPF"),
    @SerialName("CNPJ") CNPJ("CNPJ"),
    @SerialName("PHONE") PHONE("PHONE"),
    @SerialName("EMAIL") EMAIL("EMAIL"),
    @SerialName("RANDOM") RANDOM("RANDOM");

    override fun toString(): String = value

    companion object {
        fun fromValue(value: String): PixKeyType =
            entries.firstOrNull { it.value.equals(value, ignoreCase = true) }
                ?: throw IllegalArgumentException("Tipo de chave PIX desconhecido: $value")
    }
}
