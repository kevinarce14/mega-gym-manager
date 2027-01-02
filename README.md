# MEGA GYM – Gestión de socios y cuotas

Aplicación web (PWA) para que el dueño de MEGA GYM registre socios y pagos, vea vencimientos y deudas, y mande recordatorios por WhatsApp.

> 🚧 En desarrollo. Etapas completas: **1 – Setup**, **2 – Socios**, **3 – Cuotas y pagos**, **4 – Seguridad** (backend), **5 – Frontend base** (login y socios), **6 – Pagos** (registrar pagos, saldos e historial), **7 – Panel y recordatorios** (contadores y avisos por WhatsApp), **8 – Reportes y configuración** (caja, pagos pendientes, altas y bajas; precios, mensajes y contraseña), **9 – Fotos** (cámara, recorte y consentimiento del socio) y **10 – PWA y deploy** (app instalable, publicación y copias de seguridad).

## Tecnologías

| Parte | Stack |
|---|---|
| Backend | Java 21 · Spring Boot 4.2 · Spring Data JPA · Spring Security (JWT) · Flyway · Maven |
| Frontend | React 19 · TypeScript · Vite 8 · Tailwind CSS 4 · React Router · TanStack Query · React Hook Form + Zod · Vitest |
| Base de datos | PostgreSQL (17 con Docker en local, 18 en Neon en producción) |

## Estructura

```
mega-gym-manager/
├── backend/             → API REST (Spring Boot)
├── frontend/            → Aplicación web (React + Vite)
├── backup/              → Plantilla de la copia de seguridad semanal
├── docs/arquitectura/   → Diagramas de la aplicación
├── docker-compose.yml   → PostgreSQL local
├── render.yaml          → Configuración del backend en Render
├── render-demo.yaml     → Lo mismo, para la demo online
├── .env.example         → Variables de entorno (plantilla)
└── CLAUDE.md            → Contexto y reglas del proyecto
```

Los diagramas (casos de uso, entidad-relación, secuencia, despliegue y otros) están en [`docs/arquitectura`](docs/arquitectura/README.md).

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
| `GOOGLE_CLIENT_ID` | Opcional: ID de cliente de Google, para entrar con Google |
| `ADMIN_EMAIL` | Opcional: la cuenta de Google del administrador |
| `ADMIN_NAME` | Opcional: cómo se lo muestra ("Cobró: César") |

```powershell
$b = New-Object byte[] 48; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
```

El resto de las variables tiene valores por defecto que sirven para desarrollo. Cada una está explicada en `.env.example`.

El usuario administrador se crea solo la **primera vez** que arranca el backend. Si después cambiás `ADMIN_PASSWORD`, no pasa nada: la contraseña se cambia en `/configuracion?ver=clave` (o con `ADMIN_RESET_PASSWORD`, ver *Problemas frecuentes*).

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

## Demo con datos inventados

Para mostrar la aplicación o probarla sin tocar tus datos. Usa una base aparte (`megagym_demo`), en el mismo PostgreSQL de Docker.

```powershell
cd backend
.\demo.cmd          # inicia la demo. La primera vez crea la base y carga los datos
.\demo.cmd reset    # borra lo que hayas cambiado y la carga de nuevo, con las fechas al día
```

Reemplaza al paso 3: no pueden correr los dos backends a la vez. El frontend, en otra terminal, se inicia en modo demo:

```powershell
cd frontend
npm.cmd run demo
```

El usuario (`demo`) y la contraseña (`megagym-demo`) se ven en la pantalla de entrada, ya completados. En este modo las pantallas se comportan como en la demo online: no dejan subir fotos ni cambiar la contraseña. Para probar eso, usá `npm.cmd run dev`.

Trae 50 socios ficticios que cubren todos los casos:

| Caso | Ejemplo |
|---|---|
| Vence hoy | Zoe Cáceres (Adrián Duarte ya tiene el recordatorio enviado) |
| Vencido | Ignacio Maldonado, hace 3 días |
| Inactivo | Silvina Vera |
| Se anotó y nunca pagó | Ramiro Ugarte |
| Con deuda | Tamara Sosa (al día) y Lucas Ortiz (vencido) |
| Debe de una cuota vieja | Valentina Vega |
| Pagó la cuota en dos partes | Olivia Ojeda |
| Pagó varios meses juntos | Rocío Quiroga |
| Pago anulado | Walter Zárate |
| Pagos por día y bebidas | "Días sueltos" y "Bebidas", en la caja del mes |
| Registro incompleto | Joaquín Ibarra |
| Se fue y volvió | Yamil Bustos |
| Dado de baja, para probar "Reactivar" | Marina Bravo: registrala de nuevo con el DNI `99372193` |

Las fechas se calculan respecto del día en que se cargan los datos: si pasaron varios días, usá `reset` antes de mostrarla. Los teléfonos no existen; para recibir vos los recordatorios, poné tu número en `DEMO_PHONE` (en el `.env`) y reiniciá con `reset`.

Los socios están en `backend/src/main/java/com/megagym/demo/DemoMembers.java`. El perfil `demo` se niega a arrancar con una base cuyo nombre no termine en `_demo`.

### Demo online

La misma demo, publicada para mostrarla con un enlace. Usa servicios separados de los del gimnasio:

| Parte | Dónde | Configuración |
|---|---|---|
| Base | Un proyecto propio de Neon, con una base llamada `megagym_demo` | Conexión directa (sin `-pooler`) |
| Backend | **Otro espacio de trabajo** de Render: las 750 horas gratis se reparten entre los servicios de cada espacio | Blueprint con *Blueprint Path* `render-demo.yaml` |
| Frontend | Un proyecto de Vercel, con el mismo repositorio y la carpeta `frontend` | `VITE_API_URL` (la dirección de Render) y `VITE_DEMO=true` |

El usuario y la contraseña se ven en la pantalla de entrada, ya completados: alcanza con tocar "Entrar a la demo". Los datos se cargan de nuevo cada vez que el servidor arranca, y Render lo apaga después de 15 minutos sin visitas. No se puede cambiar la contraseña ni subir fotos. Los primeros 10 días del mes, los reportes se abren en el mes anterior, porque el actual casi no tiene pagos.

Al instalarla en el celular aparece como **MEGA GYM DEMO**, para no confundirla con la del gimnasio.

No usar un servicio que la mantenga despierta: si no se reinicia, los datos quedan viejos.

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

## Producción

| Parte | Servicio | Cómo se publica |
|---|---|---|
| Frontend | Render, sitio estático (`mega-gym` en `render.yaml`) | Solo, con cada push a `main` que cambie el frontend, si la CI terminó bien |
| Backend | Render, Docker (`mega-gym-api` en `render.yaml`) | Solo, con cada push a `main` que cambie el backend, si la CI terminó bien |
| Base de datos | Neon (PostgreSQL 18) | Flyway aplica las migraciones cuando arranca el backend |

En el plan gratis, Render apaga el backend después de unos 15 minutos sin uso: la primera entrada puede tardar más de un minuto. Las pantallas no se apagan.

La demo online sigue en Vercel (ver [Demo online](#demo-online)): su plan gratis es solo para uso personal o no comercial.

### Variables de entorno

Las del backend están listadas en `render.yaml` y se cargan en Render → **Environment**. A tener en cuenta:

- **`DB_URL`** usa la conexión con pooling de Neon y **`SPRING_FLYWAY_URL`** la directa (el mismo host, sin `-pooler`). Las dos van en formato `jdbc:postgresql://host/base?sslmode=require`, sin usuario ni contraseña.
- **`CORS_ALLOWED_ORIGINS`** es la dirección de las pantallas en Render, sin barra final. Admite varias separadas por comas.
- **`GOOGLE_CLIENT_ID`** y **`ADMIN_EMAIL`** habilitan el inicio con Google. El administrador entra solo con la cuenta de `ADMIN_EMAIL`: para cambiarla, editá la variable y reiniciá. Si falta alguna, se entra con usuario y contraseña.
- **`ADMIN_PASSWORD`** solo se usa la primera vez. Después, la contraseña se cambia en `/configuracion?ver=clave`, y los días y estados en `/configuracion?ver=dias`. No tienen botón en la app, para que el dueño no los modifique sin querer.

El frontend usa **`VITE_API_URL`**, la dirección del backend. Render la completa sola. Si cambia, hay que volver a publicar. Lo mismo pasa con **`VITE_GOOGLE_CLIENT_ID`**, que Render copia de `GOOGLE_CLIENT_ID`. La dirección de las pantallas tiene que figurar en los "Orígenes autorizados de JavaScript" de Google Cloud Console.

### Instalar la app en el celular

- **Android:** abrir la dirección en Chrome → menú → **Instalar app**.
- **iPhone:** abrirla en Safari → **Compartir** → **Agregar a inicio**.

## Copias de seguridad

Todos los domingos, GitHub Actions copia la base de producción, restaura la copia en una base descartable para comprobar que sirve, la cifra y la guarda 90 días. Corre en un **repositorio privado aparte**, porque este es público y la copia tiene datos personales.

### Configurarlas (una sola vez)

1. En el repositorio privado, crear el archivo `.github/workflows/backup.yml` con el contenido de [`backup/backup.yml`](backup/backup.yml).
2. En **Settings → Secrets and variables → Actions**, crear dos secretos:
   - `DATABASE_URL`: la cadena de conexión tal como la da Neon (`postgresql://...`, no la de `jdbc:`).
   - `BACKUP_PASSPHRASE`: una clave larga para cifrar las copias. **Guardarla también fuera de GitHub**: sin ella no se pueden abrir, y GitHub no la vuelve a mostrar.
3. En **Actions → Backup → Run workflow**, hacer la primera copia.

Si una copia falla, GitHub avisa por email. Si se cambia la contraseña de la base en Neon, hay que actualizar `DATABASE_URL`.

### Restaurar una copia

Siempre en una base **nueva y vacía**, nunca encima de la de producción. Hace falta Docker Desktop abierto.

1. En el repositorio privado, **Actions → Backup**, abrir una corrida y descargar la copia de **Artifacts**. Descomprimir el `.zip`.
2. En PowerShell, desde esa carpeta, descifrarla (pide la clave):

   ```powershell
   & "C:\Program Files\Git\usr\bin\gpg.exe" --output copia.dump --decrypt (Get-Item *.dump.gpg).Name
   ```

3. Crear una base nueva en Neon y copiar su cadena de conexión **directa** (sin `-pooler`).
4. Restaurarla:

   ```powershell
   docker run --rm -v "${PWD}:/backup" postgres:18-alpine pg_restore --exit-on-error --no-owner --no-privileges -d "CADENA_DE_CONEXION" /backup/copia.dump
   ```

5. En Render, apuntar `DB_URL` y `SPRING_FLYWAY_URL` a la base nueva. Actualizar también `DATABASE_URL` en el repositorio de backups.
6. Borrar `copia.dump`: tiene los datos de los socios sin cifrar.

## Problemas frecuentes

- **El backend no arranca y el error menciona Hikari o Flyway**: Docker Desktop no está abierto o la base no levantó. Ejecutá `docker compose up -d`.
- **`port is already allocated` al levantar la base**: otro programa usa el puerto 5434. Cambiá `DB_PORT` en `.env`.
- **`java` no se reconoce como comando**: reiniciá VS Code o la terminal después de instalar el JDK.
- **`npm.ps1` no se puede cargar porque la ejecución de scripts está deshabilitada**: usá `npm.cmd` en lugar de `npm`, como en los comandos de este README.
- **El backend no arranca y el error menciona `JWT_SECRET`**: falta en el `.env`, no está en Base64 o es muy corta. Generala con el comando de la sección *Variables de entorno*.
- **El log dice "No hay ningún usuario para iniciar sesión"**: faltan `ADMIN_USERNAME` y `ADMIN_PASSWORD` en el `.env`. Agregalos y reiniciá el backend.
- **Me olvidé la contraseña**: en el `.env`, poné la nueva en `ADMIN_PASSWORD` y `ADMIN_RESET_PASSWORD=true`. Reiniciá el backend y volvé a poner `ADMIN_RESET_PASSWORD=false`.
- **"Demasiados intentos fallidos"**: esperá los minutos que indica o reiniciá el backend (el contador se guarda en memoria).
