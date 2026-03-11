package com.nxgate.sdk

import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Instant

/**
 * Gerencia tokens OAuth2 com cache automatico e renovacao antes da expiracao.
 *
 * Coroutine-safe: usa [Mutex] ao inves de synchronized para compatibilidade
 * com coroutines estruturadas.
 */
internal class TokenManager(
    private val config: NXGateConfig,
    private val httpClient: HttpClient,
    private val json: Json,
) {
    private val mutex = Mutex()
    private var cachedToken: String? = null
    private var tokenExpiry: Instant? = null

    /**
     * Retorna um token valido, renovando automaticamente se necessario.
     * Seguro para chamadas concorrentes via coroutines.
     */
    suspend fun getToken(): String = mutex.withLock {
        val token = cachedToken
        val expiry = tokenExpiry

        if (token != null && expiry != null &&
            Instant.now().plusSeconds(TOKEN_REFRESH_MARGIN_SECONDS).isBefore(expiry)
        ) {
            return token
        }

        return refreshToken()
    }

    /**
     * Invalida o token cacheado, forcando renovacao na proxima chamada.
     */
    suspend fun invalidate() = mutex.withLock {
        cachedToken = null
        tokenExpiry = null
    }

    private suspend fun refreshToken(): String {
        val requestBody = json.encodeToString(
            TokenRequest.serializer(),
            TokenRequest(
                grantType = "client_credentials",
                clientId = config.clientId,
                clientSecret = config.clientSecret,
            )
        )

        val response = try {
            httpClient.post("${config.baseUrl}/oauth2/token") {
                contentType(ContentType.Application.Json)
                accept(ContentType.Application.Json)
                timeout {
                    requestTimeoutMillis = config.requestTimeout.inWholeMilliseconds
                }
                setBody(requestBody)
            }
        } catch (e: Exception) {
            throw NXGateException("Erro ao obter token: ${e.message}", e)
        }

        if (response.status.value != 200) {
            throw NXGateException(
                code = response.status.value,
                title = "Authentication Failed",
                description = "Falha ao obter token OAuth2: HTTP ${response.status.value} - ${response.bodyAsText()}",
            )
        }

        val responseBody = response.bodyAsText()
        val tokenResponse = try {
            json.decodeFromString(TokenResponse.serializer(), responseBody)
        } catch (e: Exception) {
            throw NXGateException(
                code = response.status.value,
                title = "Invalid Token Response",
                description = "Resposta de token invalida: $responseBody",
            )
        }

        val accessToken = tokenResponse.accessToken
            ?: throw NXGateException(
                code = response.status.value,
                title = "Invalid Token Response",
                description = "Resposta de token nao contem access_token: $responseBody",
            )

        cachedToken = accessToken
        tokenExpiry = Instant.now().plusSeconds(tokenResponse.expiresIn ?: 3600)

        return accessToken
    }

    companion object {
        private const val TOKEN_REFRESH_MARGIN_SECONDS = 60L
    }
}

@Serializable
private data class TokenRequest(
    @SerialName("grant_type") val grantType: String,
    @SerialName("client_id") val clientId: String,
    @SerialName("client_secret") val clientSecret: String,
)

@Serializable
private data class TokenResponse(
    @SerialName("access_token") val accessToken: String? = null,
    @SerialName("expires_in") val expiresIn: Long? = null,
    @SerialName("token_type") val tokenType: String? = null,
)
