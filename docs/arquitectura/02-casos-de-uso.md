# 2. Casos de uso

[← Índice](README.md)

El **dueño** (`ADMIN`) puede hacer todo lo que hace un **empleado** (`EMPLOYEE`), y además lo que figura en el segundo diagrama.

## Atención en el mostrador: empleado y dueño

```mermaid
flowchart LR
    empleado(("Empleado"))
    dueno(("Dueño"))

    subgraph mostrador["Mostrador"]
        direction TB
        subgraph cobros["Cobros"]
            c1(["Registrar el pago de una cuota"])
            c2(["Cobrar un saldo pendiente"])
            c3(["Cobrar un día suelto"])
            c4(["Vender una bebida"])
        end
        subgraph socios["Socios"]
            s1(["Buscar y ver socios"])
            s2(["Registrar o editar un socio"])
            s3(["Reactivar un socio"])
            s4(["Pedir permiso y sacar la foto"])
        end
        subgraph consulta["Consulta"]
            p1(["Ver los contadores del panel"])
            p2(["Ver los precios vigentes"])
        end
    end

    dueno -.->|"también es"| empleado
    empleado --- cobros
    empleado --- socios
    empleado --- consulta

    classDef actor fill:#171717,stroke:#f97316,stroke-width:2px,color:#ffffff
    classDef caso fill:#ffedd5,stroke:#f97316,color:#171717
    class empleado,dueno actor
    class c1,c2,c3,c4,s1,s2,s3,s4,p1,p2 caso
    style mostrador fill:#f9731610,stroke:#f97316
    style cobros fill:#f9731615,stroke:#f97316,stroke-dasharray:4 4
    style socios fill:#f9731615,stroke:#f97316,stroke-dasharray:4 4
    style consulta fill:#f9731615,stroke:#f97316,stroke-dasharray:4 4
```

## Administración: solo el dueño

```mermaid
flowchart LR
    dueno(("Dueño"))

    subgraph admin["Administración"]
        direction TB
        subgraph control["Control"]
            a1(["Anular un cobro, con motivo"])
            a2(["Dar de baja un socio"])
            a3(["Ver quién registró cada cobro"])
        end
        subgraph avisos["Recordatorios"]
            r1(["Ver los recordatorios de hoy"])
            r2(["Enviar un recordatorio por WhatsApp"])
            r3(["Marcar que no se envió"])
        end
        subgraph reportes["Reportes"]
            q1(["Ver la caja del mes"])
            q2(["Ver los pagos pendientes"])
            q3(["Ver altas y bajas"])
        end
        subgraph config["Configuración"]
            f1(["Cambiar precios y bebidas"])
            f2(["Editar los mensajes"])
            f3(["Invitar y aprobar empleados"])
            f4(["Quitar el acceso a un empleado"])
        end
    end

    dueno --- control
    dueno --- avisos
    dueno --- reportes
    dueno --- config

    classDef actor fill:#171717,stroke:#f97316,stroke-width:2px,color:#ffffff
    classDef caso fill:#ffedd5,stroke:#f97316,color:#171717
    class dueno actor
    class a1,a2,a3,r1,r2,r3,q1,q2,q3,f1,f2,f3,f4 caso
    style admin fill:#f9731610,stroke:#f97316
    style control fill:#f9731615,stroke:#f97316,stroke-dasharray:4 4
    style avisos fill:#f9731615,stroke:#f97316,stroke-dasharray:4 4
    style reportes fill:#f9731615,stroke:#f97316,stroke-dasharray:4 4
    style config fill:#f9731615,stroke:#f97316,stroke-dasharray:4 4
```

- **Anular es solo del dueño:** si no, alguien podría cobrar en efectivo, anular el pago y quedarse con la plata.
- **Los recordatorios también:** salen del WhatsApp de quien toca el botón, y tienen que salir del suyo.

## Sin iniciar sesión: con un QR

```mermaid
flowchart LR
    socio(("Socio"))
    adulto(("Adulto<br/>responsable"))
    nuevo(("Empleado<br/>nuevo"))

    subgraph qr["Código de un solo uso, vence a los 15 minutos"]
        direction TB
        v1(["Leer el aviso de privacidad"])
        v2(["Aceptar o rechazar la foto"])
        v3(["Aceptar la invitación con Google"])
    end

    google["Google"]

    socio --- v1
    socio --- v2
    adulto ---|"por un menor de 18"| v2
    nuevo --- v3
    v3 -.->|verifica la cuenta| google

    classDef actor fill:#171717,stroke:#f97316,stroke-width:2px,color:#ffffff
    classDef caso fill:#ffedd5,stroke:#f97316,color:#171717
    classDef externo fill:#e5e7eb,stroke:#6b7280,color:#171717
    class socio,adulto,nuevo actor
    class v1,v2,v3 caso
    class google externo
    style qr fill:#f9731615,stroke:#f97316
```

El empleado que acepta la invitación queda pendiente: no puede ver nada hasta que el dueño lo aprueba.

Los permisos se controlan en el backend, en [`SecurityConfig`](../../backend/src/main/java/com/megagym/security/SecurityConfig.java), y los comprueba [`RolePermissionsTest`](../../backend/src/test/java/com/megagym/security/RolePermissionsTest.java).
