package com.nxgate.sdk.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Eventos de webhook da NXGATE modelados como sealed class.
 *
 * Permite uso idiomatico com `when`:
 * ```kotlin
 * when (event) {
 *     is WebhookEvent.CashIn.Paid -> println("Pago: ${event.data.txId}")
 *     is WebhookEvent.CashIn.Refunded -> println("Estornado: ${event.data.txId}")
 *     is WebhookEvent.CashOut.Success -> println("Saque OK: ${event.idTransaction}")
 *     is WebhookEvent.CashOut.Error -> println("Saque erro: ${event.error}")
 *     is WebhookEvent.CashOut.Refunded -> println("Saque estornado: ${event.idTransaction}")
 *     is WebhookEvent.Unknown -> println("Evento desconhecido: ${event.type}")
 * }
 * ```
 */
sealed class WebhookEvent {
    abstract val type: String
    abstract val status: String?
    abstract val worked: Boolean?

    /** Eventos de cash-in (recebimento PIX). */
    sealed class CashIn : WebhookEvent() {
        abstract val data: CashInData

        /** QR Code PIX pago com sucesso. */
        data class Paid(
            override val type: String,
            override val status: String?,
            override val worked: Boolean?,
            override val data: CashInData,
        ) : CashIn()

        /** QR Code PIX estornado. */
        data class Refunded(
            override val type: String,
            override val status: String?,
            override val worked: Boolean?,
            override val data: CashInData,
        ) : CashIn()
    }

    /** Eventos de cash-out (saque PIX). */
    sealed class CashOut : WebhookEvent() {
        abstract val idTransaction: String?
        abstract val amount: Double?
        abstract val key: String?
        abstract val endToEnd: String?
        abstract val paymentDate: String?
        abstract val magicId: String?
        abstract val fee: Double?

        /** Saque PIX realizado com sucesso. */
        data class Success(
            override val type: String,
            override val status: String?,
            override val worked: Boolean?,
            override val idTransaction: String?,
            override val amount: Double?,
            override val key: String?,
            override val endToEnd: String?,
            override val paymentDate: String?,
            override val magicId: String?,
            override val fee: Double?,
        ) : CashOut()

        /** Erro no saque PIX. */
        data class Error(
            override val type: String,
            override val status: String?,
            override val worked: Boolean?,
            override val idTransaction: String?,
            override val amount: Double?,
            override val key: String?,
            override val endToEnd: String?,
            override val paymentDate: String?,
            override val magicId: String?,
            override val fee: Double?,
            val error: String?,
        ) : CashOut()

        /** Saque PIX estornado. */
        data class Refunded(
            override val type: String,
            override val status: String?,
            override val worked: Boolean?,
            override val idTransaction: String?,
            override val amount: Double?,
            override val key: String?,
            override val endToEnd: String?,
            override val paymentDate: String?,
            override val magicId: String?,
            override val fee: Double?,
        ) : CashOut()
    }

    /** Evento com tipo desconhecido. */
    data class Unknown(
        override val type: String,
        override val status: String?,
        override val worked: Boolean?,
        val rawJson: String,
    ) : WebhookEvent()
}

/**
 * Dados internos do evento cash-in.
 */
@Serializable
data class CashInData(
    @SerialName("amount") val amount: Double? = null,
    @SerialName("status") val status: String? = null,
    @SerialName("worked") val worked: Boolean? = null,
    @SerialName("tag") val tag: String? = null,
    @SerialName("tx_id") val txId: String? = null,
    @SerialName("end_to_end") val endToEnd: String? = null,
    @SerialName("payment_date") val paymentDate: String? = null,
    @SerialName("debtor_name") val debtorName: String? = null,
    @SerialName("debtor_document") val debtorDocument: String? = null,
    @SerialName("type_document") val typeDocument: String? = null,
    @SerialName("magic_id") val magicId: String? = null,
    @SerialName("fee") val fee: Double? = null,
)

/**
 * DTO interno para deserializacao de cash-in webhook.
 */
@Serializable
internal data class CashInWebhookDto(
    @SerialName("type") val type: String,
    @SerialName("status") val status: String? = null,
    @SerialName("worked") val worked: Boolean? = null,
    @SerialName("data") val data: CashInData = CashInData(),
)

/**
 * DTO interno para deserializacao de cash-out webhook.
 */
@Serializable
internal data class CashOutWebhookDto(
    @SerialName("type") val type: String,
    @SerialName("status") val status: String? = null,
    @SerialName("worked") val worked: Boolean? = null,
    @SerialName("idTransaction") val idTransaction: String? = null,
    @SerialName("amount") val amount: Double? = null,
    @SerialName("key") val key: String? = null,
    @SerialName("end_to_end") val endToEnd: String? = null,
    @SerialName("payment_date") val paymentDate: String? = null,
    @SerialName("magic_id") val magicId: String? = null,
    @SerialName("fee") val fee: Double? = null,
    @SerialName("error") val error: String? = null,
)

/**
 * DTO generico para detectar o tipo do webhook.
 */
@Serializable
internal data class WebhookTypeProbe(
    @SerialName("type") val type: String? = null,
    @SerialName("status") val status: String? = null,
    @SerialName("worked") val worked: Boolean? = null,
)
