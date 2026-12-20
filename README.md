# MEGA GYM – Gestión de socios y cuotas

Aplicación web (PWA) para que el dueño de MEGA GYM registre socios y pagos, vea vencimientos y deudas, y mande recordatorios por WhatsApp.

> 🚧 En desarrollo. Etapas completas: **1 – Setup** y **2 – Socios (backend)**.

## Tecnologías

| Parte | Stack |
|---|---|
| Backend | Java 21 · Spring Boot 4.2 · Spring Data JPA · Flyway · Maven |
| Frontend | React 19 · TypeScript · Vite 8 · Tailwind CSS 4 |
| Base de datos | PostgreSQL 17 (Docker en local, Neon en producción) |

## Estructura

```
mega-gym-manager/
├── backend/             → API REST (Spring Boot)
├── frontend/            → Aplicación web (React + Vite)
├── docker-compose.yml   → PostgreSQL local
├── .env.example         → Variables de entorno (plantilla)
└── CLAUDE.md            → Contexto y reglas del proyecto
```

## Requisitos (Windows)

- **JDK 21**: `winget install EclipseAdoptium.Temurin.21.JDK`
- **Node.js 20 o superior** (con npm)
- **Docker Desktop** (abierto y con el motor corriendo)
- Maven **no** hace falta: el proyecto trae el Maven Wrapper (`mvnw.cmd`).

## Cómo levantar el proyecto

Todos los comandos son para **PowerShell**, desde la raíz del repositorio.

### 1. Variables de entorno (solo la primera vez)

```powershell
Copy-Item .env.example .env
```

Abrí `.env` y cambiá `DB_PASSWORD` por una contraseña propia. Este archivo **no** se sube al repositorio.

### 2. Base de datos

```powershell
docker compose up -d
```

PostgreSQL queda en `localhost:5434` (se usa el 5434 para no chocar con otras instalaciones de PostgreSQL).
Para conectarte con DBeaver o pgAdmin, usá los datos de tu `.env`.

### 3. Backend

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Queda en http://localhost:8080. Al arrancar, Flyway aplica las migraciones de `src/main/resources/db/migration`.

- Estado de la API: http://localhost:8080/api/health
- Documentación interactiva (Swagger): http://localhost:8080/swagger-ui.html

### 4. Frontend (en otra terminal)

```powershell
cd frontend
npm install        # solo la primera vez
npm run dev
```

Queda en http://localhost:5173. En desarrollo, Vite reenvía las llamadas a `/api` al backend.

## Tests

```powershell
cd backend
.\mvnw.cmd test        # requiere Docker Desktop abierto: Testcontainers levanta un PostgreSQL descartable

cd ..\frontend
npm run lint
npm run build
```

## Comandos útiles

| Acción | Comando |
|---|---|
| Detener la base (conserva los datos) | `docker compose down` |
| Borrar la base por completo | `docker compose down -v` |
| Ver logs de la base | `docker compose logs -f postgres` |
| Consola SQL | `docker exec -it megagym-postgres psql -U megagym -d megagym` |

## Problemas frecuentes

- **El backend no arranca y el error menciona Hikari o Flyway**: Docker Desktop no está abierto o la base no levantó. Ejecutá `docker compose up -d`.
- **`port is already allocated` al levantar la base**: otro programa usa el puerto 5434. Cambiá `DB_PORT` en `.env`.
- **`java` no se reconoce como comando**: reiniciá VS Code o la terminal después de instalar el JDK.
