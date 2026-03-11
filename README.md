# NXGATE SDK Kotlin

SDK oficial Kotlin para integracao com a API PIX da NXGATE.

Desenvolvido com Kotlin idiomatico: coroutines, sealed classes, DSL builders e kotlinx.serialization.

## Requisitos

- Kotlin 1.9+
- JDK 17+

## Instalacao

### Gradle (Kotlin DSL)

```kotlin
dependencies {
    implementation("com.nxgate:nxgate-sdk-kotlin:1.0.0")
}
```

### Gradle (Groovy)

```groovy
dependencies {
    implementation 'com.nxgate:nxgate-sdk-kotlin:1.0.0'
}
```

### Maven

```xml
<dependency>
    <groupId>com.nxgate</groupId>
    <artifactId>nxgate-sdk-kotlin</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Inicio Rapido

### Configuracao com DSL

```kotlin
import com.nxgate.sdk.*
import com.nxgate.sdk.model.*

// Criar cliente com DSL
val nx = nxgate {
    clientId = "nxgate_seu_client_id"
    clientSecret = "seu_client_secret"
    hmacSecret = "seu_hmac_secret"  // opcional
}
```

### Gerar Cobranca PIX (Cash-In)

```kotlin
val cobranca = nx.pixGenerate {
    valor = 100.50
    nomePagador = "Joao da Silva"
    documentoPagador = "12345678901"
    descricao = "Pagamento pedido #123"
    webhook = "https://meusite.com/webhook"
}

println("QR Code: ${cobranca.paymentCode}")
println("ID Transacao: ${cobranca.idTransaction}")
println("QR Code Base64: ${cobranca.paymentCodeBase64}")
```

### Saque PIX (Cash-Out)

```kotlin
val saque = nx.pixWithdraw {
    valor = 50.00
    chavePix = "12345678901"
    tipoChave = PixKeyType.CPF
    documento = "12345678901"
    webhook = "https://meusite.com/webhook"
}

println("Status: ${saque.status}")
println("Referencia: ${saque.internalReference}")
```

### Consultar Saldo

```kotlin
val saldo = nx.getBalance()

println("Saldo total: R$ ${saldo.balance}")
println("Bloqueado: R$ ${saldo.blocked}")
println("Disponivel: R$ ${saldo.available}")
```

### Consultar Transacao

```kotlin
val transacao = nx.getTransaction(type = "cash-in", txid = "txn-123")

println("Status: ${transacao.status}")
println("Valor: R$ ${transacao.amount}")
println("Pago em: ${transacao.paidAt}")
```

### Processar Webhooks

O SDK usa sealed classes para webhooks, permitindo pattern matching exaustivo com `when`:

```kotlin
import com.nxgate.sdk.NXGateWebhook
import com.nxgate.sdk.model.WebhookEvent

// No seu endpoint de webhook (ex: Ktor, Spring Boot)
fun handleWebhook(jsonBody: String) {
    val evento = NXGateWebhook.parse(jsonBody)

    when (evento) {
        is WebhookEvent.CashIn.Paid -> {
            println("PIX recebido!")
            println("Valor: R$ ${evento.data.amount}")
            println("TX ID: ${evento.data.txId}")
            println("Pagador: ${evento.data.debtorName}")
            println("End-to-End: ${evento.data.endToEnd}")
        }
        is WebhookEvent.CashIn.Refunded -> {
            println("PIX estornado: ${evento.data.txId}")
            println("Valor: R$ ${evento.data.amount}")
        }
        is WebhookEvent.CashOut.Success -> {
            println("Saque realizado com sucesso!")
            println("ID: ${evento.idTransaction}")
            println("Valor: R$ ${evento.amount}")
        }
        is WebhookEvent.CashOut.Error -> {
            println("Erro no saque: ${evento.error}")
            println("ID: ${evento.idTransaction}")
        }
        is WebhookEvent.CashOut.Refunded -> {
            println("Saque estornado: ${evento.idTransaction}")
        }
        is WebhookEvent.Unknown -> {
            println("Evento desconhecido: ${evento.type}")
            println("JSON: ${evento.rawJson}")
        }
    }
}
```

### Uso com auto-close

```kotlin
// O cliente e fechado automaticamente ao final do bloco
nxgate {
    clientId = "nxgate_xxx"
    clientSecret = "secret"
}.use { nx ->
    val saldo = nx.getBalance()
    println("Disponivel: R$ ${saldo.available}")
}
```

### Uso com withNXGate

```kotlin
withNXGate({
    clientId = "nxgate_xxx"
    clientSecret = "secret"
}) { nx ->
    val saldo = nx.getBalance()
    println("Disponivel: R$ ${saldo.available}")
}
```

## Configuracao Avancada

```kotlin
import kotlin.time.Duration.Companion.seconds

val nx = nxgate {
    clientId = "nxgate_xxx"
    clientSecret = "secret"
    hmacSecret = "hmac_secret"          // Opcional: assinatura HMAC-SHA256
    baseUrl = "https://api.nxgate.com.br"  // Padrao
    maxRetries = 3                       // Retentativas em erro 503 (padrao: 2)
    connectTimeout = 5.seconds           // Timeout de conexao (padrao: 10s)
    requestTimeout = 60.seconds          // Timeout de requisicao (padrao: 30s)
}
```

## Tratamento de Erros

```kotlin
try {
    val cobranca = nx.pixGenerate {
        valor = 100.00
        nomePagador = "Joao"
        documentoPagador = "12345678901"
    }
} catch (e: NXGateException) {
    println("Codigo HTTP: ${e.code}")
    println("Titulo: ${e.title}")
    println("Descricao: ${e.description}")
    println("Status: ${e.status}")
}
```

## Funcionalidades

- **Coroutines**: Todas as chamadas de API sao `suspend fun`, integradas com coroutines do Kotlin
- **DSL Builder**: Configuracao e requisicoes usando DSL idiomatico
- **Sealed Classes**: Webhooks modelados como sealed classes para pattern matching exaustivo
- **Auto-refresh de Token**: OAuth2 com cache automatico e renovacao transparente
- **HMAC-SHA256**: Assinatura opcional de requisicoes
- **Retry com Backoff**: Retentativas automaticas em erro 503 com exponential backoff
- **kotlinx.serialization**: Serializacao JSON eficiente e type-safe
- **Ktor Client**: Cliente HTTP assincrono e leve
- **Data Classes**: Todos os modelos sao data classes com copy, destructuring e equals/hashCode

## Tipos de Chave PIX

```kotlin
PixKeyType.CPF      // CPF
PixKeyType.CNPJ     // CNPJ
PixKeyType.PHONE    // Telefone
PixKeyType.EMAIL    // Email
PixKeyType.RANDOM   // Chave aleatoria
```

## Eventos de Webhook

| Evento | Tipo | Descricao |
|--------|------|-----------|
| `WebhookEvent.CashIn.Paid` | `QR_CODE_COPY_AND_PASTE_PAID` | Pagamento PIX confirmado |
| `WebhookEvent.CashIn.Refunded` | `QR_CODE_COPY_AND_PASTE_REFUNDED` | Pagamento PIX estornado |
| `WebhookEvent.CashOut.Success` | `PIX_CASHOUT_SUCCESS` | Saque PIX realizado |
| `WebhookEvent.CashOut.Error` | `PIX_CASHOUT_ERROR` | Erro no saque PIX |
| `WebhookEvent.CashOut.Refunded` | `PIX_CASHOUT_REFUNDED` | Saque PIX estornado |
| `WebhookEvent.Unknown` | Qualquer outro | Evento nao reconhecido |

## Licenca

MIT - veja [LICENSE](LICENSE) para detalhes.
