# Arquitectura de MEGA GYM

Cómo está construido el sistema, en diagramas. Están escritos en [Mermaid](https://mermaid.js.org): GitHub los dibuja solo y se editan como texto, junto con el código.

```mermaid
flowchart LR
    gente["Dueño y empleados<br/>desde el celular"]
    pwa["PWA<br/>React + TypeScript"]
    api["API REST<br/>Java 21 + Spring Boot 4"]
    db[("PostgreSQL<br/>Neon")]
    wa["WhatsApp"]
    socio["Socio"]

    gente -->|usan| pwa
    pwa -->|"HTTPS + JWT"| api
    api -->|JPA| db
    pwa -.->|"abre el mensaje listo"| wa
    wa -.->|recordatorio| socio

    classDef persona fill:#ffedd5,stroke:#c2410c,color:#171717
    classDef propio fill:#171717,stroke:#f97316,stroke-width:2px,color:#ffffff
    classDef datos fill:#f97316,stroke:#9a3412,color:#171717
    classDef externo fill:#e5e7eb,stroke:#6b7280,color:#171717
    class gente,socio persona
    class pwa,api propio
    class db datos
    class wa externo
```

## Diagramas

| # | Documento | Qué responde |
|---|---|---|
| 1 | [Contexto y contenedores](01-contexto-y-contenedores.md) | ¿Quién usa el sistema y de qué partes está hecho? |
| 2 | [Casos de uso](02-casos-de-uso.md) | ¿Qué puede hacer cada persona? |
| 3 | [Entidad-relación](03-entidad-relacion.md) | ¿Qué datos se guardan y cómo se relacionan? |
| 4 | [Componentes y clases](04-componentes-y-clases.md) | ¿Cómo se organiza el código del backend? |
| 5 | [Secuencia](05-secuencia.md) | ¿Qué pasa, paso a paso, en las operaciones principales? |
| 6 | [Estados](06-estados.md) | ¿Por qué situaciones pasan un socio, una cuota o un empleado? |
| 7 | [Despliegue](07-despliegue.md) | ¿Dónde corre cada parte? |
| 8 | [CI/CD y copias de seguridad](08-ci-cd.md) | ¿Cómo llega un cambio a producción? |
| 9 | [Navegación](09-navegacion.md) | ¿Qué pantallas hay y cómo se conectan? |

## Decisiones principales

| Decisión | Por qué |
|---|---|
| **PWA** en lugar de app nativa | Un solo código para celular y computadora, sin tiendas de aplicaciones |
| **El estado del socio se calcula**, no se guarda | Cambia con el paso de los días: guardado, quedaría desactualizado |
| **Los cobros se anulan**, no se borran | Queda el historial, con el motivo |
| **El usuario y su rol se leen en cada solicitud** | Un JWT no se puede anular: así, quitar un acceso tiene efecto inmediato |
| **Cerrado por defecto** | Un endpoint que no se habilita para los empleados es solo del dueño |
| **Fotos en la base**, servidas con login | Son privadas y entran en la misma copia de seguridad |
| **`ReminderSender` es una interfaz** | Permite pasar al envío automático sin reescribir la lógica |

## Cómo mantenerlos

- Si cambia una migración, un permiso, una ruta o un servicio, actualizar el diagrama en el mismo commit.
- Para verlos en VS Code: extensión *Markdown Preview Mermaid Support*.
- Para exportar uno como imagen: pegarlo en [mermaid.live](https://mermaid.live).
