# 3. Entidad-relación

[← Índice](README.md)

Son 16 tablas, creadas por las [migraciones de Flyway](../../backend/src/main/resources/db/migration). Primero el mapa completo y después el detalle por tema.

## Mapa general

```mermaid
erDiagram
    members ||--o{ fees : "tiene"
    fees ||--|{ payments : "se paga con"
    members ||--o{ member_deactivations : "se dio de baja"
    members ||--o{ reminder_logs : "recibió"
    members ||--o| member_photos : "tiene"
    members ||--o{ photo_consents : "decidió"
    members ||--o{ consent_links : "responde con"
    users |o--o{ members : "registró"
    users |o--o{ payments : "cobró"
    users |o--o{ day_passes : "cobró"
    users |o--o{ drink_sales : "vendió"
```

Otras cinco tablas no tienen claves foráneas: `prices`, `day_pass_prices`, `drinks`, `settings` y `employee_invitations`.

## Socios, cuotas y pagos

```mermaid
erDiagram
    members ||--o{ fees : "tiene"
    fees ||--|{ payments : "se paga con"

    members {
        bigint id PK
        varchar first_name
        varchar last_name
        varchar phone "549 + área + número"
        varchar dni UK "null en socios viejos"
        date birth_date "opcional"
        varchar email "opcional"
        text notes "opcional"
        boolean has_photo
        boolean photo_consent "sin uso desde la V10"
        date joined_at "fecha de alta"
        boolean active "false = dado de baja"
        bigint created_by FK "quién lo registró"
        timestamptz created_at
        timestamptz updated_at
    }
    fees {
        bigint id PK
        bigint member_id FK
        date period_start
        date period_end "vencimiento"
        numeric amount_due "precio de ese momento"
        varchar payment_method "fijó el precio"
        varchar status "PAID, PARTIAL o VOIDED"
        timestamptz created_at
    }
    payments {
        bigint id PK
        bigint fee_id FK
        date paid_at
        numeric amount
        varchar payment_method
        boolean voided
        varchar void_reason "obligatorio si se anula"
        bigint created_by FK "quién cobró"
        timestamptz created_at
    }
```

- **Una cuota puede tener varios pagos** (pagos parciales). El saldo se calcula: `amount_due` menos los pagos no anulados.
- **No hay dos cuotas que empiecen el mismo día** para un socio, salvo que la otra esté anulada (índice único parcial).

## Bajas y recordatorios

```mermaid
erDiagram
    members ||--o{ member_deactivations : "se dio de baja"
    members ||--o{ reminder_logs : "recibió"

    members {
        bigint id PK
        boolean active
    }
    member_deactivations {
        bigint id PK
        bigint member_id FK
        date deactivated_on
        date reactivated_on "null = sigue de baja"
    }
    reminder_logs {
        bigint id PK
        bigint member_id FK
        varchar type "BEFORE, DUE, OVERDUE o BALANCE"
        timestamptz sent_at
        date due_date "vencimiento avisado"
    }
```

- **Una sola baja abierta por socio**, con un índice único parcial. Así se conserva el historial de quien se fue y volvió.
- **`due_date` evita repetir avisos:** cuando el socio paga, cambia el vencimiento y se habilitan otra vez.

## Foto y consentimiento

```mermaid
erDiagram
    members ||--o| member_photos : "tiene"
    members ||--o{ photo_consents : "decidió"
    members ||--o{ consent_links : "responde con"

    members {
        bigint id PK
        boolean has_photo
    }
    member_photos {
        bigint member_id PK, FK
        bytea content "la imagen"
        varchar content_type "JPEG, PNG o WebP"
        integer size_bytes
        timestamptz updated_at
    }
    photo_consents {
        bigint id PK
        bigint member_id FK
        boolean accepted
        date decided_on
        varchar method "PAPER o DIGITAL"
        integer notice_version
        text notice_text "lo que leyó, si fue digital"
        varchar guardian_name "adulto, por un menor"
        varchar guardian_dni
        timestamptz created_at
    }
    consent_links {
        bigint id PK
        bigint member_id FK
        varchar token_hash UK "SHA-256 del código"
        boolean minor
        timestamptz expires_at "15 minutos"
        integer failed_attempts "DNI equivocados"
        timestamptz used_at
    }
```

- **La foto va en otra tabla** para no traer la imagen cada vez que se consulta un socio.
- **`photo_consents` solo crece:** vale la última decisión y las anteriores quedan como prueba.
- **Del QR se guarda solo el hash.** Quien lea la base no puede usar un enlace.

## Usuarios y otros cobros

```mermaid
erDiagram
    users |o--o{ day_passes : "cobró"
    users |o--o{ drink_sales : "vendió"

    users {
        bigint id PK
        varchar username UK "el email, si es empleado"
        varchar password_hash "BCrypt, null en empleados"
        varchar display_name
        varchar role "ADMIN o EMPLOYEE"
        boolean active
        boolean pending "falta aprobarlo"
        varchar email UK
        varchar google_sub UK "id fijo de Google"
        timestamptz created_at
        timestamptz updated_at
    }
    day_passes {
        bigint id PK
        date paid_at
        numeric amount
        varchar payment_method
        boolean voided
        varchar void_reason
        bigint created_by FK
        timestamptz created_at
    }
    drink_sales {
        bigint id PK
        date sold_at
        varchar drink_name "copia del nombre"
        integer quantity
        numeric amount "total cobrado"
        varchar payment_method
        boolean voided
        varchar void_reason
        bigint created_by FK
        timestamptz created_at
    }
    employee_invitations {
        bigint id PK
        varchar employee_name
        varchar token_hash UK "SHA-256 del código"
        timestamptz expires_at "15 minutos"
        timestamptz used_at
    }
```

Los días sueltos y las bebidas no guardan ningún dato de quien paga.

## Precios y configuración

```mermaid
erDiagram
    prices {
        bigint id PK
        varchar payment_method
        numeric amount
        date valid_from
        timestamptz created_at
    }
    day_pass_prices {
        bigint id PK
        numeric amount
        date valid_from
        timestamptz created_at
    }
    drinks {
        bigint id PK
        varchar name UK "sin distinguir mayúsculas"
        numeric price
        timestamptz created_at
    }
```

- **`prices` y `day_pass_prices` son historiales:** cada aumento es una fila nueva.
- **Estas tablas no se relacionan con los cobros a propósito.** Cada cuota o venta copia el monto del momento, y un aumento no cambia lo ya cobrado.

`settings` tiene una sola fila, con los umbrales y los mensajes de WhatsApp:

```mermaid
erDiagram
    settings {
        bigint id PK "siempre 1"
        varchar gym_name
        integer due_soon_days
        integer inactive_after_months
        integer reminder_before_days
        integer reminder_overdue_after_days
        integer reminder_overdue_until_days
        varchar before_message
        varchar due_message
        varchar overdue_message
        varchar balance_message
        timestamptz updated_at
    }
```
