package com.nxgate.sdk

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Configuracao do SDK NXGATE.
 *
 * Use o DSL builder para criar:
 * ```kotlin
 * val config = nxgateConfig {
 *     clientId = "nxgate_xxx"
 *     clientSecret = "secret"
 *     hmacSecret = "optional"  // opcional
 *     maxRetries = 3
 * }
 * ```
 */
data class NXGateConfig(
    val clientId: String,
    val clientSecret: String,
    val hmacSecret: String? = null,
    val baseUrl: String = DEFAULT_BASE_URL,
    val maxRetries: Int = 2,
    val connectTimeout: Duration = 10.seconds,
    val requestTimeout: Duration = 30.seconds,
) {
    val hasHmacSecret: Boolean get() = !hmacSecret.isNullOrBlank()

    init {
        require(clientId.isNotBlank()) { "clientId e obrigatorio" }
        require(clientSecret.isNotBlank()) { "clientSecret e obrigatorio" }
        require(maxRetries >= 0) { "maxRetries deve ser >= 0" }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.nxgate.com.br"
    }
}

/**
 * DSL builder para [NXGateConfig].
 */
@NXGateDsl
class NXGateConfigBuilder {
    /** Client ID da NXGATE (obrigatorio). */
    var clientId: String = ""

    /** Client Secret da NXGATE (obrigatorio). */
    var clientSecret: String = ""

    /** Secret HMAC para assinatura de requisicoes (opcional). */
    var hmacSecret: String? = null

    /** URL base da API. Padrao: https://api.nxgate.com.br */
    var baseUrl: String = NXGateConfig.DEFAULT_BASE_URL

    /** Numero maximo de retentativas em erro 503. Padrao: 2 */
    var maxRetries: Int = 2

    /** Timeout de conexao. Padrao: 10s */
    var connectTimeout: Duration = 10.seconds

    /** Timeout de requisicao. Padrao: 30s */
    var requestTimeout: Duration = 30.seconds

    fun build(): NXGateConfig = NXGateConfig(
        clientId = clientId,
        clientSecret = clientSecret,
        hmacSecret = hmacSecret,
        baseUrl = baseUrl.trimEnd('/'),
        maxRetries = maxRetries,
        connectTimeout = connectTimeout,
        requestTimeout = requestTimeout,
    )
}

/**
 * Cria uma [NXGateConfig] usando DSL.
 *
 * ```kotlin
 * val config = nxgateConfig {
 *     clientId = "nxgate_xxx"
 *     clientSecret = "secret"
 * }
 * ```
 */
inline fun nxgateConfig(block: NXGateConfigBuilder.() -> Unit): NXGateConfig =
    NXGateConfigBuilder().apply(block).build()
