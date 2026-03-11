package com.nxgate.sdk

import com.nxgate.sdk.model.PixKeyType
import io.ktor.client.*
import io.ktor.client.engine.mock.*
import io.ktor.client.plugins.*
import io.ktor.http.*
import io.ktor.utils.io.*
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull

class NXGateTest {

    private val testConfig = nxgateConfig {
        clientId = "test_client_id"
        clientSecret = "test_client_secret"
        maxRetries = 0
    }

    private fun mockClient(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData): HttpClient {
        return HttpClient(MockEngine { request -> handler(request) }) {
            install(HttpTimeout) {
                requestTimeoutMillis = 30_000
                connectTimeoutMillis = 10_000
            }
        }
    }

    private fun tokenThenApiResponse(
        apiPath: String,
        apiResponseBody: String,
        apiStatusCode: HttpStatusCode = HttpStatusCode.OK,
    ): HttpClient = mockClient { request ->
        when {
            request.url.encodedPath.contains("/oauth2/token") -> respond(
                content = ByteReadChannel("""{"access_token":"test-token","expires_in":3600}"""),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
            request.url.encodedPath.contains(apiPath) -> respond(
                content = ByteReadChannel(apiResponseBody),
                status = apiStatusCode,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
            else -> respond(
                content = ByteReadChannel("Not Found"),
                status = HttpStatusCode.NotFound,
            )
        }
    }

    @Test
    fun `deve gerar cobranca PIX com sucesso`() = runTest {
        val responseBody = """
        {
            "status": "success",
            "message": "QR Code gerado com sucesso",
            "paymentCode": "00020126580014br.gov.bcb.pix",
            "idTransaction": "txn-123",
            "paymentCodeBase64": "data:image/png;base64,..."
        }
        """.trimIndent()

        val client = tokenThenApiResponse("/pix/gerar", responseBody)
        val nxgate = NXGate.createForTesting(testConfig, client)

        val result = nxgate.pixGenerate {
            valor = 100.00
            nomePagador = "Joao da Silva"
            documentoPagador = "12345678901"
        }

        assertEquals("success", result.status)
        assertEquals("txn-123", result.idTransaction)
        assertNotNull(result.paymentCode)
        assertNotNull(result.paymentCodeBase64)
    }

    @Test
    fun `deve realizar saque PIX com sucesso`() = runTest {
        val responseBody = """
        {
            "status": "success",
            "message": "Saque realizado",
            "internalreference": "ref-456"
        }
        """.trimIndent()

        val client = tokenThenApiResponse("/pix/sacar", responseBody)
        val nxgate = NXGate.createForTesting(testConfig, client)

        val result = nxgate.pixWithdraw {
            valor = 50.00
            chavePix = "12345678901"
            tipoChave = PixKeyType.CPF
        }

        assertEquals("success", result.status)
        assertEquals("ref-456", result.internalReference)
    }

    @Test
    fun `deve consultar saldo com sucesso`() = runTest {
        val responseBody = """
        {
            "balance": 1000.50,
            "blocked": 200.00,
            "available": 800.50
        }
        """.trimIndent()

        val client = tokenThenApiResponse("/v1/balance", responseBody)
        val nxgate = NXGate.createForTesting(testConfig, client)

        val result = nxgate.getBalance()

        assertEquals(1000.50, result.balance)
        assertEquals(200.00, result.blocked)
        assertEquals(800.50, result.available)
    }

    @Test
    fun `deve consultar transacao com sucesso`() = runTest {
        val responseBody = """
        {
            "idTransaction": "txn-789",
            "status": "paid",
            "amount": 250.00,
            "type": "cash-in"
        }
        """.trimIndent()

        val client = tokenThenApiResponse("/v1/transactions", responseBody)
        val nxgate = NXGate.createForTesting(testConfig, client)

        val result = nxgate.getTransaction("cash-in", "txn-789")

        assertEquals("txn-789", result.idTransaction)
        assertEquals("paid", result.status)
        assertEquals(250.00, result.amount)
    }

    @Test
    fun `deve lancar NXGateException em erro HTTP`() = runTest {
        val errorBody = """
        {
            "title": "Bad Request",
            "message": "Campo valor invalido",
            "status": "error"
        }
        """.trimIndent()

        val client = tokenThenApiResponse("/pix/gerar", errorBody, HttpStatusCode.BadRequest)
        val nxgate = NXGate.createForTesting(testConfig, client)

        val ex = assertFailsWith<NXGateException> {
            nxgate.pixGenerate {
                valor = 100.00
                nomePagador = "Joao"
                documentoPagador = "123"
            }
        }

        assertEquals(400, ex.code)
        assertEquals("Bad Request", ex.title)
    }

    @Test
    fun `deve lancar NXGateException em falha de autenticacao`() = runTest {
        val client = mockClient { request ->
            respond(
                content = ByteReadChannel("""{"error":"invalid_client"}"""),
                status = HttpStatusCode.Unauthorized,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val nxgate = NXGate.createForTesting(testConfig, client)

        val ex = assertFailsWith<NXGateException> {
            nxgate.getBalance()
        }

        assertEquals(401, ex.code)
    }

    @Test
    fun `deve enviar headers HMAC quando configurado`() = runTest {
        val configWithHmac = nxgateConfig {
            clientId = "test_id"
            clientSecret = "test_secret"
            hmacSecret = "hmac_key_123"
            maxRetries = 0
        }

        var capturedHeaders: Map<String, List<String>>? = null

        val client = mockClient { request ->
            if (request.url.encodedPath.contains("/oauth2/token")) {
                respond(
                    content = ByteReadChannel("""{"access_token":"tok","expires_in":3600}"""),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            } else {
                capturedHeaders = request.headers.entries().associate { it.key to it.value }
                respond(
                    content = ByteReadChannel("""{"balance":100,"blocked":0,"available":100}"""),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        }

        val nxgate = NXGate.createForTesting(configWithHmac, client)
        nxgate.getBalance()

        assertNotNull(capturedHeaders)
        assertNotNull(capturedHeaders!!["X-Client-ID"])
        assertNotNull(capturedHeaders!!["X-HMAC-Signature"])
        assertNotNull(capturedHeaders!!["X-HMAC-Timestamp"])
        assertNotNull(capturedHeaders!!["X-HMAC-Nonce"])
        assertEquals("test_id", capturedHeaders!!["X-Client-ID"]?.first())
    }

    @Test
    fun `getTransaction deve validar tipo vazio`() = runTest {
        val client = tokenThenApiResponse("/v1/transactions", "{}")
        val nxgate = NXGate.createForTesting(testConfig, client)

        assertFailsWith<IllegalArgumentException> {
            nxgate.getTransaction("", "txid")
        }
    }

    @Test
    fun `getTransaction deve validar txid vazio`() = runTest {
        val client = tokenThenApiResponse("/v1/transactions", "{}")
        val nxgate = NXGate.createForTesting(testConfig, client)

        assertFailsWith<IllegalArgumentException> {
            nxgate.getTransaction("cash-in", "")
        }
    }

    @Test
    fun `deve enviar Authorization Bearer header`() = runTest {
        var authHeader: String? = null

        val client = mockClient { request ->
            if (request.url.encodedPath.contains("/oauth2/token")) {
                respond(
                    content = ByteReadChannel("""{"access_token":"my-token-abc","expires_in":3600}"""),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            } else {
                authHeader = request.headers["Authorization"]
                respond(
                    content = ByteReadChannel("""{"balance":100}"""),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        }

        val nxgate = NXGate.createForTesting(testConfig, client)
        nxgate.getBalance()

        assertEquals("Bearer my-token-abc", authHeader)
    }
}
