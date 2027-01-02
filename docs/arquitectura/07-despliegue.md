# 7. Diagrama de despliegue

[← Índice](README.md)

Hay tres entornos separados, con el mismo código y distinta configuración.

## Producción

```mermaid
flowchart TB
    subgraph celular["Celular o computadora"]
        pwa["<b>PWA instalada</b><br/>Navegador + service worker"]
    end

    subgraph render["Render"]
        estatico["<b>mega-gym</b><br/>Sitio estático<br/>HTML, CSS y JS"]
        subgraph docker["Contenedor Docker, región Virginia"]
            api["<b>mega-gym-api</b><br/>Java 21 + Spring Boot<br/>usuario sin privilegios"]
        end
    end

    subgraph neon["Neon, AWS us-east-1"]
        pooler["<b>Pooler</b><br/>conexiones compartidas"]
        db[("<b>PostgreSQL 18</b>")]
    end

    google["<b>Google</b>"]
    whatsapp["<b>WhatsApp</b>"]

    pwa -->|"HTTPS: pantallas"| estatico
    pwa -->|"HTTPS: /api + JWT"| api
    pwa -->|"ID token"| google
    pwa -->|"wa.me"| whatsapp
    api -->|"claves públicas"| google
    api -->|"la aplicación<br/>JDBC + SSL, hasta 5 conexiones"| pooler
    pooler --> db
    api -->|"Flyway, al arrancar<br/>conexión directa + SSL"| db

    classDef cliente fill:#ffedd5,stroke:#c2410c,color:#171717
    classDef propio fill:#171717,stroke:#f97316,stroke-width:2px,color:#ffffff
    classDef datos fill:#f97316,stroke:#9a3412,color:#171717
    classDef externo fill:#e5e7eb,stroke:#6b7280,color:#171717
    class pwa cliente
    class estatico,api propio
    class pooler,db datos
    class google,whatsapp externo
    style celular fill:#f9731610,stroke:#f97316
    style render fill:#f9731610,stroke:#f97316
    style docker fill:#f9731620,stroke:#f97316,stroke-dasharray:4 4
    style neon fill:#f9731610,stroke:#f97316
```

- **Backend y base en la misma zona:** cada consulta viaja poco.
- **Flyway usa la conexión directa** porque las migraciones no funcionan bien con pooling.
- **Neon se apaga sin uso** y se despierta con la primera consulta. El pool de la aplicación suelta las conexiones para permitirlo.
- **En el plan gratis, Render apaga el backend** después de unos 15 minutos sin visitas. Las pantallas siguen disponibles.
- **Los secretos** están solo en variables de entorno. CORS acepta únicamente la dirección de la PWA.

La configuración está en [`render.yaml`](../../render.yaml) y la imagen en el [`Dockerfile`](../../backend/Dockerfile).

## Demo online

Usa datos inventados y servicios propios: no comparte nada con la base del gimnasio.

```mermaid
flowchart LR
    visita["<b>Visitante</b>"]
    subgraph vercel["Vercel"]
        front["<b>Pantallas</b><br/>VITE_DEMO=true"]
    end
    subgraph render["Render, otro espacio de trabajo"]
        api["<b>mega-gym-demo-api</b><br/>perfil demo"]
    end
    subgraph neon["Neon, otro proyecto"]
        db[("<b>megagym_demo</b><br/>50 socios ficticios")]
    end

    visita -->|HTTPS| front
    visita -->|"HTTPS: /api"| api
    api -->|"recarga los datos<br/>en cada arranque"| db

    classDef cliente fill:#ffedd5,stroke:#c2410c,color:#171717
    classDef propio fill:#171717,stroke:#f97316,stroke-width:2px,color:#ffffff
    classDef datos fill:#f97316,stroke:#9a3412,color:#171717
    class visita cliente
    class front,api propio
    class db datos
    style vercel fill:#f9731610,stroke:#f97316
    style render fill:#f9731610,stroke:#f97316
    style neon fill:#f9731610,stroke:#f97316
```

El perfil `demo` se niega a arrancar si el nombre de la base no termina en `_demo`.

## Desarrollo local

```mermaid
flowchart LR
    subgraph pc["Computadora de desarrollo"]
        nav["<b>Navegador</b><br/>localhost:5173"]
        vite["<b>Vite</b><br/>puerto 5173"]
        api["<b>Spring Boot</b><br/>puerto 8080"]
        subgraph compose["Docker Compose"]
            db[("<b>PostgreSQL 17</b><br/>puerto 5434")]
        end
        env["<b>.env</b><br/>no se sube a Git"]
    end

    nav --> vite
    vite -->|"reenvía /api"| api
    api --> db
    env -.-> api
    env -.-> compose

    classDef cliente fill:#ffedd5,stroke:#c2410c,color:#171717
    classDef propio fill:#171717,stroke:#f97316,stroke-width:2px,color:#ffffff
    classDef datos fill:#f97316,stroke:#9a3412,color:#171717
    classDef externo fill:#e5e7eb,stroke:#6b7280,color:#171717
    class nav cliente
    class vite,api propio
    class db datos
    class env externo
    style pc fill:#f9731610,stroke:#f97316
    style compose fill:#f9731620,stroke:#f97316,stroke-dasharray:4 4
```

Como Vite reenvía `/api`, para el navegador todo viene del mismo origen y no interviene CORS. Los pasos para levantarlo están en el [README principal](../../README.md#cómo-levantar-el-proyecto).
