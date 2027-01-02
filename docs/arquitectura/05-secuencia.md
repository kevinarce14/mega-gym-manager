# 5. Diagramas de secuencia

[← Índice](README.md)

1. [Iniciar sesión con Google](#iniciar-sesión-con-google)
2. [Qué se controla en cada solicitud](#qué-se-controla-en-cada-solicitud)
3. [Registrar un pago](#registrar-un-pago)
4. [Enviar un recordatorio](#enviar-un-recordatorio)
5. [Permiso y foto del socio](#permiso-y-foto-del-socio)
6. [Invitar a un empleado](#invitar-a-un-empleado)

## Iniciar sesión con Google

```mermaid
sequenceDiagram
    autonumber
    actor U as Usuario
    participant P as PWA
    participant G as Google
    participant A as API
    participant D as PostgreSQL

    U->>P: Toca "Iniciar sesión con Google"
    P->>G: Pide identificar al usuario
    G-->>P: ID token firmado por Google
    P->>A: POST /api/auth/google
    opt No tiene las claves en memoria
        A->>G: Descarga las claves públicas
        G-->>A: Claves
    end
    A->>A: Verifica firma, emisor, destinatario,<br/>vencimiento y email verificado
    A->>D: Busca por id de Google o, la primera vez, por email
    D-->>A: Usuario o nada
    alt Registrado y activo
        A-->>P: 200 con un JWT propio (15 horas)
        P->>P: Guarda la sesión
        P-->>U: Muestra el inicio
    else Sin registrar, sin aprobar o sin acceso
        A-->>P: 403 con el motivo
        P-->>U: Muestra el mensaje
    end
```

El login con usuario y contraseña devuelve el mismo JWT. Queda como respaldo del dueño y se bloquea 15 minutos después de 5 intentos fallidos.

## Qué se controla en cada solicitud

```mermaid
sequenceDiagram
    autonumber
    participant P as PWA
    participant S as Spring Security
    participant D as PostgreSQL
    participant C as Controller

    P->>S: Solicitud con Authorization: Bearer JWT
    S->>S: Valida firma, emisor y vencimiento
    alt Token inválido o vencido
        S-->>P: 401
    else Token válido
        S->>D: Busca al usuario
        D-->>S: Rol y si sigue activo
        alt Ya no tiene acceso
            S-->>P: 401, vuelve al login
        else Su rol no alcanza
            S-->>P: 403
        else Autorizado
            S->>C: Deja pasar la solicitud
            C-->>P: Respuesta
        end
    end
```

El rol y el acceso salen de la base y no del token. Por eso "Quitar acceso" funciona en el momento, aunque al JWT le queden horas.

## Registrar un pago

```mermaid
sequenceDiagram
    autonumber
    actor U as Dueño o empleado
    participant P as PWA
    participant F as FeeService
    participant R as BillingRules
    participant D as PostgreSQL

    U->>P: Elige socio, medio de pago y meses
    P->>F: GET /api/members/{id}/fees/preview
    F->>D: Último vencimiento y precio vigente
    D-->>F: Datos
    F->>R: nextPeriods(vencimiento, fecha, meses)
    R-->>F: Períodos
    F-->>P: Total y nuevo vencimiento
    P-->>U: Monto sugerido y fecha

    U->>P: Confirma lo que entregó
    P->>F: POST /api/members/{id}/fees
    F->>D: Último vencimiento y precio vigente
    D-->>F: Datos
    F->>R: nextPeriods(vencimiento, fecha, meses)
    R-->>F: Períodos
    F->>F: Comprueba el monto y lo reparte entre las cuotas
    alt Monto válido
        F->>D: Guarda cuotas y pagos en una transacción,<br/>con el usuario que cobró
        F-->>P: 201 con las cuotas (PAID o PARTIAL)
        P-->>U: Pago registrado y, si falta, el saldo
    else Supera el total o no cubre los meses
        F-->>P: Error con el motivo
        P-->>U: Muestra el mensaje
    end
```

La vista previa y el registro usan la misma regla, y el backend vuelve a calcular todo al confirmar: no confía en lo que muestra la pantalla.

**Desde cuándo corre la cuota nueva**

```mermaid
flowchart LR
    inicio(["Registra un pago"]) --> nunca{"¿Tiene una<br/>cuota anterior?"}
    nunca -->|No| pago["Empieza el<br/>día del pago"]
    nunca -->|Sí| vencida{"¿Ya venció?"}
    vencida -->|Sí| pago
    vencida -->|No| vto["Empieza cuando<br/>vence la actual"]
    pago --> fin["Vence el mismo día<br/>del mes siguiente"]
    vto --> fin
    fin --> corto["Si ese día no existe,<br/>el último del mes"]

    classDef paso fill:#171717,stroke:#f97316,stroke-width:2px,color:#ffffff
    classDef pregunta fill:#f97316,stroke:#9a3412,color:#171717
    classDef nota fill:#ffedd5,stroke:#f97316,color:#171717
    class inicio,pago,vto,fin paso
    class nunca,vencida pregunta
    class corto nota
```

## Enviar un recordatorio

```mermaid
sequenceDiagram
    autonumber
    actor U as Dueño
    participant P as PWA
    participant A as API
    participant D as PostgreSQL
    participant W as WhatsApp

    U->>P: Abre el inicio
    P->>A: GET /api/dashboard
    A->>D: Socios activos, vencimientos y envíos
    D-->>A: Datos
    A->>A: Elige a quién avisar hoy y arma cada mensaje
    A-->>P: Contadores y recordatorios con su enlace wa.me
    P-->>U: "Recordatorios para hoy"

    U->>P: Toca "Enviar recordatorio"
    par Abre WhatsApp
        P->>W: wa.me con el mensaje escrito
        U->>W: Toca "Enviar"
    and Registra el envío
        P->>A: POST /api/reminders
        A->>A: Comprueba que todavía corresponda
        A->>D: Guarda tipo, fecha y vencimiento avisado
        A-->>P: Registrado
    end

    opt No llegó a mandarlo
        U->>P: Toca "No lo envié"
        P->>A: DELETE /api/members/{id}/reminders/{type}
        A->>D: Borra el registro
    end
```

Cada aviso de vencimiento sale una sola vez por cuota. Cuando el socio paga, cambia el vencimiento y se habilitan otra vez. El de saldo pendiente sí se puede repetir.

## Permiso y foto del socio

```mermaid
sequenceDiagram
    autonumber
    actor U as Dueño o empleado
    participant P as PWA del gimnasio
    participant A as API
    participant D as PostgreSQL
    actor T as Socio, en su teléfono

    U->>P: Pide el permiso con QR
    P->>A: POST /api/members/{id}/consent-links
    A->>D: Guarda el hash del código (15 minutos)
    A-->>P: Código
    P-->>U: Muestra el QR

    U->>T: Le pide que escanee el QR
    T->>A: GET /api/public/consents/{token}
    A-->>T: Aviso de privacidad
    T->>T: Lee, acepta y escribe su DNI
    T->>A: POST /api/public/consents/{token}
    alt El DNI no coincide
        A->>D: Suma un intento fallido (máximo 5)
        A-->>T: Error, puede corregirlo
    else Coincide
        A->>D: Guarda la decisión con el texto que leyó
        A-->>T: Listo
    end

    P->>A: Consulta cada pocos segundos
    A-->>P: El socio aceptó
    U->>P: Saca la foto y la encuadra
    P->>P: Recorta a 400 × 400 y comprime
    P->>A: PUT /api/members/{id}/photo
    A->>A: Comprueba permiso, tamaño y formato
    A->>D: Guarda la imagen
    A-->>P: Foto guardada
```

- Si el socio dice que no, también se registra, y se inscribe igual.
- Por un menor de 18 acepta un adulto, con su nombre y DNI.
- También puede firmar una hoja, sin usar el QR.

## Invitar a un empleado

```mermaid
sequenceDiagram
    autonumber
    actor U as Dueño
    participant P as PWA del dueño
    participant A as API
    participant D as PostgreSQL
    actor T as Empleado, en su teléfono
    participant G as Google

    U->>P: "Agregar empleado" y escribe el nombre
    P->>A: POST /api/employees/invitations
    A->>D: Guarda el hash del código (15 minutos)
    A-->>P: Código
    P-->>U: Muestra el QR

    U->>T: Le pide que escanee el QR
    T->>A: GET /api/public/invitations/{token}
    A-->>T: A quién está dirigida
    T->>G: Elige su cuenta
    G-->>T: ID token
    T->>A: POST /api/public/invitations/{token}
    A->>A: Verifica el ID token
    A->>D: Crea el usuario pendiente y gasta el código
    A-->>T: Falta que te aprueben

    P->>A: Consulta cada pocos segundos
    A-->>P: Empleado pendiente, con su email
    U->>P: Comprueba el email y toca "Aprobar"
    P->>A: POST /api/employees/{id}/approve
    A->>D: Usuario activo
    T->>A: Inicia sesión con Google
```

El QR nunca da acceso por sí solo: si lo escaneó otra persona, el dueño ve un email que no conoce y lo rechaza.

El código va después del `#` de la dirección. El navegador no le manda esa parte al servidor de las pantallas, así que no queda en sus registros.
