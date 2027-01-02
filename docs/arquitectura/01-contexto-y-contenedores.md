# 1. Contexto y contenedores

[← Índice](README.md)

Los dos primeros niveles del [modelo C4](https://c4model.com): primero el sistema visto desde afuera y después las partes que lo forman.

## Contexto

```mermaid
flowchart TB
    dueno["<b>Dueño</b><br/>Administra el gimnasio"]
    empleado["<b>Empleado</b><br/>Cobra y registra socios"]
    socio["<b>Socio</b><br/>Entrena y paga su cuota"]

    sistema["<b>MEGA GYM</b><br/>Socios, cuotas, vencimientos,<br/>caja y recordatorios"]

    google["<b>Google</b><br/>Verifica la identidad"]
    whatsapp["<b>WhatsApp</b><br/>Entrega los mensajes"]

    dueno -->|"cobra, configura,<br/>ve reportes y avisa"| sistema
    empleado -->|"cobra y registra"| sistema
    socio -->|"acepta o rechaza<br/>su foto con un QR"| sistema
    sistema -->|"valida el inicio de sesión"| google
    sistema -->|"abre un enlace wa.me<br/>con el mensaje escrito"| whatsapp
    whatsapp -.->|"recordatorio"| socio

    classDef persona fill:#ffedd5,stroke:#c2410c,color:#171717
    classDef propio fill:#171717,stroke:#f97316,stroke-width:2px,color:#ffffff
    classDef externo fill:#e5e7eb,stroke:#6b7280,color:#171717
    class dueno,empleado,socio persona
    class sistema propio
    class google,whatsapp externo
```

El sistema no manda mensajes por su cuenta: prepara el texto y abre WhatsApp. El dueño toca "Enviar" desde su propio número.

## Contenedores

```mermaid
flowchart TB
    usuario["<b>Dueño o empleado</b>"]
    invitado["<b>Socio o empleado nuevo</b><br/>Llega con un QR, sin sesión"]

    subgraph mega["MEGA GYM"]
        pwa["<b>Aplicación web (PWA)</b><br/>React 19, TypeScript, Vite, Tailwind<br/>TanStack Query, React Hook Form, Zod"]
        api["<b>API REST</b><br/>Java 21, Spring Boot 4<br/>Spring Security, JPA, Flyway"]
        db[("<b>Base de datos</b><br/>PostgreSQL<br/>incluye las fotos")]
    end

    google["<b>Google Identity Services</b>"]
    whatsapp["<b>WhatsApp</b>"]

    usuario --> pwa
    invitado -->|"/permiso o /empleado"| pwa
    pwa -->|"JSON por HTTPS<br/>Authorization: Bearer"| api
    api -->|"JDBC con SSL"| db
    pwa -->|"pide el ID token"| google
    api -->|"descarga las claves públicas"| google
    pwa -->|"enlace wa.me"| whatsapp

    classDef persona fill:#ffedd5,stroke:#c2410c,color:#171717
    classDef propio fill:#171717,stroke:#f97316,stroke-width:2px,color:#ffffff
    classDef datos fill:#f97316,stroke:#9a3412,color:#171717
    classDef externo fill:#e5e7eb,stroke:#6b7280,color:#171717
    class usuario,invitado persona
    class pwa,api propio
    class db datos
    class google,whatsapp externo
    style mega fill:#f9731615,stroke:#f97316,stroke-dasharray:5 5
```

- **La PWA** guarda en el celular solo los archivos de la aplicación, para abrir rápido. Los datos de los socios siempre se piden a la API.
- **La API** concentra las reglas: precios, vencimientos, saldos y permisos. La PWA muestra lo que la API calcula.
- **La base** la modifica solo Flyway, con migraciones numeradas. Hibernate se limita a comprobar que las entidades coincidan.
