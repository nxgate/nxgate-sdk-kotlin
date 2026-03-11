package com.nxgate.sdk

/**
 * Excecao customizada para erros da API NXGATE.
 *
 * Contem codigo HTTP, titulo, descricao e status retornados pela API.
 *
 * ```kotlin
 * try {
 *     client.pixGenerate(request)
 * } catch (e: NXGateException) {
 *     println("Erro ${e.code}: ${e.title} - ${e.description}")
 * }
 * ```
 */
class NXGateException : Exception {

    val code: Int
    val title: String
    val description: String
    val status: String

    constructor(
        code: Int,
        title: String,
        description: String,
        status: String = "error",
    ) : super(buildMessage(code, title, description, status)) {
        this.code = code
        this.title = title
        this.description = description
        this.status = status
    }

    constructor(message: String, cause: Throwable? = null) : super(message, cause) {
        this.code = 0
        this.title = "SDK Error"
        this.description = message
        this.status = "error"
    }

    override fun toString(): String = message ?: "NXGateException"

    companion object {
        private fun buildMessage(code: Int, title: String, description: String, status: String): String =
            buildString {
                append("NXGateException [$code]")
                if (title.isNotBlank()) append(" $title")
                if (description.isNotBlank()) append(": $description")
                if (status.isNotBlank()) append(" (status=$status)")
            }
    }
}
