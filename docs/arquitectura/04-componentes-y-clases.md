# 4. Componentes y clases del backend

[← Índice](README.md)

## Capas

El código se divide por tema (`member`, `fee`, `reminder`...) y, dentro de cada uno, en capas.

```mermaid
flowchart LR
    http["Solicitud HTTP"]
    filtros["<b>Filtros de seguridad</b><br/>CORS, JWT, permisos"]
    controller["<b>Controller</b><br/>Recibe y valida DTOs"]
    service["<b>Service</b><br/>Reglas y transacciones"]
    rules["<b>Reglas puras</b><br/>BillingRules, ReminderRules"]
    repository["<b>Repository</b><br/>Spring Data JPA"]
    db[("PostgreSQL")]
    errores["<b>GlobalExceptionHandler</b><br/>Errores claros en español"]

    http --> filtros --> controller --> service --> repository --> db
    service --> rules
    filtros -.->|"401 o 403"| errores
    controller -.->|"si algo falla"| errores

    classDef propio fill:#171717,stroke:#f97316,stroke-width:2px,color:#ffffff
    classDef regla fill:#ffedd5,stroke:#f97316,color:#171717
    classDef datos fill:#f97316,stroke:#9a3412,color:#171717
    classDef externo fill:#e5e7eb,stroke:#6b7280,color:#171717
    class filtros,controller,service,repository propio
    class rules,errores regla
    class db datos
    class http externo
```

Las **reglas puras** no consultan la base ni el reloj: reciben todo por parámetro, incluida la fecha de hoy. Por eso los casos de fin de mes se prueban sin base de datos.

## Módulos

Dependencias principales entre paquetes. No figuran `common` (errores, dinero y códigos secretos), `config`, `health` ni `demo`, ni las clases sueltas que unos módulos reutilizan de otros.

```mermaid
flowchart TB
    dashboard["<b>dashboard</b><br/>Panel de inicio"]
    report["<b>report</b><br/>Caja, pendientes, altas y bajas"]
    reminder["<b>reminder</b><br/>Recordatorios"]
    daypass["<b>daypass</b><br/>Días sueltos"]
    drink["<b>drink</b><br/>Bebidas"]
    member["<b>member</b><br/>Socios, fotos y permisos"]
    fee["<b>fee</b><br/>Cuotas, pagos y estados"]
    price["<b>price</b><br/>Precios y medios de pago"]
    settings["<b>settings</b><br/>Umbrales y mensajes"]
    employee["<b>employee</b><br/>Invitaciones y accesos"]
    auth["<b>auth</b><br/>Inicio de sesión"]
    security["<b>security</b><br/>JWT, CORS y permisos"]
    user["<b>user</b><br/>Usuarios, roles y autoría"]

    dashboard --> reminder & member
    report --> fee & member & daypass & drink
    reminder --> fee & member & settings
    fee <--> member
    fee --> price & settings
    daypass --> price
    drink --> price
    employee --> auth & user
    auth --> security & user
    security --> user

    classDef consulta fill:#ffedd5,stroke:#f97316,color:#171717
    classDef nucleo fill:#171717,stroke:#f97316,stroke-width:2px,color:#ffffff
    classDef base fill:#f97316,stroke:#9a3412,color:#171717
    classDef acceso fill:#e5e7eb,stroke:#6b7280,color:#171717
    class dashboard,report,reminder consulta
    class member,fee,daypass,drink nucleo
    class price,settings base
    class employee,auth,security,user acceso
```

`fee` y `member` se necesitan mutuamente: una cuota pertenece a un socio, y la ficha del socio muestra su estado y su saldo.

## Clases: cuotas y pagos

```mermaid
classDiagram
    direction LR
    class Authored {
        <<abstract>>
        -AppUser createdBy
        +registeredBy() String
    }
    class Member {
        -String firstName
        -String lastName
        -String phone
        -String dni
        -LocalDate joinedAt
        -boolean active
        +deactivate()
        +reactivate()
    }
    class Fee {
        -LocalDate periodStart
        -LocalDate periodEnd
        -BigDecimal amountDue
        -PaymentMethod paymentMethod
        -FeeStatus status
        +addPayment(amount, method, paidAt) Payment
        +paidAmount() BigDecimal
        +balance() BigDecimal
    }
    class Payment {
        -LocalDate paidAt
        -BigDecimal amount
        -PaymentMethod paymentMethod
        -boolean voided
        -String voidReason
        +voidWith(reason)
    }
    class DayPass
    class DrinkSale
    class FeeStatus {
        <<enumeration>>
        PAID
        PARTIAL
        VOIDED
    }
    class PaymentMethod {
        <<enumeration>>
        CASH
        MERCADO_PAGO
        TRANSFER
    }

    Authored <|-- Member
    Authored <|-- Payment
    Authored <|-- DayPass
    Authored <|-- DrinkSale
    Member "1" <-- "0..*" Fee
    Fee "1" *-- "1..*" Payment
    Fee --> FeeStatus
    Fee --> PaymentMethod
    Payment --> PaymentMethod
```

`Fee` no tiene *setters*: los pagos entran con `addPayment()` y se anulan con `voidWith()`, y los dos recalculan el estado. Así nunca queda desactualizado.

## Clases: cálculo de estados y recordatorios

```mermaid
classDiagram
    direction LR
    class FeeService {
        +preview(memberId, request)
        +create(memberId, request)
        +addPayment(feeId, request)
        +voidPayment(paymentId, request)
    }
    class MemberBillingService {
        +of(member) MemberBilling
        +of(members) Map
    }
    class BillingRules {
        +nextPeriods(lastDueDate, paidAt, months)
        +statusOf(lastDueDate, joinedAt, today, settings)
    }
    class MemberStatus {
        <<enumeration>>
        UP_TO_DATE
        DUE_SOON
        OVERDUE
        INACTIVE
    }
    class ReminderService {
        +today()
        +availableFor(memberId)
        +send(request)
        +undo(memberId, type)
    }
    class ReminderRules {
        +availableFor(dueDate, today, settings)
        +suggestionFor(dueDate, today, settings)
    }
    class ReminderSender {
        <<interface>>
        +linkFor(phone, message) Optional
        +send(phone, message)
    }
    class WhatsAppLinkSender
    class WhatsAppCloudApiSender {
        <<a futuro>>
    }

    FeeService --> BillingRules
    MemberBillingService --> BillingRules
    BillingRules ..> MemberStatus
    ReminderService --> MemberBillingService
    ReminderService --> ReminderRules
    ReminderService --> ReminderSender
    ReminderSender <|.. WhatsAppLinkSender
    ReminderSender <|.. WhatsAppCloudApiSender
```

`WhatsAppCloudApiSender` todavía no existe: muestra dónde entraría el envío automático.
