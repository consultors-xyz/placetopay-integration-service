# PlaceToPay Integration Service

[![Java Version](https://img.shields.io/badge/Java-21%20(Corretto)-orange?style=flat-square&logo=openjdk)](https://aws.amazon.com/corretto/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.0.6-brightgreen?style=flat-square&logo=springboot)](https://spring.io/projects/spring-boot)
[![License](https://img.shields.io/badge/License-MIT-blue.svg?style=flat-square)](https://opensource.org/licenses/MIT)
[![Architecture](https://img.shields.io/badge/Architecture-DDD%20%2B%20Hexagonal-blueviolet?style=flat-square)](#arquitectura-ddd--hexagonal)

Microservicio de integración de alto rendimiento con la pasarela de pagos [PlaceToPay](https://placetopay.ec/). Diseñado bajo principios de desarrollo limpio, implementa de forma robusta la creación de sesiones de pago, recepción asíncrona de webhooks, consulta de estados en tiempo real, reconciliación automática mediante tareas programadas y sincronización de contingencia manual.


## 🛠️ Stack Tecnológico

| Componente | Versión / Implementación |
| :--- | :--- |
| **Java** | 21 (Amazon Corretto 21.0.5) |
| **Spring Boot** | 4.0.6 |
| **Spring Framework** | 7.x |
| **Spring Data JPA** | Abstracción de persistencia genérica |
| **H2 Database** | Motor *in-memory* (Modo de desarrollo) |
| **Resilience4j** | 2.3.0 (Tolerancia a fallos y resiliencia) |
| **SpringDoc OpenAPI** | 2.8.8 (Documentación viva de la API) |
| **Lombok** | Boilerplate code reduction |
| **JaCoCo** | 0.8.12 (Reportes de cobertura de código) |
| **Maven** | Componente de empaquetado mediante Wrapper |

---

## 📐 Arquitectura DDD + Hexagonal

El núcleo del negocio se encuentra completamente aislado de dependencias externas directas, garantizando mantenibilidad y extensibilidad frente a cambios del proveedor o del framework.

```
┌──────────────────────────────────────────────────────┐
│                    api/                              │
│  PaymentController  WebhookController                │
│  CreateSessionRequest  QuerySessionResponse           │
└────────────┬─────────────────────────────────────────┘
             │ depends on
┌────────────▼─────────────────────────────────────────┐
│                 application/                         │
│  CreatePaymentSessionUseCase                         │
│  HandleWebhookUseCase                                │
│  QueryPaymentStatusUseCase                           │
│  ReconcileTransactionsUseCase                        │
│  UpdatePaymentStatusUseCase                          │
│  CreatePaymentSessionCommand (record)                │
│  HandleWebhookCommand (record)                       │
└────────────┬─────────────────────────────────────────┘
             │ depends on (interfaces)
┌────────────▼─────────────────────────────────────────┐
│                   domain/                            │
│  ┌─ model/                                           │
│  │  Payment (aggregate root)                         │
│  │  PlaceToPaySession (aggregate root)              │
│  │  WebhookNotification (domain event log)          │
│  │  PaymentStatus (enum)                            │
│  │  vo/Transaction, Money, Buyer (value objects)    │
│  ├─ gateway/PaymentGateway (interface)              │
│  └─ repository/                                      │
│     PaymentRepository, PlaceToPaySessionRepository   │
│     WebhookNotificationRepository (interfaces)      │
└────────────┬─────────────────────────────────────────┘
             │ implemented by
┌────────────▼─────────────────────────────────────────┐
│                infrastructure/                        │
│  gateway/placetopay/PlaceToPayHttpGateway            │
│  gateway/placetopay/PlaceToPayAuthBuilder            │
│  gateway/placetopay/dto/PaymentTransactionDto        │
│  persistence/entity/*Entity (JPA)                    │
│  persistence/repository/*RepositoryImpl              │
│  webhook/WebhookSignatureVerifier                    │
│  scheduler/TransactionReconciliationJob              │
│  health/PlaceToPayHealthIndicator                    │
└──────────────────────────────────────────────────────┘
```

> [!IMPORTANT]
> **Principio fundamental:** La capa `domain/` no conoce la existencia de Spring Boot, JPA, ni las estructuras propietarias de PlaceToPay. Las interfaces de salida se declaran en el dominio y se inyectan dinámicamente mediante los adaptadores ubicados en `infrastructure/`.

---

## 🗂️ Modelo de Dominio (DDD)

### 🧩 Aggregates

#### `Payment` — Aggregate Root del negocio
Modela la intención de pago desde la perspectiva pura del core de negocio del comercio.

| Campo | Tipo | Descripción |
| :--- | :--- | :--- |
| `id` | `UUID` | Identificador único interno |
| `reference` | `String` | Referencia comercial única de la orden de compra |
| `description` | `String` | Detalle informativo del pago |
| `amount` | `Money` | Value Object inmutable: `{currency, total}` |
| `buyer` | `Buyer` | Value Object: `{name, email, document, ...}` |
| `status` | `PaymentStatus` | Estado del ciclo de vida interno |
| `createdAt` | `LocalDateTime` | Fecha de inicialización |
| `updatedAt` | `LocalDateTime` | Marca temporal del último cambio de estado |

#### `PlaceToPaySession` — Aggregate Root del Gateway
Estructura de persistencia técnica vinculada 1:1 con el agregado `Payment` a través de la propiedad `paymentId`.

| Campo | Tipo | Descripción |
| :--- | :--- | :--- |
| `id` | `UUID` | Identificador único |
| `paymentId` | `String` | Llave foránea lógica hacia `Payment.id` |
| `requestId` | `Integer` | Identificador numérico retornado por la pasarela |
| `processUrl` | `String` | URL segura de Checkout para redirección del cliente |
| `rawResponse` | `CLOB` | Captura íntegra en formato JSON de la respuesta original |
| `createdAt` | `LocalDateTime` | Fecha de creación de la sesión |

#### `WebhookNotification` — Domain Event Log
Bitácora inmutable de eventos asíncronos distribuidos para auditoría y traza forense de transacciones.

| Campo | Tipo | Descripción |
| :--- | :--- | :--- |
| `id` | `UUID` | Identificador único del evento recibido |
| `requestId` | `String` | Identificador de la sesión asociada |
| `signature` | `String` | Token criptográfico recibido en la cabecera / cuerpo |
| `signed` | `boolean` | Flag de éxito del proceso de validación criptográfica |
| `rawRequest` | `CLOB` | Payload crudo del Webhook recibido |
| `rawResponse` | `CLOB` | JSON de la consulta a PlaceToPay post-webhook |
| `receivedAt` | `LocalDateTime` | Timestamp de recepción del webhook |

### 📦 Value Objects (Java Records)

* **`Money`**: Atributos `currency: String` y `total: Long`. Invariante: *currency no nulo, total >= 0*.
* **`Buyer`**: Datos demográficos e identitarios de la entidad pagadora (`name`, `email`, `documentType`, etc.).
* **`Transaction`**: Detalle técnico específico del procesamiento bancario posterior a la captura del fondo.

### 🔀 Transición de Estados (`PaymentStatus`)

```
PENDING → APPROVED / APPROVED_PARTIAL / REJECTED / FAILED / EXPIRED / PARTIAL_EXPIRED
```

Mapeo determinista desde el Gateway al Dominio:

| Estado Origen (PlaceToPay) | Estado Destino (Dominio) |
| :--- | :--- |
| `OK`, `APPROVED` | `APPROVED` |
| `APPROVED_PARTIAL`, `APPROVED PARTIALLY` | `APPROVED_PARTIAL` |
| `PENDING` | `PENDING` |
| `REJECTED` | `REJECTED` |
| `FAILED` | `FAILED` |
| `EXPIRED`, `PARTIAL_EXPIRED` | `PARTIAL_EXPIRED` |

---

## 🚀 Endpoints REST

La URL base para el consumo de los recursos expuestos es: `http://localhost:8080/api/v1`

### 💳 Recursos de Pago

#### `POST /payment/session` (Creación de checkout)
```bash
curl -X POST http://localhost:8080/api/v1/payment/session \
  -H 'Content-Type: application/json' \
  -d '{
    "reference": "INV-2026-001",
    "description": "Pago de factura INV-2026-001",
    "amountTotal": 1000,
    "currency": "USD",
    "buyerEmail": "comprador@example.com",
    "returnUrl": "https://miapp.com/checkout/return",
    "ipAddress": "127.0.0.1",
    "userAgent": "Mozilla/5.0",
    "buyerName": "Juan",
    "buyerSurname": "Pérez",
    "buyerDocument": "1234567890",
    "buyerDocumentType": "CC"
  }'
```

**Response** `201 Created`:
```json
{
  "paymentId": "a3ba0946-dae6-47d2-9e80-95e53bfededd",
  "requestId": "1048331",
  "processUrl": "https://checkout-test.placetopay.ec/session/1048331/abc123"
}
```

**Flujo:** El comercio redirige al comprador a `processUrl` para que complete el pago.

| Campo | Requerido | Descripción |
|---|---|---|
| `reference` | ✅ | Referencia única de la orden |
| `description` | ✅ | Descripción del pago |
| `amountTotal` | ✅ | Monto total (entero, sin decimales) |
| `currency` | ✅ | Código ISO de moneda (USD, COP, etc.) |
| `buyerEmail` | ✅ | Email del comprador |
| `returnUrl` | ✅ | URL de retorno post-pago |
| `ipAddress` | ✅ | IP del comprador |
| `userAgent` | ✅ | User-Agent del navegador |
| `buyerName` | | Nombre |
| `buyerSurname` | | Apellido |
| `buyerDocument` | | Número de documento |
| `buyerDocumentType` | | Tipo: CC, CE, NIT, etc. |
| `buyerMobile` | | Teléfono |

---

#### `GET /api/v1/payment/session/{requestId}`
Consultar estado de una sesión.

```bash
curl http://localhost:8080/api/v1/payment/session/1048331
```

**Response** `200 OK`:
```json
{
  "requestId": 1048331,
  "status": "APPROVED",
  "statusReason": "00",
  "statusMessage": "La petición ha sido aprobada exitosamente",
  "statusDate": "2026-06-18T10:15:00-05:00",
  "transactions": [
    {
      "reference": "INV-2026-001",
      "status": "APPROVED",
      "authorization": "AUTH-12345",
      "paymentDate": "2026-06-18T10:14:55",
      "totalAmount": "1000",
      "currency": "USD"
    }
  ]
}
```

Sincroniza automáticamente el `Payment.status` si cambió desde la última consulta.

---

#### `PUT /api/v1/payment/{paymentId}/status`
Actualizar estado manualmente (testing / contingencias).

```bash
curl -X PUT http://localhost:8080/api/v1/payment/a3ba0946-dae6-47d2-9e80-95e53bfededd/status \
  -H 'Content-Type: application/json' \
  -d '{"status": "APPROVED"}'
```

**Response** `200 OK`:
```json
{
  "paymentId": "a3ba0946-dae6-47d2-9e80-95e53bfededd",
  "status": "APPROVED",
  "updatedAt": "2026-06-18T11:15:30.123"
}
```

| Status | HTTP |
|---|---|
| Éxito | `200` |
| Payment no encontrado | `404` |
| Status inválido | `400` |

---

#### `POST /api/v1/payment/reconciliation`
Forzar reconciliación manual de todos los pagos pendientes.

```bash
curl -X POST http://localhost:8080/api/v1/payment/reconciliation
```

**Response** `200 OK`:
```json
{
  "message": "Reconciliation completed",
  "elapsedMs": 1234
}
```

---

### 🔔 Webhook

PlaceToPay envía una notificación HTTP `POST` a la URL configurada cada vez que una sesión finaliza. La notificación **no se reintenta**: si el servidor no responde con HTTP 2xx, la notificación se pierde.

> ⚠️ **Importante:** La URL de notificación debe ser HTTPS con TLS 1.2 o 1.3. La respuesta debe ser rápida; si el procesamiento es pesado, prográmalo asíncrono.

#### `POST /api/v1/webhook/payment`
Endpoint que recibe la notificación de PlaceToPay.

```bash
curl -X POST http://localhost:8080/api/v1/webhook/payment \
  -H 'Content-Type: application/json' \
  -d '{
    "requestId": "1048331",
    "reference": "INV-2026-001",
    "status": {
      "status": "APPROVED",
      "reason": "00",
      "message": "La petición ha sido aprobada exitosamente",
      "date": "2026-06-18T10:15:00-05:00"
    },
    "signature": "sha256:e70896..."
  }'
```

**Procesamiento:**
1. Extrae `requestId`, `status.status`, `status.date`, `signature`
2. Valida la firma: `HEX(SHA-256(requestId + status.status + status.date + secretKey))`
3. Busca `PlaceToPaySession` por `requestId`
4. Consulta estado actual a PlaceToPay (`GET /api/session/{requestId}`)
5. Actualiza `Payment.status`
6. Guarda `WebhookNotification` (log del evento)

**Respuestas:**
| HTTP | Significado |
|---|---|
| `200` | Webhook procesado y firma válida |
| `403` | Firma inválida |
| `400` | Faltan campos requeridos |
| `404` | Sesión no encontrada |

**Manejo de duplicados:** La notificación recibida se guarda siempre en `webhook_notification`. Si el estado del `Payment` ya coincide con el notificado, no se reescribe.

---

#### `GET /api/v1/webhook/notifications`
Listar todos los webhooks recibidos.

```bash
curl http://localhost:8080/api/v1/webhook/notifications
```

---

#### `GET /api/v1/webhook/notifications/{requestId}`
Generar un payload de prueba con firma SHA-256 válida.

```bash
# 1. Obtener payload de prueba
curl http://localhost:8080/api/v1/webhook/notifications/1048331

# 2. Enviarlo al endpoint de webhook
curl -X POST http://localhost:8080/api/v1/webhook/payment \
  -H 'Content-Type: application/json' \
  -d "$(curl -s http://localhost:8080/api/v1/webhook/notifications/1048331)"
```

---

## 🔗 Integración PlaceToPay

### 🔐 Autenticación WS-Security

Cada petición a PlaceToPay requiere autenticación con el estándar WS-Security:

```
tranKey = Base64(SHA-256(rawNonce[16 bytes] + seed[ISO 8601] + secretKey[UTF-8]))
nonce   = Base64(rawNonce)
seed    = ISO 8601 datetime con zona horaria
```

Implementado en `PlaceToPayAuthBuilder`. Los 4 campos (`login`, `tranKey`, `nonce`, `seed`) se envían en el nodo `auth` del JSON.

### ✍️ Webhook Signature

PlaceToPay firma cada webhook con SHA-256. La fórmula oficial es:

```
signature = "sha256:" + HEX(SHA-256(requestId + status.status + status.date + secretKey))
```

**Proceso de verificación:**
1. Identificar algoritmo: si el campo `signature` empieza con `sha256:` → SHA-256; sin prefijo → SHA-1 (legacy)
2. Extraer firma plana: remover el prefijo `sha256:` → `receivedSignature`
3. Generar firma propia: `HEX(SHA-256(requestId + status.status + status.date + secretKey))` → `generatedSignature`
4. Comparar: `receivedSignature.equalsIgnoreCase(generatedSignature)`

Fallback: si el prefijo `sha256:` está ausente (SHA-1 legacy), y la verificación falla, se intenta SHA-256 como fallback para cubrir migraciones.

> ⚠️ **SHA-1 está obsoleto.** PlaceToPay marcó SHA-1 como deprecated. Se recomienda asegurar que el webhook llegue con prefijo `sha256:`. Si aún recibes firmas sin prefijo, contacta a soporte PlaceToPay para migrar. Ver [Proceso de migración de SHA-1 a SHA-256](https://docs.placetopay.dev/checkout/webhook/#proceso-de-migracion-de-sha-1-a-sha-256).

> ⚠️ El parámetro `status` es `status.status` del webhook (ej. "APPROVED"), no el objeto completo.

Implementado en `WebhookSignatureVerifier`.

---

## 🔄 Reconciliación Automática

Un cron (`TransactionReconciliationJob`) ejecuta `ReconcileTransactionsUseCase` cada **10 minutos** (configurable vía `RECONCILIATION_INTERVAL_MS`).

**Modo cron:** solo procesa pagos con más de 30 minutos en estado `PENDING`.
**Modo manual:** (`POST /api/v1/payment/reconciliation`) procesa **todos** los pagos `PENDING` sin filtro de tiempo.

```
cron → ReconcileTransactionsUseCase.execute(false)
  → PaymentRepository.findPendingOlderThan(30min)
  → por cada Payment:
      → busca PlaceToPaySession
      → consulta PlaceToPay (GET /api/session/{requestId})
      → si cambió el status → actualiza Payment
```

---

## 💚 Health Check

`GET /actuator/health`

```json
{
  "status": "UP",
  "components": {
    "placetopay": {
      "status": "UP",
      "details": {
        "endpoint": "https://checkout-test.placetopay.ec",
        "status": 401,
        "note": "endpoint reachable (auth required)"
      }
    }
  }
}
```

PlaceToPay responde 401 sin auth → se interpreta como `UP` (endpoint alcanzable).

---

## 📋 Swagger / OpenAPI

- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`

---

## 🛡️ Resiliencia

| Mecanismo | Configuración |
|---|---|
| **Circuit Breaker** | 50% fallos en ventana de 10 → abre 20s → half-open con 3 permits |
| **Retry** | 3 intentos, backoff exponencial (500ms → 1s → 2s) |
| **Timeout** | Conexión: 10s, Lectura: 30s |

Configuración en `ResilienceConfig.java`. Aplica a todas las llamadas HTTP a PlaceToPay mediante `Resilience4j` 2.3.0.

> **Nota Spring Boot 4.x:** El módulo `spring-boot-health` es una dependencia separada. No viene incluido en `spring-boot-starter-actuator`. Ver `pom.xml`.

---

## ⚡ Cómo Ejecutar

### 📋 Requisitos
- Java 21 (Amazon Corretto 21.0.5 recomendado)
- Maven 3.9+

### 🏗️ Build & Run

```bash
# macOS/Linux — configurar JAVA_HOME a Corretto 21
export JAVA_HOME=$(/usr/libexec/java_home -v 21 2>/dev/null || echo $JAVA_HOME)

# Compilar (sin tests)
mvn clean compile -q

# Ejecutar
mvn spring-boot:run

# Verificar
curl http://localhost:8080/actuator/health
```

### 🌍 Variables de Entorno

| Variable | Default | Descripción |
|---|---|---|
| `PLACETOPAY_BASE_URL` | `https://checkout-test.placetopay.ec` | Endpoint PlaceToPay ( para test) |
| `PLACETOPAY_LOGIN` | `xxxxxxxxxx` | Login del sitio |
| `PLACETOPAY_SECRET_KEY` | `yyyyyyyyyy` | Secret key del sitio |
| `RECONCILIATION_INTERVAL_MS` | `600000` | Intervalo del cron (ms, default 10 min) |

### 🗄️ Base de Datos

H2 en memoria: `jdbc:h2:mem:testdb`

- **Consola H2:** `http://localhost:8080/h2-console`
  - JDBC URL: `jdbc:h2:mem:testdb`
  - User: `sa`
  - Password: *(vacío)*

**Tablas:**

| Tabla | Descripción |
|---|---|
| `payment` | Pagos del comercio (business). Incluye `status`, `amount`, `buyer`, `createdAt`, `updatedAt` |
| `placetopay_session` | Sesiones del gateway PlaceToPay. Incluye `requestId`, `processUrl`, `rawResponse` (CLOB), `createdAt` |
| `webhook_notification` | Eventos webhook recibidos. Incluye `signature`, `signed`, `rawRequest`/`rawResponse` (CLOB) |

> ⚠️ Los datos se pierden al reiniciar la aplicación (H2 en memoria). Para producción, configura MySQL/PostgreSQL en `application-prod.properties`.

---

## 🔁 Flujo Completo de Pago

```
1. Comercio → POST /api/v1/payment/session
   └─ Crea Payment (PENDING) + PlaceToPaySession + llama PlaceToPay
      └─ Retorna { paymentId, requestId, processUrl }

2. Comercio redirige comprador → processUrl

3. Comprador paga en PlaceToPay

4. PlaceToPay → POST /api/v1/webhook/payment
   └─ Valida firma → consulta PlaceToPay → actualiza Payment.status

5. Comercio → GET /api/v1/payment/session/{requestId}
   └─ Sincroniza estado desde PlaceToPay

6. Reconciliación (cada 10 min, o manual)
   └─ Recorre PENDING > 30min → consulta PlaceToPay → actualiza
```

---

## ❌ Manejo de Errores

La API devuelve errores en formato estándar:

```json
{
  "success": false,
  "errors": [
    {
      "code": "PAYMENT_SESSION_NOT_FOUND",
      "message": "Payment session not found: 1048331"
    }
  ],
  "metadata": {
    "timestamp": "2026-06-18T10:15:00.123"
  }
}
```

| Código HTTP | Código de Error | Significado |
|---|---|---|
| `400` | `MALFORMED_REQUEST` | Body vacío o JSON malformado |
| `400` | `MISSING_PARAMETER` | Falta parámetro requerido |
| `400` | — | Error de validación `@Valid` |
| `403` | `INVALID_WEBHOOK_SIGNATURE` | Firma del webhook no coincide |
| `404` | `PAYMENT_SESSION_NOT_FOUND` | Sesión/Pago no encontrado |
| `405` | `METHOD_NOT_ALLOWED` | Método HTTP no soportado |
| `409` | `DUPLICATE_WEBHOOK` | Webhook duplicado |
| `502` | `PAYMENT_GATEWAY_ERROR` | Error en PlaceToPay |
| `500` | `INTERNAL_ERROR` | Error inesperado |

---

## 🔍 Correlación de Requests

Cada request incluye un header `X-Correlation-Id` (generado si no se envía). Usarlo para trazabilidad:

```bash
curl -H "X-Correlation-Id: mi-trace-123" http://localhost:8080/api/v1/payment/session/1048331
```

El mismo ID aparece en los logs como `correlationId`.

---

## 📁 Estructura del Proyecto

```
src/main/java/ec/placetopay/integration/
├── api/
│   ├── request/CreateSessionRequest.java
│   ├── response/CreateSessionResponse.java
│   ├── response/QuerySessionResponse.java
│   └── rest/
│       ├── PaymentController.java
│       └── WebhookController.java
├── application/
│   ├── command/
│   │   ├── CreatePaymentSessionCommand.java
│   │   └── HandleWebhookCommand.java
│   └── usecase/
│       ├── CreatePaymentSessionUseCase.java
│       ├── HandleWebhookUseCase.java
│       ├── QueryPaymentStatusUseCase.java
│       ├── ReconcileTransactionsUseCase.java
│       └── UpdatePaymentStatusUseCase.java
├── config/
│   ├── JacksonConfig.java
│   ├── OpenApiConfig.java
│   ├── PlaceToPayConfig.java
│   ├── ResilienceConfig.java
│   ├── SecurityConfig.java
│   └── WebClientConfig.java
├── domain/
│   ├── gateway/PaymentGateway.java
│   ├── model/
│   │   ├── Payment.java
│   │   ├── PaymentStatus.java
│   │   ├── PlaceToPaySession.java
│   │   ├── WebhookNotification.java
│   │   └── vo/
│   │       ├── Buyer.java
│   │       ├── Money.java
│   │       ├── PaymentSessionParams.java
│   │       ├── PaymentSessionQueryResult.java
│   │       ├── PaymentSessionResult.java
│   │       └── Transaction.java
│   └── repository/
│       ├── PaymentRepository.java
│       ├── PlaceToPaySessionRepository.java
│       └── WebhookNotificationRepository.java
├── infrastructure/
│   ├── gateway/placetopay/
│   │   ├── PlaceToPayAuthBuilder.java
│   │   ├── PlaceToPayAuthError.java
│   │   ├── PlaceToPayHttpGateway.java
│   │   └── dto/
│   │       ├── PaymentTransactionDto.java
│   │       ├── PlaceToPayAuthDto.java
│   │       ├── PlaceToPaySessionRequest.java
│   │       └── PlaceToPaySessionResponse.java
│   ├── health/PlaceToPayHealthIndicator.java
│   ├── logging/
│   │   ├── CorrelationIdFilter.java
│   │   └── RequestResponseLogger.java
│   ├── persistence/
│   │   ├── entity/
│   │   │   ├── PaymentEntity.java
│   │   │   ├── PlaceToPaySessionEntity.java
│   │   │   └── WebhookNotificationEntity.java
│   │   └── repository/
│   │       ├── JpaPaymentRepository.java
│   │       ├── JpaPlaceToPaySessionRepository.java
│   │       ├── JpaWebhookNotificationRepository.java
│   │       ├── PaymentRepositoryImpl.java
│   │       ├── PlaceToPaySessionRepositoryImpl.java
│   │       └── WebhookNotificationRepositoryImpl.java
│   ├── scheduler/TransactionReconciliationJob.java
│   └── webhook/WebhookSignatureVerifier.java
└── shared/
    ├── exception/
    │   ├── DuplicateWebhookException.java
    │   ├── GlobalExceptionHandler.java
    │   ├── InvalidWebhookSignatureException.java
    │   ├── PaymentGatewayException.java
    │   └── PaymentSessionNotFoundException.java
    └── response/ApiResponse.java
```

---

## 🧪 Testing Webhooks Localmente

```bash
# 1. Crear una sesión de pago
SESSION=$(curl -s -X POST http://localhost:8080/api/v1/payment/session \
  -H 'Content-Type: application/json' \
  -d '{
    "reference": "TEST-001",
    "description": "Test",
    "amountTotal": 1000,
    "currency": "USD",
    "buyerEmail": "test@test.com",
    "returnUrl": "https://example.com",
    "ipAddress": "127.0.0.1",
    "userAgent": "curl"
  }')
echo $SESSION
REQUEST_ID=$(echo $SESSION | jq -r '.requestId')

# 2. Generar payload de prueba con firma válida
curl http://localhost:8080/api/v1/webhook/notifications/$REQUEST_ID

# 3. Enviar webhook simulado
curl -X POST http://localhost:8080/api/v1/webhook/payment \
  -H 'Content-Type: application/json' \
  -d "$(curl -s http://localhost:8080/api/v1/webhook/notifications/$REQUEST_ID)"

# 4. Verificar que el pago cambió a APPROVED
curl http://localhost:8080/api/v1/payment/session/$REQUEST_ID | jq '.status'
```

---

## 📄 Licencia de Software

Este software se distribuye bajo la Licencia MIT.

Términos y Condiciones
Por la presente se concede permiso, sin cargo, a cualquier persona que obtenga una copia de este software y de los archivos de documentación asociados (el "Software"), para utilizar el Software sin restricción, incluyendo, sin limitación, los derechos de uso, copia, modificación, fusión, publicación, distribución, sublicenciamiento y/o venta de copias del Software, sujeto a las siguientes condiciones:

El aviso de derechos de autor anterior y este aviso de permiso se incluirán en todas las copias o partes sustanciales del Software.

Copyright (c) 2026 Ing. Patricio Pilco (@patriciopilco) & Consultors.xyz

EL SOFTWARE SE PROPORCIONA "TAL CUAL", SIN GARANTÍA DE NINGÚN TIPO, EXPRESA O IMPLÍCITA, INCLUYENDO PERO NO LIMITADO A GARANTÍAS DE COMERCIABILIDAD, ADECUACIÓN PARA UN PROPÓSITO PARTICULAR Y NO INFRACCIÓN. EN NINGÚN CASO LOS AUTORES O TITULARES DE LOS DERECHOS DE AUTOR SERÁN RESPONSABLES DE NINGUNA RECLAMACIÓN, DAÑOS U OTRAS RESPONSABILIDADES.
