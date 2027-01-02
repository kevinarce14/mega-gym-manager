# 6. Diagramas de estados

[← Índice](README.md)

## Socio

Este estado **no se guarda**: se calcula en cada consulta con el vencimiento de la última cuota y la fecha de hoy.

```mermaid
stateDiagram-v2
    direction LR
    state "Al día" as aldia
    state "Por vencer" as porvencer
    state "Vencido" as vencido
    state "Inactivo" as inactivo

    [*] --> vencido : se registra sin pagar
    [*] --> aldia : se registra y paga
    aldia --> porvencer : faltan 3 días o menos
    porvencer --> vencido : pasa el vencimiento
    vencido --> inactivo : pasan más de 2 meses
    porvencer --> aldia : paga
    vencido --> aldia : paga
    inactivo --> aldia : paga

    classDef verde fill:#16a34a,stroke:#14532d,color:#ffffff
    classDef ambar fill:#fbbf24,stroke:#92400e,color:#171717
    classDef rojo fill:#dc2626,stroke:#7f1d1d,color:#ffffff
    classDef gris fill:#6b7280,stroke:#374151,color:#ffffff
    class aldia verde
    class porvencer ambar
    class vencido rojo
    class inactivo gris
```

- **"Con deuda" es una etiqueta aparte:** un socio puede estar al día y deber parte de la cuota.
- Si nunca pagó, los 2 meses se cuentan desde la fecha de alta.
- Los 3 días y los 2 meses son configurables.
- La baja es independiente: el socio deja de aparecer y conserva su historial, por si vuelve.

## Cuota

Este sí se guarda. Lo recalcula `Fee` cada vez que entra o se anula un pago.

```mermaid
stateDiagram-v2
    direction LR
    state "PARTIAL<br/>con saldo" as partial
    state "PAID<br/>completa" as paid
    state "VOIDED<br/>anulada" as voided

    [*] --> paid : paga todo
    [*] --> partial : paga una parte
    partial --> partial : paga otra parte
    partial --> paid : completa el saldo
    paid --> partial : se anula uno de sus pagos
    partial --> voided : se anulan todos
    paid --> voided : se anula el único pago
    voided --> [*]

    classDef verde fill:#16a34a,stroke:#14532d,color:#ffffff
    classDef ambar fill:#fbbf24,stroke:#92400e,color:#171717
    classDef gris fill:#6b7280,stroke:#374151,color:#ffffff
    class paid verde
    class partial ambar
    class voided gris
```

- Una cuota parcial **habilita igual** al socio hasta su vencimiento.
- Una cuota no se puede anular si hay otras posteriores: primero se anula la más nueva.

## Acceso de un empleado

```mermaid
stateDiagram-v2
    direction LR
    state "Invitado<br/>tiene el QR" as invitado
    state "Pendiente<br/>no ve nada" as pendiente
    state "Activo" as activo
    state "Sin acceso" as sinacceso

    [*] --> invitado : el dueño genera el QR
    invitado --> pendiente : entra con Google
    invitado --> [*] : pasan 15 minutos
    pendiente --> activo : el dueño aprueba
    pendiente --> sinacceso : el dueño rechaza
    activo --> sinacceso : el dueño quita el acceso
    sinacceso --> pendiente : usa otra invitación

    classDef verde fill:#16a34a,stroke:#14532d,color:#ffffff
    classDef ambar fill:#fbbf24,stroke:#92400e,color:#171717
    classDef gris fill:#6b7280,stroke:#374151,color:#ffffff
    class activo verde
    class pendiente ambar
    class invitado,sinacceso gris
```

El usuario no se borra al quitarle el acceso: sus cobros siguen mostrando quién los registró.

## Permiso para la foto

```mermaid
stateDiagram-v2
    direction LR
    state "Sin respuesta" as sin
    state "Aceptó<br/>se puede guardar la foto" as acepto
    state "No quiso<br/>sin foto" as no

    [*] --> sin
    sin --> acepto : acepta con QR o en papel
    sin --> no : no quiere
    acepto --> no : retira el permiso y se borra la foto
    no --> acepto : cambia de idea

    classDef verde fill:#16a34a,stroke:#14532d,color:#ffffff
    classDef gris fill:#6b7280,stroke:#374151,color:#ffffff
    class acepto verde
    class sin,no gris
```

Cada decisión agrega una fila en `photo_consents`. Las anteriores nunca se modifican.
