package com.nxgate.sdk.model

import com.nxgate.sdk.NXGateDsl
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Request para geracao de cobranca PIX (cash-in).
 *
 * ```kotlin
 * val request = pixGenerateRequest {
 *     valor = 100.00
 *     nomePagador = "Joao da Silva"
 *     documentoPagador = "12345678901"
 *     descricao = "Pagamento pedido #123"
 * }
 * ```
 */
@Serializable
data class PixGenerateRequest(
    @SerialName("valor") val valor: Double,
    @SerialName("nome_pagador") val nomePagador: String,
    @SerialName("documento_pagador") val documentoPagador: String,
    @SerialName("forcar_pagador") val forcarPagador: Boolean? = null,
    @SerialName("email_pagador") val emailPagador: String? = null,
    @SerialName("celular") val celular: String? = null,
    @SerialName("descricao") val descricao: String? = null,
    @SerialName("webhook") val webhook: String? = null,
    @SerialName("magic_id") val magicId: String? = null,
    @SerialName("api_key") val apiKey: String? = null,
    @SerialName("split_users") val splitUsers: List<SplitUser>? = null,
)

/**
 * Representa um usuario de split de pagamento.
 */
@Serializable
data class SplitUser(
    @SerialName("username") val username: String,
    @SerialName("percentage") val percentage: Double,
)

/**
 * DSL builder para [PixGenerateRequest].
 */
@NXGateDsl
class PixGenerateRequestBuilder {
    /** Valor da cobranca em reais (obrigatorio, > 0). */
    var valor: Double = 0.0

    /** Nome do pagador (obrigatorio). */
    var nomePagador: String = ""

    /** CPF/CNPJ do pagador (obrigatorio). */
    var documentoPagador: String = ""

    /** Forcar dados do pagador. */
    var forcarPagador: Boolean? = null

    /** Email do pagador. */
    var emailPagador: String? = null

    /** Celular do pagador. */
    var celular: String? = null

    /** Descricao da cobranca. */
    var descricao: String? = null

    /** URL do webhook para notificacoes. */
    var webhook: String? = null

    /** ID magico para rastreamento. */
    var magicId: String? = null

    /** Chave de API. */
    var apiKey: String? = null

    private var splitUsers: MutableList<SplitUser>? = null

    /** Adiciona um usuario de split. */
    fun splitUser(username: String, percentage: Double) {
        if (splitUsers == null) splitUsers = mutableListOf()
        splitUsers!!.add(SplitUser(username, percentage))
    }

    fun build(): PixGenerateRequest {
        require(valor > 0) { "valor e obrigatorio e deve ser maior que zero" }
        require(nomePagador.isNotBlank()) { "nomePagador e obrigatorio" }
        require(documentoPagador.isNotBlank()) { "documentoPagador e obrigatorio" }
        return PixGenerateRequest(
            valor = valor,
            nomePagador = nomePagador,
            documentoPagador = documentoPagador,
            forcarPagador = forcarPagador,
            emailPagador = emailPagador,
            celular = celular,
            descricao = descricao,
            webhook = webhook,
            magicId = magicId,
            apiKey = apiKey,
            splitUsers = splitUsers?.toList(),
        )
    }
}

/**
 * Cria um [PixGenerateRequest] usando DSL.
 */
inline fun pixGenerateRequest(block: PixGenerateRequestBuilder.() -> Unit): PixGenerateRequest =
    PixGenerateRequestBuilder().apply(block).build()
