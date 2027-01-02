# MEGA GYM – Sistema de gestión de socios y cuotas

> Documento de contexto para el agente de IA del proyecto. Leelo completo antes de escribir código.
> Autor: Kevin Arce · Versión 1.0 · Diciembre 2026

---

## 1. Contexto y rol del agente

- **Desarrollador:** Kevin Arce, Técnico Universitario en Informática (UNGS). Experiencia en React, TypeScript, NestJS, Node.js, Prisma, PostgreSQL, Python, Docker y GitHub Actions.
- **Arranca desde cero con Spring Boot.** Uno de los objetivos del proyecto es aprenderlo bien. Por eso:
  - Explicá cada concepto nuevo de Spring cuando aparezca por primera vez (anotaciones, inyección de dependencias, JPA, Security, etc.). Cuando sirva, compará con su equivalente en NestJS, que Kevin ya conoce.
  - Avanzá **por etapas** (sección 11). No generes todo el proyecto de una vez.
  - Antes de cada etapa, explicá qué se va a hacer y por qué. Al terminar, indicá cómo probarlo.
- **Entorno:** Windows 11, VS Code. Los comandos tienen que funcionar en PowerShell (o indicar la alternativa).
- **Idioma:** código, nombres de clases, tablas y endpoints en **inglés**. Textos de la interfaz y mensajes al usuario en **español (Argentina)**.

## 2. El problema

MEGA GYM es un gimnasio con **más de 200 socios**. Hoy el dueño registra todo **a mano en un libro**: mes, nombre y apellido, monto y medio de pago. Las cuentas también se hacen en papel.

Problemas concretos:
- No sabe cuándo le vence la cuota a cada socio.
- Se olvida nombres y tiene que preguntar "¿cuándo pagaste? ¿cuánto te falta?".
- No tiene una forma fácil de avisar a los socios que deben pagar. **Quiere mandar recordatorios por WhatsApp.**
- No sabe con facilidad cuánto recaudó en el mes.

## 3. Objetivo

Una **aplicación web responsive e instalable en el celular (PWA)** que use el dueño y, con permisos limitados, sus empleados (sección 5.9). Tiene que permitirle:
1. Registrar socios y buscarlos rápido.
2. Registrar pagos y que el sistema calcule solo los vencimientos y las deudas.
3. Ver de un vistazo quién está al día, por vencer, vencido o con deuda.
4. Enviar recordatorios por WhatsApp con un toque.
5. Ver la caja del mes y reportes simples.

**¿Por qué web/PWA y no app nativa?** Un solo código sirve para celular y computadora, no hace falta publicarla en Play Store ni App Store, se actualiza al instante y es más barata de mantener. Se instala en el celular como una app ("Agregar a pantalla de inicio").

## 4. Alcance

### Primera versión (MVP)
- Login de un único usuario administrador (el dueño).
- Alta, edición, baja y búsqueda de socios.
- Registro de pagos (completos, parciales y adelantados) con cálculo automático de vencimiento y saldo.
- Panel principal con estados de los socios.
- Recordatorios por WhatsApp con enlace `wa.me` (el dueño toca "Enviar").
- Configuración de precios.
- Reportes: caja mensual, pagos pendientes, altas y bajas.
- Diseño con la identidad de MEGA GYM.

### Mejoras planificadas (después de la Etapa 5)
- **Login con Google (lista blanca por email):** el usuario toca "Iniciar sesión con Google". El frontend obtiene un *ID token* de Google (Google Identity Services) y lo manda a `POST /api/auth/google`. El backend verifica el token (firma con las claves públicas de Google, `aud` = nuestro Client ID, emisor de Google, `email_verified`) y busca el email en `users`:
  - Si existe y está activo, entra con **su rol** (`ADMIN`; a futuro `EMPLOYEE`) y recibe el **mismo JWT propio** que el login con contraseña.
  - Si no existe, responde 403 ("Tu cuenta de Google no está habilitada en MEGA GYM"). Tener cuenta de Google no alcanza: hay que estar registrado, o llegar con una invitación de César (sección 5.9).
  - El login con usuario y contraseña **se mantiene como respaldo** (si el dueño pierde acceso a Google, o para desarrollo).
  - Requiere un OAuth Client ID en Google Cloud Console (gratis), con los orígenes `http://localhost:5173` y el dominio del frontend en Render.
  - Se hace en una rama propia (`feature/login-google`) cuando exista la pantalla de login del frontend.
- **Empleados con permisos limitados:** César los invita con un QR y entran con Google. Diseño en la sección 5.9. Necesita antes el login con Google.

### Fuera de la primera versión (a futuro)
- Envío **automático** de recordatorios con la API oficial de WhatsApp Business (Meta Cloud API) y tareas programadas (`@Scheduled`).
- Registro de asistencia.
- Portal para que los socios vean su vencimiento.
- Dominio propio.

## 5. Reglas de negocio

### 5.1 Socios
- **Obligatorios:** nombre, apellido, DNI (número), teléfono (WhatsApp). El DNI identifica al socio: evita registrar dos veces a alguien que dicta su nombre de otra forma.
- **Opcionales:** foto de perfil, fecha de nacimiento, email, notas.
- Se puede registrar un socio con solo los datos obligatorios y **completar el resto otro día**. Los socios cargados sin DNI antes de que fuera obligatorio figuran como "Registro incompleto" hasta que se les agregue; se pueden editar igual, pero un DNI ya cargado no se puede borrar.
- **Fecha de alta:** se guarda automáticamente (editable).
- **Foto tipo carnet (cara del socio):** es clave para el dueño, que reconoce a la gente por la cara y no por el nombre. Se saca **en el momento con la cámara del celular**, en el paso que sigue a los datos. El dueño la pide **siempre**, como algo normal del alta, pero es **opcional para el socio**: si no quiere, se anota "El socio no quiso foto" y se inscribe igual. No ponerla como requisito: el permiso tiene que ser libre (Ley 25.326, art. 5) y el DNI ya alcanza para identificarlo. Para guardarla, el socio tiene que haber aceptado (ver "Consentimiento" en la sección 10). En la lista de socios, en el panel y en "Registrar pago", la foto se muestra **grande y visible** junto al nombre.
- **No se guarda foto del DNI** (ver sección 10, datos personales). Solo el número.
- El DNI es único. En la base la columna sigue aceptando vacío por los socios viejos.
- **Teléfono:** se guarda normalizado en formato internacional para WhatsApp (`549` + código de área sin 0 + número sin 15). Ejemplo: `11 3060-1712` → `5491130601712`. El formulario acepta el formato local y lo convierte.
- **Baja:** borrado lógico (`active = false`). Nunca se borran los pagos.
- **Reactivación:** si un socio dado de baja vuelve, se lo reactiva y conserva sus datos y su historial de pagos. Al intentar registrarlo de nuevo con el mismo DNI, el sistema avisa que está dado de baja y ofrece **"Reactivar"**.

### 5.2 Precios
- **No hay planes.** Se paga el **mes completo**.
- **El precio depende del medio de pago** (valores de diciembre 2026):
  - Efectivo: **$55.000**
  - Transferencia: **$60.000**
  - Mercado Pago: **$60.000** (confirmado por el dueño)
  - En pantallas y reportes van siempre en este orden, del más usado al menos usado: efectivo, Mercado Pago, transferencia.
- Los precios se editan desde **Configuración** y se guarda el historial de cambios.
- Cada cuota guarda el **monto real** del momento. Si después suben los precios, las cuotas viejas no cambian.
- No hay descuentos, recargos ni matrícula.

### 5.3 Cuotas, pagos y vencimientos
- **Cuota:** representa un período de un mes de un socio.
- **Pago:** un movimiento de dinero que se aplica a una cuota. Una cuota puede tener uno o varios pagos (pagos parciales).
- **Vencimiento:** la cuota arranca el día que se paga y vence **el mismo día del mes siguiente**.
  - Ejemplo: pagó el 15/03 → vence el 15/04.
  - Si ese día no existe en el mes siguiente, vence el **último día del mes**. Ejemplo: pagó el 31/01 → vence el 28/02 (o el 29 en año bisiesto). Usar `LocalDate.plusMonths(1)`, que ya hace esto.
- **Socio que paga atrasado:** la nueva cuota arranca desde **la fecha del pago**, no desde el vencimiento anterior: así no paga días en los que no estuvo habilitado. Es configurable (`megagym.billing.late-fee-start`).
- **Socio que paga antes de vencer:** la nueva cuota arranca desde **el vencimiento de la cuota actual**, para que no pierda días.
- **Pago adelantado:** se pueden pagar N meses juntos. Se generan N cuotas consecutivas.
- **Pago parcial:** se registra la cuota con su monto total y el pago con lo que entregó. La cuota queda en estado `PARTIAL` y el sistema muestra **el saldo pendiente**. Los pagos siguientes se aplican a esa cuota hasta completarla. La cuota parcial **igual habilita al socio** hasta su vencimiento, pero figura **con deuda**.
- **Medio de pago:** efectivo, transferencia o Mercado Pago. El monto sugerido se completa solo según el medio y el precio vigente, y se puede editar.
- Se puede **anular** un pago cargado por error (con motivo), no borrarlo.

### 5.4 Estados del socio (se calculan, no se guardan)
| Estado | Condición | Color |
|---|---|---|
| **Al día** | Tiene cuota vigente y vence en más de 3 días | Verde |
| **Por vencer** | La cuota vigente vence en 3 días o menos | Naranja |
| **Vencido** | La última cuota venció hace hasta 2 meses | Rojo |
| **Inactivo** | Más de 2 meses sin cuota vigente | Gris |
| **Con deuda** | Etiqueta extra si alguna cuota tiene saldo pendiente | Badge |

Los umbrales (3 días, 2 meses) son configurables, pero los cambia Kevin (ver Configuración, sección 9).

### 5.5 Recordatorios por WhatsApp (MVP)
- Se envían desde el **número personal del dueño**.
- En el panel y en la ficha del socio hay un botón **"Enviar recordatorio"**. Abre `https://wa.me/<telefono>?text=<mensaje codificado>` y WhatsApp se abre con el mensaje listo. El dueño toca "Enviar".
- **Cuándo se sugiere enviar:** 3 días antes del vencimiento, el día del vencimiento y 3 días después si no pagó. El panel tiene una sección "Recordatorios para hoy" con esos socios.
- **Plantillas editables** desde Configuración, con variables `{nombre}`, `{fecha}`, `{gimnasio}`, `{saldo}`:
  - Antes: *"¡Hola {nombre}! Te recordamos que tu cuota de {gimnasio} vence el {fecha}. ¡Te esperamos!"*
  - Día del vencimiento: *"¡Hola {nombre}! Hoy vence tu cuota de {gimnasio}. ¡Te esperamos!"*
  - Vencida: *"¡Hola {nombre}! Tu cuota de {gimnasio} venció el {fecha}. Cuando puedas, acercate a renovarla. ¡Te esperamos!"*
  - Saldo pendiente: *"¡Hola {nombre}! Te recordamos que tenés un saldo pendiente de ${saldo} en {gimnasio}."*
- Al tocar el botón se guarda un **registro del recordatorio** (socio, tipo, fecha y vencimiento que avisa).
- **Una sola vez por cuota:** el anticipado, el del día del vencimiento y el de cuota vencida se envían una vez cada uno. Después se ve "Recordatorio anticipado ya enviado" y no se puede repetir. Cuando el socio paga, cambia el vencimiento y se habilitan otra vez. El de saldo pendiente sí se puede repetir.
- El anticipado se habilita recién 3 días antes (configurable), también en la ficha.
- **"No lo envié"** borra el registro: la app no puede saber si el dueño tocó "Enviar" en WhatsApp.
- Cuando el envío sea automático, saldrían solos el anticipado y el del día. El de cuota vencida seguiría siendo manual.
- El diseño tiene que permitir agregar después el **envío automático** con la Meta Cloud API, sin reescribir la lógica. Usar una interfaz `ReminderSender` con implementación `WhatsAppLinkSender` ahora y `WhatsAppCloudApiSender` a futuro.

### 5.6 Reportes
- **Caja del mes:** total cobrado, desglosado por medio de pago, con selector de mes. Debajo, la lista numerada de **quiénes pagaron** ese mes, como en el libro: una fila por socio (con la suma de sus pagos), en orden de pago, con fecha, medio y monto, y las etiquetas "Nuevo" (alta de ese mes) y "Con deuda" (hoy).
- **Pagos pendientes** (antes "Morosos"): socios vencidos o con deuda, con días de atraso y monto adeudado.
- **Altas y bajas del mes.** Las altas que todavía no pagaron llevan la etiqueta "Sin pagos": por eso puede haber más altas que "nuevos" en la caja.
- (Opcional) Exportar a Excel o CSV.

### 5.7 Pago por día
- Alguien paga **solo por entrenar ese día**. Es poco frecuente: lo principal sigue siendo la cuota mensual.
- **No se pide ni se guarda ningún dato de la persona**, sea socio o no. No cambia estados, vencimientos ni deudas.
- Precio: **$10.000**, igual con cualquier medio de pago (diciembre 2026). Se edita en Configuración, con historial. El monto sugerido se puede cambiar al cobrar.
- Suma a la caja del mes (total y medio de pago) y se ve aparte: "Días sueltos: 4 · $40.000". Ahí se puede anular, con motivo.

### 5.8 Bebidas
- **Lista corta y genérica, sin marcas**, con su precio: Powerade 1,5 L ($3.500), Agua grande ($3.500), Agua chica ($2.000). Se edita en Configuración → Bebidas. Lo que no está en la lista se vende como **"Otra"**, escribiendo el monto.
- El precio es el mismo con cualquier medio de pago (a confirmar). No se piden datos de la persona.
- Cada venta copia el nombre y el monto: cambiar o quitar una bebida de la lista no modifica lo vendido.
- Suma a la caja del mes y se ve aparte, en una línea: "Bebidas: 23 · $68.500". Al tocarla: cuánto de cada una y las ventas, que se pueden anular con motivo.
- **No hay control de stock ni de ganancia**: lo que muestra la caja es lo cobrado.

### 5.9 Empleados
- **Hecho:** rol `EMPLOYEE`, permisos, corte del acceso y quién registró cada cosa, y el alta con QR (Configuración → Empleados). En la demo online no se ofrece.
- César tiene 2 empleados que cobran, y pueden cambiar o ser más. Cada uno usa **su propio celular** y entra **solo con Google**, sin contraseña.
- **Los administra César**, no Kevin: tiene que poder quitar un acceso en el momento. Qué puede hacer cada rol se define en el código, y desde la app no se puede crear otro `ADMIN`.
- **Alta con QR** (Configuración → Empleados):
  1. César toca "Agregar empleado", escribe el nombre y aparece un QR **de un solo uso que vence a los 15 minutos** (misma idea que `consent_links`: se guarda solo el hash y el código va después del `#`).
  2. El empleado lo escanea y entra con Google. Queda **pendiente**: todavía no puede ver nada.
  3. César ve el nombre y el email, y toca **"Aprobar"** o "Rechazar".
- **"Quitar acceso"** corta la sesión en el momento: en cada pedido el backend revisa que el usuario siga activo, sin esperar a que venza el JWT (15 h). El usuario no se borra, para conservar quién registró cada cosa.

| Acción | `EMPLOYEE` | `ADMIN` |
|---|---|---|
| Registrar pagos, días sueltos y bebidas | Sí | Sí |
| Buscar, registrar, editar y reactivar socios; permiso y foto | Sí | Sí |
| Ver los contadores del panel, los precios vigentes y la lista de bebidas | Sí | Sí |
| **Recordatorios por WhatsApp** (verlos y enviarlos) | No | Sí |
| **Anular** pagos, días sueltos y bebidas | No | Sí |
| **Dar de baja** socios | No | Sí |
| Reportes, Configuración (precios, bebidas, plantillas) y empleados | No | Sí |

- **Recordatorios solo para César:** con `wa.me` saldrían del WhatsApp personal del empleado, no del suyo.
- **Anular es solo de César** (él está de acuerdo, igual que con las bajas): si no, alguien podría cobrar en efectivo, anular el pago y quedarse con la plata.
- **Quién registró cada cosa:** cada pago, día suelto, venta de bebida y alta de socio guarda el usuario. César lo ve en la caja y en la ficha ("Cobró: Juan"). Los registros anteriores quedan sin usuario.
- **Los permisos se controlan en el backend** (403), no solo ocultando botones. Regla segura: lo que no esté habilitado expresamente para `EMPLOYEE` es solo de `ADMIN`. Un endpoint nuevo para empleados se habilita en `SecurityConfig` y se suma a la lista de `RolePermissionsTest`. En el frontend, `useIsAdmin()` y `AdminRoute`.

## 6. Arquitectura y tecnologías

**Monorepo:**
```
mega-gym/
├── backend/      → Java 21 + Spring Boot 4
├── frontend/     → React + TypeScript + Vite (PWA)
├── docker-compose.yml   → PostgreSQL local
├── .github/workflows/   → CI
└── CLAUDE.md
```

### Backend
- **Java 21**, **Spring Boot 4.x** (4.2; Initializr ya no ofrece 3.x), **Maven**.
- Dependencias: Spring Web, Spring Data JPA, Validation, Spring Security (JWT), PostgreSQL Driver, **Flyway** (migraciones), springdoc-openapi (**Swagger**), Lombok (opcional).
- Arquitectura por capas: `controller` → `service` → `repository`, con DTOs. No exponer entidades JPA en la API.
- Manejo global de errores con `@RestControllerAdvice` y respuestas claras en español.
- Fechas con `LocalDate`. Zona horaria `America/Argentina/Buenos_Aires`.
- Montos con `BigDecimal` (nunca `double`).

### Frontend
- **React + TypeScript + Vite**, React Router, TanStack Query para llamadas a la API, React Hook Form + Zod para formularios.
- Estilos con **Tailwind CSS**.
- **PWA** con `vite-plugin-pwa`: instalable en el celular, ícono con el logo de MEGA GYM.
- **Mobile first**: pensado para usarse con una mano desde el mostrador.

### Base de datos e infraestructura
- **PostgreSQL**. Local con Docker Compose; en producción **Neon** (plan gratis). Se eligió Neon porque es PostgreSQL serverless, se apaga solo cuando no se usa y se reactiva automáticamente con la primera consulta (no hay que reactivarlo a mano). Spring Boot se conecta con la cadena de conexión JDBC que da Neon (con `sslmode=require`), por variables de entorno.
  - Usar la **conexión con pooling** de Neon para la app y la **conexión directa** para Flyway (migraciones).
  - Configurar HikariCP con pocas conexiones (por ejemplo `maximum-pool-size: 5`) y tolerancia al "arranque en frío" de Neon (primer request después de inactividad puede tardar unos segundos).
- **Backend:** Render (Docker), plan gratis al principio.
- **Frontend:** Render, como sitio estático (gratis, no se duerme). La demo online queda en Vercel, porque su plan gratis es solo para uso personal o no comercial.
- **Fotos de los socios: se guardan en la misma base de Neon**, no en un servicio externo ni en el disco del servidor (en Render se borra).
  - Tabla separada `member_photos` con la imagen en una columna `bytea`, para no cargar la foto cada vez que se consulta un socio.
  - Antes de subirla, el **frontend la recorta a cuadrado y la comprime** (por ejemplo 400×400 px, JPEG/WebP, ~50 KB). Con más de 200 socios son unos 10–15 MB en total, muy por debajo del límite del plan gratis.
  - El backend valida tipo (JPEG/PNG/WebP) y tamaño máximo (por ejemplo 300 KB).
  - Se sirven **solo a través del backend con login** (`GET /api/members/{id}/photo`), así son privadas por defecto. El frontend las cachea.
  - Ventaja: un solo servicio, privadas sin configuración extra, y entran en el backup de `pg_dump`.
- **Copias de seguridad:** `pg_dump` automático **una vez por semana** con GitHub Actions, guardado en un lugar privado.
- **CI:** GitHub Actions que compile y corra los tests del backend y del frontend en cada push.

## 7. Modelo de datos (inicial)

- **members**: `id`, `first_name`, `last_name`, `phone`, `dni` (nullable, unique), `has_photo`, `birth_date`, `email`, `notes`, `joined_at`, `active`, `created_at`, `updated_at`.
- **member_deactivations** (bajas): `id`, `member_id`, `deactivated_on`, `reactivated_on` (null = sigue dado de baja). Historial para el reporte de altas y bajas.
- **member_photos**: `member_id` (PK y FK a members), `content` (`bytea`), `content_type`, `size_bytes`, `updated_at`.
- **photo_consents** (decisiones sobre la foto; solo se agregan): `id`, `member_id`, `accepted`, `decided_on`, `method` (`PAPER` | `DIGITAL`), `notice_version`, `notice_text` (si fue digital), `guardian_name`, `guardian_dni`, `created_at`.
- **consent_links** (enlace temporal del QR): `id`, `member_id`, `token_hash` (nunca el código en claro), `minor`, `expires_at` (15 min), `failed_attempts` (máx. 5), `used_at`.
- **fees** (cuotas): `id`, `member_id`, `period_start`, `period_end`, `amount_due`, `payment_method` (con el que se fijó el precio), `status` (`PAID` | `PARTIAL`), `created_at`.
- **payments**: `id`, `fee_id`, `paid_at`, `amount`, `payment_method` (`CASH` | `TRANSFER` | `MERCADO_PAGO`), `voided` (boolean), `void_reason`, `created_at`.
- **prices**: `id`, `payment_method`, `amount`, `valid_from` (historial; el vigente es el más reciente).
- **day_passes** (pagos por día, sin socio): `id`, `paid_at`, `amount`, `payment_method`, `voided`, `void_reason`, `created_at`.
- **day_pass_prices**: `id`, `amount`, `valid_from` (historial; no depende del medio de pago).
- **drinks** (lista de bebidas): `id`, `name` (único sin distinguir mayúsculas), `price`, `created_at`.
- **drink_sales**: `id`, `sold_at`, `drink_name` (copia; "Otra" si no es de la lista), `quantity`, `amount` (total), `payment_method`, `voided`, `void_reason`, `created_at`.
- **reminder_logs**: `id`, `member_id`, `type` (`BEFORE` | `DUE` | `OVERDUE` | `BALANCE`), `sent_at`, `due_date` (el vencimiento que avisó; null en los de saldo).
- **settings** (una sola fila): nombre del gimnasio, umbrales (días "por vencer", meses para "inactivo", y desde y hasta cuándo se sugiere cada recordatorio) y plantillas de mensajes.
- **users**: `id`, `username`, `password_hash` (BCrypt), `role`, `active` . Un solo admin, creado al iniciar desde variables de entorno.
  - Con el login con Google se agrega `email` (único, en minúsculas) y, opcionalmente, `google_sub` (el id fijo de la cuenta de Google). El email del admin vendría de `ADMIN_EMAIL`.
  - Con los empleados (sección 5.9): rol `EMPLOYEE`. El `username` de un empleado es su email y `password_hash` es null (entra solo con Google). `display_name` es lo que se muestra; el del dueño sale de `ADMIN_NAME`. `pending` = usó la invitación y falta aprobarlo.
- **employee_invitations** (QR de alta): `id`, `employee_name`, `token_hash`, `expires_at` (15 min), `used_at`.
- **Autoría:** `created_by` (FK a users, null en lo anterior) en `payments`, `day_passes`, `drink_sales` y `members`. Lo completa Spring Data (`Authored`), nunca a mano.

## 8. API REST (inicial)

- `POST /api/auth/login` · `GET /api/auth/me` · `PUT /api/auth/password` · `POST /api/auth/google`
- (solo `ADMIN`) `GET /api/employees` · `POST /api/employees/invitations` (código del QR) · `POST /api/employees/{id}/approve` · `DELETE /api/employees/{id}` (rechazar o quitar acceso). **Sin login:** `GET/POST /api/public/invitations/{token}` (el empleado abre el QR y acepta con Google).
- `GET /api/members?search=&status=&incomplete=` · `POST /api/members` · `GET /api/members/{id}` · `PUT /api/members/{id}` · `DELETE /api/members/{id}` (baja lógica) · `POST /api/members/{id}/reactivate` · `PUT /api/members/{id}/photo` (multipart) · `GET /api/members/{id}/photo` · `DELETE /api/members/{id}/photo` · `GET/POST /api/members/{id}/photo-consents` · `POST /api/members/{id}/consent-links` (código del QR)
- `GET /api/photo-notice` (aviso vigente)
- **Sin login:** `GET/POST /api/public/consents/{token}` (el socio lee el aviso y responde desde su teléfono)
- `GET /api/members/{id}/fees` · `POST /api/members/{id}/fees` (nueva cuota con su primer pago; admite `months` para adelantados) · `GET /api/members/{id}/fees/preview?paymentMethod=&months=&paidAt=` (calcula fechas y total sin registrar)
- `POST /api/fees/{id}/payments` (pago a una cuota parcial) · `POST /api/payments/{id}/void`
- `POST /api/day-passes` · `POST /api/day-passes/{id}/void` · `GET /api/day-passes/price` (vigente) · `GET/POST /api/day-passes/prices` (historial)
- `GET/POST /api/drinks` · `PUT/DELETE /api/drinks/{id}` · `POST /api/drink-sales` · `POST /api/drink-sales/{id}/void`
- `GET /api/dashboard` (contadores por estado + recordatorios del día)
- `GET /api/reminders/today` · `GET /api/members/{id}/reminders` (los disponibles para un socio) · `POST /api/reminders` (registrar envío y devolver el link `wa.me`) · `DELETE /api/members/{id}/reminders/{type}` ("No lo envié")
- `GET /api/reports/cash?month=YYYY-MM` · `GET /api/reports/debtors` · `GET /api/reports/members-movement?month=`
- `GET/PUT /api/settings` · `GET/POST /api/prices`
si crees que falta alguno, cualquier sugerencia es bienvenida.

Documentar todo en Swagger (`/swagger-ui.html`).

## 9. Pantallas

1. **Login.**
2. **Inicio (panel):** contadores (al día, por vencer, vencidos, con deuda), lista **"Recordatorios para hoy"** con botón de WhatsApp en cada socio, y botón grande **"Registrar pago"**. Debajo, dos enlaces chicos en el mismo renglón: **"Día suelto"** (`/pagos/dia`) y **"Bebida"** (`/pagos/bebida`).
3. **Socios:** buscador por nombre, apellido o DNI (búsqueda instantánea), filtros por estado y "registro incompleto", lista con foto, nombre, estado (color) y vencimiento.
4. **Ficha del socio:** datos, estado, vencimiento, saldo, historial de cuotas y pagos, botones "Registrar pago", "Enviar recordatorio" y "Editar".
5. **Nuevo/editar socio:** formulario con obligatorios arriba y opcionales en un bloque "Más datos" que se puede completar después. El alta sigue con **Foto del socio** (permiso con el QR, con la hoja firmada o "no quiso foto"; después la cámara) y termina en el pago. A esa pantalla también se llega desde la ficha.
   - **`/permiso`** (sin login): lo que abre el socio con el QR. El código va después del `#` para que no quede en los registros del servidor.
6. **Registrar pago:** elegir socio (buscador; si no aparece, "Registrar socio nuevo" lleva al alta con lo buscado ya completado y vuelve al pago), medio de pago (completa el monto sugerido), cantidad de meses, monto entregado (si es menor, avisa que queda saldo) y confirmación con la nueva fecha de vencimiento.
7. **Reportes:** caja del mes, pagos pendientes, altas y bajas.
8. **Configuración:** precios (de la cuota y por día), bebidas y plantillas de WhatsApp. Los umbrales y el cambio de contraseña no tienen botón, para que el dueño no los toque: los cambia Kevin en `/configuracion?ver=dias` y `/configuracion?ver=clave`.

9. **Empleados** (Configuración → Empleados): lista, "Agregar empleado" con el QR, pendientes de aprobar y "Quitar acceso". El empleado ve solo Inicio (sin recordatorios), Socios y los cobros.
   - **`/empleado`** (sin login): lo que abre el empleado con el QR, con el código después del `#`. Elige su cuenta de Google y espera la aprobación.

### Identidad visual
- Nombre: **MEGA GYM**. Logo: Kevin lo agrega en `frontend/public/`.
- Colores: **negro** (principal, fondos y barras), **naranja** (acentos, botones y destacados), **blanco** (texto sobre negro y fondos de tarjetas).
- Los colores de estado (verde, naranja, rojo, gris) tienen que distinguirse bien del naranja de marca. Para "por vencer" usar ámbar o amarillo.

## 10. Seguridad y datos personales

- El sistema guarda datos personales de los socios (nombre, teléfono, DNI, foto). En Argentina rige la **Ley 25.326 de Protección de Datos Personales**:
  - Guardar solo los datos necesarios. Por eso **no se guarda la foto del DNI**: el número alcanza para identificar al socio, y la imagen del documento es un dato innecesario y riesgoso si se filtra.
  - Avisar al socio para qué se usan sus datos (por ejemplo, un cartel o una línea en el formulario) y obtener su consentimiento.
  - **Fotos de los socios:** se guardan en la base (Neon) y se sirven **solo a través del backend autenticado**, nunca con URLs públicas. Comprimidas y en tamaño chico. Solo se usan para que el dueño identifique al socio: **no** usar reconocimiento facial ni compartirlas. Cuando un socio se da de baja o lo pide, se debe poder **borrar su foto**.
  - **Consentimiento para la foto** (Ley 25.326, art. 5; Código Civil y Comercial, art. 53): el socio acepta desde su teléfono con un QR, o firmando una hoja. Por un menor de 18 acepta un adulto, con su nombre y DNI. Cada decisión se guarda en `photo_consents` con fecha, medio y versión del aviso, y **nunca se modifica ni se borra**: vale la última. Si retira el permiso, la foto se borra.
  - Si cambia el texto del aviso (`photo-notice/v1.txt`), crear un archivo nuevo y subir `PhotoConsent.NOTICE_VERSION`: lo ya aceptado queda con su versión. (Mientras ningún socio real haya aceptado, se corrige la v1.)
  - El aviso termina con el texto obligatorio de la Resolución AAIP 14/2018, art. 3: no resumirlo ni cambiarlo.
  - No anotar datos de salud (lesiones, enfermedades) en las notas: son datos sensibles.
  - **Empleados:** ven DNI, teléfonos y fotos, así que se comprometen por escrito a no compartirlos. El aviso de la foto ya lo contempla: "Solo accede el personal autorizado del gimnasio, con su cuenta".
  - La base la inscribe el dueño en el registro de la AAIP (gratis, una sola vez).
  - Proteger el acceso: login obligatorio, contraseña con BCrypt, JWT con expiración, HTTPS en producción.
- Secretos (contraseña de la base, clave JWT, credenciales de almacenamiento) **solo en variables de entorno**. Nunca en el repositorio. Incluir `.env.example`.
- CORS restringido al dominio del frontend.

## 11. Etapas de desarrollo

1. **Setup:** monorepo, Spring Boot inicial (Spring Initializr), Docker Compose con PostgreSQL, Flyway, endpoint de prueba, Vite + React + Tailwind. *Explicar la estructura de un proyecto Spring Boot.*
2. **Socios (backend):** entidad, repositorio, servicio, controlador, DTOs, validaciones, manejo de errores, Swagger. Tests del servicio. *Explicar JPA y la inyección de dependencias comparando con NestJS y Prisma.*
3. **Cuotas y pagos (backend):** precios, cálculo de vencimientos, pagos parciales y adelantados, estados. **Tests unitarios fuertes** (JUnit 5 + Mockito) para todos los casos de fechas y saldos.
4. **Seguridad:** Spring Security + JWT, usuario admin desde variables de entorno.
5. **Frontend base:** login, layout mobile con la identidad de MEGA GYM, socios (lista, búsqueda, ficha, formulario).
   - 5.1 ✔ **Login con Google** (rama aparte, ver "Mejoras planificadas" en la sección 4). Antes, confirmar con el dueño qué cuenta de Google usaría.
   - 5.2 ✔ **Roles y autoría** (`feature/roles-empleados`): rol `EMPLOYEE`, permisos por endpoint, corte inmediato del acceso y quién registró cada cosa (sección 5.9).
   - 5.3 ✔ **Invitación por QR** (`feature/invitar-empleados`): pantalla de empleados, QR y aprobación.
6. **Frontend pagos:** registrar pago, historial y estados con colores.
   - 6.1 **Reactivar socios** (se hace primero; backend y frontend): endpoint de reactivación y botón "Reactivar" cuando el DNI es de un socio dado de baja (ver sección 5.1).
   - Después de un alta o una reactivación, llevar directo a "Registrar pago".
7. **Panel y recordatorios:** dashboard, "Recordatorios para hoy", links de WhatsApp y registro de envíos.
8. **Reportes y configuración.**
9. **Fotos:** tomar la foto con la cámara del celular, recortar y comprimir en el frontend, guardar en la tabla `member_photos` de Neon y servirla por el backend autenticado.
10. **PWA y deploy:** manifest, íconos, instalación en el celular; deploy del backend en Render, base en **Neon** y frontend en Render (la demo, en Vercel); CI con GitHub Actions; backup semanal con `pg_dump` desde Neon.
11. **Prueba con el dueño:** cargar algunos socios reales, ajustar lo que pida.
12. **(Futuro)** recordatorios automáticos con la API oficial de WhatsApp.

## 12. Convenciones

- Commits chicos y descriptivos en español (por ejemplo: `feat: alta de socios`, `fix: vencimiento a fin de mes`).
- **Estrategia de desarrollo**: Simulación de entorno laboral profesional utilizando **GitFlow** (`develop`, `feature/*`).
- Una rama por etapa y merge a `main` cuando funcione.
- Cada etapa termina con: código funcionando, tests pasando e instrucciones para probarlo.
- README con cómo levantar el proyecto en Windows.

## 13. Pendientes de confirmar con el dueño

Ya resueltos: Mercado Pago cuesta lo mismo que la transferencia, la cuota de quien paga atrasado arranca el día del pago, y **no** se cargan los pagos del libro anteriores a diciembre de 2026.

- **Cuándo un socio pasa a "Inactivo":** ¿a los 2 meses sin pagar o antes? (sección 5.4). Hoy: 2 meses (se cambia en `/configuracion?ver=dias`). El aviso de cuota vencida se deja de sugerir a los 10 días.
- **Bebidas:** ¿anotaría cada venta? ¿Valen lo mismo con cualquier medio de pago? ¿Vende algo más (barritas, proteína)? Si es así, conviene pasar a "Productos" (sección 5.8).
- **Login con Google:** confirmar con qué cuenta va a entrar César (vuelve de vacaciones el 8/01/2027). El email va solo en `ADMIN_EMAIL`, nunca en el repositorio. Mientras tanto, en desarrollo se usa la cuenta de Kevin.
- **Empleados:** ¿tienen cuenta de Google? (sección 5.9).
- **Usuario y contraseña de respaldo:** qué usuario quiere (hoy `ADMIN_USERNAME`).

## Reglas de Desarrollo
- **Iteraciones GitFlow**: No modificar todo el proyecto de golpe. Avanzar por módulos/features aisladas según la rama de Git activa.
- **Idioma**: Responder y comentar en español.
- **Documentación siempre al día**: todo cambio actualiza, en el mismo commit, los documentos que afecta: los diagramas de `docs/arquitectura/`, el `README.md` y este archivo. Guía: migración → `03-entidad-relacion.md`; permiso o función nueva → `02-casos-de-uso.md`; servicio, módulo o clase → `04-componentes-y-clases.md`; flujo → `05-secuencia.md`; estado → `06-estados.md`; infraestructura → `01-contexto-y-contenedores.md` y `07-despliegue.md`; CI o backup → `08-ci-cd.md`; pantalla o ruta → `09-navegacion.md`. Al terminar, decir qué documentos se actualizaron, o que ninguno lo necesitaba.
- **Commits en español**: Todos los mensajes y descripciones de commits deben redactarse en español.
- **Gestión de Git/GitFlow manual**: No ejecutar `git push`, `git merge` ni cerrar ramas (`git flow ... finish`) por consola. La gestión de ramas, la subida al remoto y los merges los realiza el usuario manualmente con **GitKraken**. Claude solo puede hacer commits locales en la rama activa cuando se le pida.
- Al realizar commits locales, utilizá siempre la identidad de Git configurada en el sistema (mi usuario e email) para que los commits figuren a mi nombre. No agregar líneas `Co-Authored-By` ni ninguna atribución a Claude en commits o PRs.


