package com.nxgate.sdk

import com.nxgate.sdk.model.*
import kotlinx.serialization.json.Json

/**
 * Parser de eventos webhook da NXGATE.
 *
 * Retorna uma sealed class [WebhookEvent] que permite pattern matching idiomatico:
 *
 * ```kotlin
 * val event = NXGateWebhook.parse(jsonString)
 *
 * when (event) {
 *     is WebhookEvent.CashIn.Paid -> {
 *         println("PIX pago: ${event.data.txId}")
 *         println("Valor: R$ ${event.data.amount}")
 *     }
 *     is WebhookEvent.CashIn.Refunded -> {
 *         println("PIX estornado: ${event.data.txId}")
 *     }
 *     is WebhookEvent.CashOut.Success -> {
 *         println("Saque OK: ${event.idTransaction}")
 *     }
 *     is WebhookEvent.CashOut.Error -> {
 *         println("Saque erro: ${event.error}")
 *     }
 *     is WebhookEvent.CashOut.Refunded -> {
 *         println("Saque estornado: ${event.idTransaction}")
 *     }
 *     is WebhookEvent.Unknown -> {
 *         println("Evento desconhecido: ${event.type}")
 *     }
 * }
 * ```
 */
object NXGateWebhook {

    private val json = Json { ignoreUnknownKeys = true }

    private val CASH_IN_TYPES = setOf(
        "QR_CODE_COPY_AND_PASTE_PAID",
        "QR_CODE_COPY_AND_PASTE_REFUNDED",
    )

    private val CASH_OUT_TYPES = setOf(
        "PIX_CASHOUT_SUCCESS",
        "PIX_CASHOUT_ERROR",
        "PIX_CASHOUT_REFUNDED",
    )

    /**
     * Faz o parse de uma string JSON de webhook e retorna o evento tipado.
     *
     * @param jsonString string JSON do webhook
     * @return [WebhookEvent] com o subtipo correto
     * @throws NXGateException se o JSON for invalido ou nao contiver o campo 'type'
     */
    fun parse(jsonString: String): WebhookEvent {
        if (jsonString.isBlank()) {
            throw NXGateException("JSON do webhook esta vazio")
        }

        val probe = try {
            json.decodeFromString(WebhookTypeProbe.serializer(), jsonString)
        } catch (e: Exception) {
            throw NXGateException("Erro ao fazer parse do webhook: ${e.message}", e)
        }

        val type = probe.type
            ?: throw NXGateException("JSON do webhook nao contem o campo 'type'")

        return when (type) {
            in CASH_IN_TYPES -> parseCashIn(jsonString, type)
            in CASH_OUT_TYPES -> parseCashOut(jsonString, type)
            else -> WebhookEvent.Unknown(
                type = type,
                status = probe.status,
                worked = probe.worked,
                rawJson = jsonString,
            )
        }
    }

    private fun parseCashIn(jsonString: String, type: String): WebhookEvent.CashIn {
        val dto = json.decodeFromString(CashInWebhookDto.serializer(), jsonString)
        return when (type) {
            "QR_CODE_COPY_AND_PASTE_PAID" -> WebhookEvent.CashIn.Paid(
                type = dto.type,
                status = dto.status,
                worked = dto.worked,
                data = dto.data,
            )
            "QR_CODE_COPY_AND_PASTE_REFUNDED" -> WebhookEvent.CashIn.Refunded(
                type = dto.type,
                status = dto.status,
                worked = dto.worked,
                data = dto.data,
            )
            else -> error("Unreachable: $type")
        }
    }

    private fun parseCashOut(jsonString: String, type: String): WebhookEvent.CashOut {
        val dto = json.decodeFromString(CashOutWebhookDto.serializer(), jsonString)
        return when (type) {
            "PIX_CASHOUT_SUCCESS" -> WebhookEvent.CashOut.Success(
                type = dto.type,
                status = dto.status,
                worked = dto.worked,
                idTransaction = dto.idTransaction,
                amount = dto.amount,
                key = dto.key,
                endToEnd = dto.endToEnd,
                paymentDate = dto.paymentDate,
                magicId = dto.magicId,
                fee = dto.fee,
            )
            "PIX_CASHOUT_ERROR" -> WebhookEvent.CashOut.Error(
                type = dto.type,
                status = dto.status,
                worked = dto.worked,
                idTransaction = dto.idTransaction,
                amount = dto.amount,
                key = dto.key,
                endToEnd = dto.endToEnd,
                paymentDate = dto.paymentDate,
                magicId = dto.magicId,
                fee = dto.fee,
                error = dto.error,
            )
            "PIX_CASHOUT_REFUNDED" -> WebhookEvent.CashOut.Refunded(
                type = dto.type,
                status = dto.status,
                worked = dto.worked,
                idTransaction = dto.idTransaction,
                amount = dto.amount,
                key = dto.key,
                endToEnd = dto.endToEnd,
                paymentDate = dto.paymentDate,
                magicId = dto.magicId,
                fee = dto.fee,
            )
            else -> error("Unreachable: $type")
        }
    }

    /**
     * Verifica se um tipo de evento e cash-in.
     */
    fun isCashInType(type: String): Boolean = type in CASH_IN_TYPES

    /**
     * Verifica se um tipo de evento e cash-out.
     */
    fun isCashOutType(type: String): Boolean = type in CASH_OUT_TYPES
}
