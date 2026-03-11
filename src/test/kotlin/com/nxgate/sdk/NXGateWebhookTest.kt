package com.nxgate.sdk

import com.nxgate.sdk.model.WebhookEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class NXGateWebhookTest {

    @Test
    fun `deve parsear evento cash-in paid`() {
        val json = """
        {
            "type": "QR_CODE_COPY_AND_PASTE_PAID",
            "status": "paid",
            "worked": true,
            "data": {
                "amount": 100.50,
                "status": "paid",
                "worked": true,
                "tag": "tag123",
                "tx_id": "tx-abc-123",
                "end_to_end": "E2E123",
                "payment_date": "2024-01-15T10:30:00Z",
                "debtor_name": "Joao da Silva",
                "debtor_document": "12345678901",
                "type_document": "CPF",
                "magic_id": "magic-001",
                "fee": 1.50
            }
        }
        """.trimIndent()

        val event = NXGateWebhook.parse(json)
        assertIs<WebhookEvent.CashIn.Paid>(event)
        assertEquals("QR_CODE_COPY_AND_PASTE_PAID", event.type)
        assertEquals("paid", event.status)
        assertEquals(true, event.worked)
        assertEquals(100.50, event.data.amount)
        assertEquals("tx-abc-123", event.data.txId)
        assertEquals("E2E123", event.data.endToEnd)
        assertEquals("Joao da Silva", event.data.debtorName)
        assertEquals("12345678901", event.data.debtorDocument)
        assertEquals("magic-001", event.data.magicId)
        assertEquals(1.50, event.data.fee)
    }

    @Test
    fun `deve parsear evento cash-in refunded`() {
        val json = """
        {
            "type": "QR_CODE_COPY_AND_PASTE_REFUNDED",
            "status": "refunded",
            "worked": true,
            "data": {
                "amount": 50.00,
                "tx_id": "tx-refund-001"
            }
        }
        """.trimIndent()

        val event = NXGateWebhook.parse(json)
        assertIs<WebhookEvent.CashIn.Refunded>(event)
        assertEquals("QR_CODE_COPY_AND_PASTE_REFUNDED", event.type)
        assertEquals(50.00, event.data.amount)
        assertEquals("tx-refund-001", event.data.txId)
    }

    @Test
    fun `deve parsear evento cash-out success`() {
        val json = """
        {
            "type": "PIX_CASHOUT_SUCCESS",
            "status": "success",
            "worked": true,
            "idTransaction": "txn-out-001",
            "amount": 200.00,
            "key": "12345678901",
            "end_to_end": "E2EOUT123",
            "payment_date": "2024-01-15T14:00:00Z",
            "magic_id": "magic-out-001",
            "fee": 2.00
        }
        """.trimIndent()

        val event = NXGateWebhook.parse(json)
        assertIs<WebhookEvent.CashOut.Success>(event)
        assertEquals("PIX_CASHOUT_SUCCESS", event.type)
        assertEquals("txn-out-001", event.idTransaction)
        assertEquals(200.00, event.amount)
        assertEquals("12345678901", event.key)
        assertEquals("E2EOUT123", event.endToEnd)
        assertEquals(2.00, event.fee)
    }

    @Test
    fun `deve parsear evento cash-out error`() {
        val json = """
        {
            "type": "PIX_CASHOUT_ERROR",
            "status": "error",
            "worked": false,
            "idTransaction": "txn-err-001",
            "amount": 150.00,
            "key": "98765432100",
            "error": "Chave PIX invalida"
        }
        """.trimIndent()

        val event = NXGateWebhook.parse(json)
        assertIs<WebhookEvent.CashOut.Error>(event)
        assertEquals("PIX_CASHOUT_ERROR", event.type)
        assertEquals("Chave PIX invalida", event.error)
        assertEquals(false, event.worked)
    }

    @Test
    fun `deve parsear evento cash-out refunded`() {
        val json = """
        {
            "type": "PIX_CASHOUT_REFUNDED",
            "status": "refunded",
            "worked": true,
            "idTransaction": "txn-ref-001",
            "amount": 75.00
        }
        """.trimIndent()

        val event = NXGateWebhook.parse(json)
        assertIs<WebhookEvent.CashOut.Refunded>(event)
        assertEquals("PIX_CASHOUT_REFUNDED", event.type)
        assertEquals(75.00, event.amount)
    }

    @Test
    fun `deve retornar Unknown para tipo desconhecido`() {
        val json = """
        {
            "type": "UNKNOWN_EVENT_TYPE",
            "status": "unknown"
        }
        """.trimIndent()

        val event = NXGateWebhook.parse(json)
        assertIs<WebhookEvent.Unknown>(event)
        assertEquals("UNKNOWN_EVENT_TYPE", event.type)
        assertNotNull(event.rawJson)
    }

    @Test
    fun `deve falhar com JSON vazio`() {
        assertFailsWith<NXGateException> {
            NXGateWebhook.parse("")
        }
    }

    @Test
    fun `deve falhar com JSON em branco`() {
        assertFailsWith<NXGateException> {
            NXGateWebhook.parse("   ")
        }
    }

    @Test
    fun `deve falhar sem campo type`() {
        val json = """{"status": "ok", "worked": true}"""

        val ex = assertFailsWith<NXGateException> {
            NXGateWebhook.parse(json)
        }
        assertTrue(ex.message!!.contains("type"))
    }

    @Test
    fun `deve falhar com JSON invalido`() {
        assertFailsWith<NXGateException> {
            NXGateWebhook.parse("{invalid json}")
        }
    }

    @Test
    fun `isCashInType deve funcionar corretamente`() {
        assertTrue(NXGateWebhook.isCashInType("QR_CODE_COPY_AND_PASTE_PAID"))
        assertTrue(NXGateWebhook.isCashInType("QR_CODE_COPY_AND_PASTE_REFUNDED"))
        assertTrue(!NXGateWebhook.isCashInType("PIX_CASHOUT_SUCCESS"))
        assertTrue(!NXGateWebhook.isCashInType("UNKNOWN"))
    }

    @Test
    fun `isCashOutType deve funcionar corretamente`() {
        assertTrue(NXGateWebhook.isCashOutType("PIX_CASHOUT_SUCCESS"))
        assertTrue(NXGateWebhook.isCashOutType("PIX_CASHOUT_ERROR"))
        assertTrue(NXGateWebhook.isCashOutType("PIX_CASHOUT_REFUNDED"))
        assertTrue(!NXGateWebhook.isCashOutType("QR_CODE_COPY_AND_PASTE_PAID"))
    }

    @Test
    fun `when expression deve ser exaustiva com sealed class`() {
        val json = """
        {
            "type": "QR_CODE_COPY_AND_PASTE_PAID",
            "status": "paid",
            "data": {"amount": 10.0, "tx_id": "tx1"}
        }
        """.trimIndent()

        val event = NXGateWebhook.parse(json)

        // Verifica que when e exaustivo (sem else)
        val result: String = when (event) {
            is WebhookEvent.CashIn.Paid -> "paid"
            is WebhookEvent.CashIn.Refunded -> "refunded"
            is WebhookEvent.CashOut.Success -> "success"
            is WebhookEvent.CashOut.Error -> "error"
            is WebhookEvent.CashOut.Refunded -> "cashout-refunded"
            is WebhookEvent.Unknown -> "unknown"
        }

        assertEquals("paid", result)
    }
}
