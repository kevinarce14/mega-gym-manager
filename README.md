# MEGA GYM – Gestión de socios y cuotas

Aplicación web (PWA) para que el dueño de MEGA GYM registre socios y pagos, vea vencimientos y deudas, y mande recordatorios por WhatsApp.

> 🚧 En desarrollo. Etapas completas: **1 – Setup**, **2 – Socios**, **3 – Cuotas y pagos**, **4 – Seguridad** (backend), **5 – Frontend base** (login y socios), **6 – Pagos** (registrar pagos, saldos e historial), **7 – Panel y recordatorios** (contadores y avisos por WhatsApp), **8 – Reportes y configuración** (caja, morosos, altas y bajas; precios, mensajes y contraseña) y **9 – Fotos** (cámara, recorte y consentimiento del socio).

## Tecnologías

| Parte | Stack |
|---|---|
| Backend | Java 21 · Spring Boot 4.2 · Spring Data JPA · Spring Security (JWT) · Flyway · Maven |
| Frontend | React 19 · TypeScript · Vite 8 · Tailwind CSS 4 · React Router · TanStack Query · React Hook Form + Zod · Vitest |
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

Abrí `.env` y completá estos valores. Este archivo **no** se sube al repositorio.

| Variable | Qué poner |
|---|---|
| `DB_PASSWORD` | Una contraseña propia para la base local |
| `ADMIN_USERNAME` | El usuario para entrar a la app (por ejemplo `admin`) |
| `ADMIN_PASSWORD` | Su contraseña, de 8 a 72 caracteres |
| `JWT_SECRET` | La clave que firma las sesiones. Generala con el comando de abajo |

```powershell
$b = New-Object byte[] 48; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
```

El resto de las variables tiene valores por defecto que sirven para desarrollo. Cada una está explicada en `.env.example`.

El usuario administrador se crea solo la **primera vez** que arranca el backend. Si después cambiás `ADMIN_PASSWORD`, no pasa nada: la contraseña se cambia desde la app (o con `ADMIN_RESET_PASSWORD`, ver *Problemas frecuentes*).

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

#### Iniciar sesión

Toda la API, salvo el login y el health, pide un token. Para probarla desde Swagger:

1. Ejecutá `POST /api/auth/login` con tu `ADMIN_USERNAME` y `ADMIN_PASSWORD`.
2. Copiá el `accessToken` de la respuesta.
3. Tocá **Authorize** (arriba a la derecha), pegalo y confirmá.

La sesión dura 15 horas (`JWT_TTL`). Después de 5 intentos fallidos seguidos, el usuario queda bloqueado 15 minutos.

Desde PowerShell:

```powershell
$login = Invoke-RestMethod -Method Post http://localhost:8080/api/auth/login -ContentType "application/json" -Body '{"username":"admin","password":"tu_clave"}'
$h = @{ Authorization = "Bearer $($login.accessToken)" }
Invoke-RestMethod http://localhost:8080/api/members -Headers $h
```

### 4. Frontend (en otra terminal)

```powershell
cd frontend
npm.cmd install    # solo la primera vez
npm.cmd run dev
```

Queda en http://localhost:5173. Entrá con tu `ADMIN_USERNAME` y `ADMIN_PASSWORD`. En desarrollo, Vite reenvía las llamadas a `/api` al backend.

## Tests

```powershell
cd backend
.\mvnw.cmd test        # requiere Docker Desktop abierto: Testcontainers levanta un PostgreSQL descartable

cd ..\frontend
npm.cmd run lint
npm.cmd run build
npm.cmd test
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
- **`npm.ps1` no se puede cargar porque la ejecución de scripts está deshabilitada**: usá `npm.cmd` en lugar de `npm`, como en los comandos de este README.
- **El backend no arranca y el error menciona `JWT_SECRET`**: falta en el `.env`, no está en Base64 o es muy corta. Generala con el comando de la sección *Variables de entorno*.
- **El log dice "No hay ningún usuario para iniciar sesión"**: faltan `ADMIN_USERNAME` y `ADMIN_PASSWORD` en el `.env`. Agregalos y reiniciá el backend.
- **Me olvidé la contraseña**: en el `.env`, poné la nueva en `ADMIN_PASSWORD` y `ADMIN_RESET_PASSWORD=true`. Reiniciá el backend y volvé a poner `ADMIN_RESET_PASSWORD=false`.
- **"Demasiados intentos fallidos"**: esperá los minutos que indica o reiniciá el backend (el contador se guarda en memoria).
