package com.nxgate.sdk

import com.nxgate.sdk.model.*
import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.delay
import kotlinx.serialization.json.*
import java.io.Closeable
import java.net.URLEncoder
import kotlin.math.pow

/**
 * Cliente principal do SDK NXGATE PIX para Kotlin.
 *
 * Gerencia automaticamente a autenticacao OAuth2, assinatura HMAC (quando configurada),
 * e retry com exponential backoff em erros 503.
 *
 * ## Uso com DSL
 * ```kotlin
 * val nx = nxgate {
 *     clientId = "nxgate_xxx"
 *     clientSecret = "secret"
 *     hmacSecret = "optional"  // opcional
 * }
 *
 * // Gerar cobranca PIX
 * val charge = nx.pixGenerate {
 *     valor = 100.00
 *     nomePagador = "Joao da Silva"
 *     documentoPagador = "12345678901"
 * }
 *
 * println("QR Code: ${charge.paymentCode}")
 * println("ID: ${charge.idTransaction}")
 *
 * // Nao esqueca de fechar quando terminar
 * nx.close()
 * ```
 *
 * ## Uso com use (auto-close)
 * ```kotlin
 * nxgate {
 *     clientId = "nxgate_xxx"
 *     clientSecret = "secret"
 * }.use { nx ->
 *     val balance = nx.getBalance()
 *     println("Saldo: R$ ${balance.available}")
 * }
 * ```
 */
class NXGate private constructor(
    private val config: NXGateConfig,
    private val httpClient: HttpClient,
) : Closeable {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
        explicitNulls = false
    }

    private val tokenManager = TokenManager(config, httpClient, json)
    private val hmacSigner: HmacSigner? =
        if (config.hasHmacSecret) HmacSigner(config.hmacSecret!!, config.clientId) else null

    // ============================
    // API Methods
    // ============================

    /**
     * Gera uma cobranca PIX (cash-in) e retorna o QR Code.
     *
     * ```kotlin
     * val charge = nx.pixGenerate {
     *     valor = 100.00
     *     nomePagador = "Joao da Silva"
     *     documentoPagador = "12345678901"
     *     descricao = "Pedido #123"
     * }
     * ```
     */
    suspend fun pixGenerate(block: PixGenerateRequestBuilder.() -> Unit): PixGenerateResponse =
        pixGenerate(pixGenerateRequest(block))

    /**
     * Gera uma cobranca PIX (cash-in) e retorna o QR Code.
     */
    suspend fun pixGenerate(request: PixGenerateRequest): PixGenerateResponse {
        val body = json.encodeToString(PixGenerateRequest.serializer(), request)
        val response = doPost("/pix/gerar", body)
        return json.decodeFromString(PixGenerateResponse.serializer(), response)
    }

    /**
     * Realiza um saque PIX (cash-out).
     *
     * ```kotlin
     * val withdraw = nx.pixWithdraw {
     *     valor = 50.00
     *     chavePix = "12345678901"
     *     tipoChave = PixKeyType.CPF
     * }
     * ```
     */
    suspend fun pixWithdraw(block: PixWithdrawRequestBuilder.() -> Unit): PixWithdrawResponse =
        pixWithdraw(pixWithdrawRequest(block))

    /**
     * Realiza um saque PIX (cash-out).
     */
    suspend fun pixWithdraw(request: PixWithdrawRequest): PixWithdrawResponse {
        val body = json.encodeToString(PixWithdrawRequest.serializer(), request)
        val response = doPost("/pix/sacar", body)
        return json.decodeFromString(PixWithdrawResponse.serializer(), response)
    }

    /**
     * Consulta o saldo da conta.
     *
     * ```kotlin
     * val balance = nx.getBalance()
     * println("Disponivel: R$ ${balance.available}")
     * println("Bloqueado: R$ ${balance.blocked}")
     * ```
     */
    suspend fun getBalance(): BalanceResponse {
        val response = doGet("/v1/balance")
        return json.decodeFromString(BalanceResponse.serializer(), response)
    }

    /**
     * Consulta uma transacao pelo tipo e ID.
     *
     * @param type tipo da transacao ("cash-in" ou "cash-out")
     * @param txid ID da transacao
     */
    suspend fun getTransaction(type: String, txid: String): TransactionResponse {
        require(type.isNotBlank()) { "O tipo da transacao e obrigatorio (cash-in ou cash-out)" }
        require(txid.isNotBlank()) { "O txid da transacao e obrigatorio" }
        val path = "/v1/transactions?type=${urlEncode(type)}&txid=${urlEncode(txid)}"
        val response = doGet(path)
        return json.decodeFromString(TransactionResponse.serializer(), response)
    }

    /**
     * Invalida o token cacheado, forcando renovacao na proxima chamada.
     */
    suspend fun invalidateToken() {
        tokenManager.invalidate()
    }

    /**
     * Fecha o cliente HTTP e libera recursos.
     */
    override fun close() {
        httpClient.close()
    }

    // ============================
    // HTTP Layer
    // ============================

    private suspend fun doPost(path: String, body: String): String =
        executeWithRetry("POST", path, body)

    private suspend fun doGet(path: String): String =
        executeWithRetry("GET", path, null)

    private suspend fun executeWithRetry(method: String, path: String, body: String?): String {
        var lastException: NXGateException? = null
        val maxAttempts = config.maxRetries + 1

        repeat(maxAttempts) { attempt ->
            try {
                return execute(method, path, body)
            } catch (e: NXGateException) {
                lastException = e
                if (e.code == 503 && attempt < maxAttempts - 1) {
                    val delayMs = (2.0.pow(attempt) * 1000).toLong()
                    delay(delayMs)
                } else {
                    throw e
                }
            }
        }

        throw lastException!!
    }

    private suspend fun execute(method: String, path: String, body: String?): String {
        try {
            val token = tokenManager.getToken()

            val response = httpClient.request("${config.baseUrl}$path") {
                this.method = HttpMethod.parse(method.uppercase())
                contentType(ContentType.Application.Json)
                accept(ContentType.Application.Json)
                header("User-Agent", USER_AGENT)
                header("Authorization", "Bearer $token")
                timeout {
                    requestTimeoutMillis = config.requestTimeout.inWholeMilliseconds
                }

                // HMAC signing
                hmacSigner?.sign(method, path, body)?.forEach { (key, value) ->
                    header(key, value)
                }

                // Body
                if (method.equals("POST", ignoreCase = true)) {
                    setBody(body.orEmpty())
                }
            }

            val statusCode = response.status.value
            val responseBody = response.bodyAsText()

            if (statusCode in 200..299) {
                return responseBody
            }

            // Parse error response
            var title = "API Error"
            var description = responseBody
            var status = "error"

            try {
                val errorJson = json.parseToJsonElement(responseBody).jsonObject
                errorJson["title"]?.jsonPrimitive?.contentOrNull?.let { title = it }
                (errorJson["message"] ?: errorJson["description"])
                    ?.jsonPrimitive?.contentOrNull?.let { description = it }
                errorJson["status"]?.jsonPrimitive?.contentOrNull?.let { status = it }
            } catch (_: Exception) {
                // Keep raw response body as description
            }

            throw NXGateException(statusCode, title, description, status)

        } catch (e: NXGateException) {
            throw e
        } catch (e: Exception) {
            throw NXGateException("Erro na requisicao: ${e.message}", e)
        }
    }

    companion object {
        private const val SDK_VERSION = "1.0.0"
        private const val USER_AGENT = "nxgate-sdk-kotlin/$SDK_VERSION"

        /**
         * Cria uma instancia [NXGate] a partir de uma [NXGateConfig].
         */
        fun create(config: NXGateConfig): NXGate {
            val httpClient = HttpClient(CIO) {
                engine {
                    requestTimeout = config.requestTimeout.inWholeMilliseconds
                }
                install(HttpTimeout) {
                    connectTimeoutMillis = config.connectTimeout.inWholeMilliseconds
                    requestTimeoutMillis = config.requestTimeout.inWholeMilliseconds
                }
            }
            return NXGate(config, httpClient)
        }

        /**
         * Cria uma instancia [NXGate] para testes, injetando um [HttpClient] custom.
         */
        internal fun createForTesting(config: NXGateConfig, httpClient: HttpClient): NXGate =
            NXGate(config, httpClient)

        private fun urlEncode(value: String): String =
            URLEncoder.encode(value, Charsets.UTF_8.name())
    }
}

/**
 * Cria uma instancia [NXGate] usando DSL de configuracao.
 *
 * ```kotlin
 * val nx = nxgate {
 *     clientId = "nxgate_xxx"
 *     clientSecret = "secret"
 *     hmacSecret = "optional"
 * }
 * ```
 */
inline fun nxgate(block: NXGateConfigBuilder.() -> Unit): NXGate =
    NXGate.create(nxgateConfig(block))

/**
 * Cria uma instancia [NXGate] e executa o [block] dentro de um escopo,
 * fechando o cliente automaticamente ao final.
 *
 * ```kotlin
 * nxgate({
 *     clientId = "nxgate_xxx"
 *     clientSecret = "secret"
 * }) { nx ->
 *     val balance = nx.getBalance()
 *     println("Saldo: R$ ${balance.available}")
 * }
 * ```
 */
suspend inline fun <T> withNXGate(
    config: NXGateConfigBuilder.() -> Unit,
    block: (NXGate) -> T,
): T = nxgate(config).use(block)
