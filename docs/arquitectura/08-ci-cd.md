# 8. CI/CD y copias de seguridad

[← Índice](README.md)

## Ramas

El proyecto sigue GitFlow: cada funcionalidad se hace en su rama, se junta en `develop` y pasa a `main` cuando está lista. Lo que llega a `main` se publica.

```mermaid
gitGraph
    commit id: "inicio"
    branch develop
    commit id: "setup"
    branch feature/roles-empleados
    commit id: "rol EMPLOYEE"
    commit id: "pantallas limitadas"
    checkout develop
    merge feature/roles-empleados
    branch feature/invitar-empleados
    commit id: "QR en el backend"
    commit id: "pantallas del QR"
    checkout develop
    merge feature/invitar-empleados
    checkout main
    merge develop tag: "se publica"
```

*Ejemplo simplificado del flujo.*

## De un commit a producción

```mermaid
flowchart TB
    push(["git push"])

    subgraph ci["GitHub Actions, en cada push"]
        b1["<b>Backend</b><br/>Tests: JUnit + Testcontainers"] --> b2["Construye la<br/>imagen Docker"]
        f1["<b>Frontend</b><br/>Lint"] --> f2["Build"] --> f3["Tests: Vitest"]
    end

    main{"¿Es main y<br/>terminó todo bien?"}
    fin(["No se publica"])

    subgraph cd["Render, según qué cambió"]
        api["<b>Backend</b><br/>Arranca la imagen nueva"] --> flyway["Flyway aplica<br/>las migraciones"] --> salud["Responde<br/>/api/health/live"]
        web["<b>Pantallas</b><br/>Publica el sitio estático"]
    end

    push --> b1 & f1
    b2 & f3 --> main
    main -->|No| fin
    main -->|Sí| api & web

    classDef paso fill:#171717,stroke:#f97316,stroke-width:2px,color:#ffffff
    classDef pregunta fill:#f97316,stroke:#9a3412,color:#171717
    classDef extremo fill:#e5e7eb,stroke:#6b7280,color:#171717
    class b1,b2,f1,f2,f3,api,flyway,salud,web paso
    class main pregunta
    class push,fin extremo
    style ci fill:#f9731610,stroke:#f97316
    style cd fill:#f9731610,stroke:#f97316
```

- **Testcontainers** levanta un PostgreSQL descartable: los tests corren contra una base de verdad.
- **Un cambio solo del frontend no vuelve a publicar el backend**, y al revés.

Los archivos: [`ci.yml`](../../.github/workflows/ci.yml) y [`render.yaml`](../../render.yaml).

## Copia de seguridad semanal

Corre los domingos en un repositorio privado aparte, porque este es público y la copia tiene datos personales.

```mermaid
flowchart LR
    reloj(["Domingo<br/>03:17"]) --> dump["pg_dump de la<br/>base de Neon"]
    dump --> restore["Restaura en una<br/>base descartable"]
    restore --> check{"¿Restaura y<br/>tiene datos?"}
    check -->|No| aviso["GitHub avisa<br/>por email"]
    check -->|Sí| cifra["Cifra con<br/>AES-256"]
    cifra --> guarda[("Se guarda<br/>90 días")]

    classDef paso fill:#171717,stroke:#f97316,stroke-width:2px,color:#ffffff
    classDef pregunta fill:#f97316,stroke:#9a3412,color:#171717
    classDef extremo fill:#e5e7eb,stroke:#6b7280,color:#171717
    class dump,restore,cifra paso
    class check,guarda pregunta
    class reloj,aviso extremo
```

Cada copia se restaura antes de guardarla, para saber que sirve. La plantilla es [`backup.yml`](../../backup/backup.yml) y los pasos para recuperar una están en el [README principal](../../README.md#restaurar-una-copia).
