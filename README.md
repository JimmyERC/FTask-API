# FTask API

[![CI](https://github.com/JimmyERC/FTask-API/actions/workflows/ci.yml/badge.svg?branch=development)](https://github.com/JimmyERC/FTask-API/actions/workflows/ci.yml)

API REST con **Spring Boot** para organizar proyectos y tareas con la **técnica Pomodoro** integrada. Lleva la cuenta real de los Pomodoros de cada tarea, calcula métricas de productividad en la zona horaria del usuario y estima a qué hora terminarás lo que tienes pendiente.

FTask nació como una herramienta personal: la uso para mi propio trabajo y estudio. También es un proyecto de portafolio, construido con prácticas de un equipo real: Clean Architecture, tests de integración contra PostgreSQL real, CI/CD y despliegue en contenedores. El frontend en Angular está en [FTask-Web](https://github.com/JimmyERC/FTask-Web) y se puede ver en <https://ftask-web.onrender.com>.

---

## Índice

- [Puntos destacados](#puntos-destacados)
- [Funcionalidades](#funcionalidades)
- [Endpoints](#endpoints)
- [Modelo de dominio](#modelo-de-dominio)
- [Arquitectura](#arquitectura)
- [Tecnologías](#tecnologías)
- [Instalación](#instalación)
- [Calidad y CI/CD](#calidad-y-cicd)
- [Despliegue](#despliegue)
- [Roadmap](#roadmap)

---

## Puntos destacados

- **Clean Architecture por funcionalidad:** el dominio no conoce Spring ni JPA, los casos de uso dependen de puertos, y los módulos se comunican con eventos para no crear dependencias circulares.
- **Autenticación completa y sin estado:** registro con verificación de correo, login con contraseña **o** con código OTP, access token JWT de 1 h y refresh token de 30 días que se rota en cada uso (si se reutiliza uno revocado, se cierran todas las sesiones).
- **Reglas de negocio con memoria:** al reabrir un proyecto completado, cada tarea vuelve exactamente al estado que tenía antes.
- **Métricas en la zona horaria del usuario:** "hoy" y "esta semana" significan lo mismo para quien vive en El Salvador que para quien vive en Tokio, cambios de horario incluidos.
- **Errores homogéneos** con [RFC 9457 Problem Details](https://www.rfc-editor.org/rfc/rfc9457) en toda la API.
- **Tests contra PostgreSQL real** con Testcontainers (más de 190 tests), ejecutados en cada Pull Request.
- **Entrega continua:** cada merge en `main` se despliega solo en Northflank. Además se prueba, se publica como imagen Docker en GHCR y actualiza un servicio de respaldo en Render.

---

## Funcionalidades

### Cuenta y autenticación
- Registro libre con verificación de correo mediante un código de 6 dígitos.
- Inicio de sesión con **contraseña** o con **código OTP** enviado al correo.
- Códigos de un solo uso: se guardan cifrados (BCrypt), caducan a los 10 min, admiten 5 intentos y se pueden reenviar como máximo una vez por minuto.
- Contraseñas de 8 a 72 caracteres, guardadas con BCrypt.
- Perfil editable: nombre de usuario, zona horaria y foto de perfil (jpg, png o webp, hasta 2 MB, guardada en Supabase Storage).
- Cambio de contraseña: cierra todas las sesiones abiertas.
- **Zona horaria** (IANA, p. ej. `America/El_Salvador`): el frontend la envía al registrarse; si no llega, se usa `America/El_Salvador`.

### Proyectos
- Estados `PENDING`, `IN_PROGRESS` y `COMPLETED`. Un proyecto nuevo empieza en `PENDING`.
- Pasa a `IN_PROGRESS` en cuanto una de sus tareas pasa a `IN_PROGRESS`.
- **Completar** un proyecto (a mano) completa también todas sus tareas, que conservan sus Pomodoros.
- **Reabrir** un proyecto lo deja en `IN_PROGRESS` si alguna tarea tiene Pomodoros, o en `PENDING` si no. Sus tareas vuelven a como estaban:
  - las que completó el proyecto recuperan su estado anterior (una `PENDING` que recibió Pomodoros mientras tanto vuelve como `IN_PROGRESS`);
  - las que ya estaban completadas antes siguen completadas.
- Su estimación es la **suma de los Pomodoros de sus tareas**; no tiene una propia.
- Eliminación lógica: un proyecto eliminado oculta sus tareas, pero sus sesiones Pomodoro se conservan para las métricas. No hay papelera ni restauración.

### Tareas
- Pertenecen a un proyecto o a ninguno. Tienen Pomodoros **estimados** (1 a 100) y **completados**, que pueden superar la estimación.
- Pasan a `IN_PROGRESS` con su primera sesión Pomodoro.
- Se pueden completar a mano en cualquier momento, aunque no hayan llegado a su estimación.
- Al **reabrirlas** vuelven a `IN_PROGRESS` si tienen Pomodoros (y eso reabre su proyecto) o a `PENDING` si no.
- El usuario elige su orden dentro del proyecto, o entre las que no tienen proyecto. Una tarea nueva va al final.
- Crear o reabrir una tarea en un proyecto completado reabre el proyecto.
- Las completadas se pueden **limpiar** de una vez: salen de la lista, pero siguen contando en las métricas y en los Pomodoros de su proyecto.
- Eliminación lógica.

### Plantillas de tareas
- Guardan las tareas que se repiten (nombre, descripción y estimación, en orden) para añadirlas de una vez.
- Se usan dentro de un proyecto, y sus tareas quedan en él, o sin proyecto. Van al final, y se puede usar la misma plantilla las veces que haga falta.
- Las tareas creadas son independientes: cambiar o borrar la plantilla no las toca.

### Tareas de la semana
- Una lista sencilla para la semana, sin Pomodoros ni proyecto: título, fecha opcional y si está marcada.
- Se clasifican en **general** (sin clasificar), **esencial** y **no esencial**, en el orden que elija el usuario.
- La semana acaba el **domingo a medianoche**, en la zona horaria del usuario: lo marcado sale de la lista y lo no marcado sigue para la siguiente.
- Se puede consultar la **semana anterior** tal y como acabó. Lo marcado se borra una semana después.

### Listas del año
- "X cosas que quiero hacer en X año": una lista por año, con el total y el progreso calculados a partir de sus elementos.
- Se organizan en secciones con nombre e icono, y un nivel de subsecciones.
- Cada elemento tiene título, fecha opcional y marca. El orden de secciones y elementos lo elige el usuario.
- Al acabar el 31 de diciembre, en la zona horaria del usuario, la lista **se cierra como histórico**: se puede consultar, pero ya no cambia, aunque después se reabran los proyectos o tareas enlazados.
- Los elementos **repetitivos** (p. ej. los regalos de cumpleaños) pasan solos, con su sección, a la lista del año siguiente al crearla.

### Convertir en tarea o proyecto
- Una tarea de la semana o un elemento del año se puede convertir en **tarea** (con su estimación, en un proyecto existente o sin proyecto) o en **proyecto** (con sus primeras tareas y sus estimaciones).
- El elemento sigue en su lista y se marca o desmarca al completar o reabrir lo que se creó. Si se borra, vuelve a ser un elemento normal.

### Pomodoro
- **El cronómetro vive en el frontend.** La API recibe cada sesión de concentración ya terminada (`startedAt`, `endedAt`, `status`).
- Una sesión `COMPLETED` suma un Pomodoro a la tarea. Una `INTERRUPTED` no lo suma, pero guarda su duración real para las métricas de tiempo.
- También se pueden registrar sesiones en tareas completadas: siguen `COMPLETED` y suman Pomodoros (útil cuando la estimación se quedó corta).
- Si la misma sesión llega dos veces, por un reintento del frontend, se cuenta una sola.
- El **ciclo** hasta el descanso largo lo lleva la API, aparte de las sesiones. Empieza de nuevo al llegar al descanso largo, a mano o tras una inactividad mayor que el doble de ese descanso; nunca por cambiar de día.
- Los descansos no se registran; solo cuentan para la estimación de finalización.
- Configuración por usuario:

| Parámetro | Por defecto | Rango |
|---|---|---|
| Concentración | 25 min | 1–300 min |
| Descanso corto | 5 min | 1–300 min |
| Descanso largo | 15 min | 1–300 min |
| Sesiones antes del descanso largo | 4 | 1–10 |
| `autoCompleteTasks`: completar la tarea al llegar a su estimación | Desactivado | — |
| `autoStartBreaks`: el descanso empieza solo al terminar la concentración | Desactivado | — |
| `autoStartFocus`: la concentración empieza sola al terminar el descanso | Desactivado | — |

> `autoCompleteTasks` lo aplica la API al registrar sesiones. `autoStartBreaks` y `autoStartFocus` los aplica el frontend; la API solo los guarda.

### Métricas
- Por período: **hoy**, **esta semana** (de lunes a domingo), **este mes** y **este año**, calculados en la zona horaria del usuario.
- Pomodoros completados.
- Tiempo de concentración y Pomodoros **por día**, o por mes en la vista del año.
- Tiempo total de concentración, incluidas las sesiones interrumpidas.
- Tareas completadas y proyectos completados en el período (si se reabren, dejan de contar).
- Proyectos en proceso en este momento.

### Estimación de finalización
Fecha y hora en que terminarías tus tareas sin completar si empezaras ahora, encadenando Pomodoros y descansos según tu configuración (sin descanso tras el último). Se puede limitar a un proyecto.

```
n            = Σ max(0, estimatedPomodoros - completedPomodoros) of unfinished tasks
breaks       = max(0, n - 1)
longBreaks   = floor(breaks / longBreakInterval)
shortBreaks  = breaks - longBreaks

totalMinutes = n * focusMinutes + shortBreaks * shortBreakMinutes + longBreaks * longBreakMinutes
finishAt     = now + totalMinutes
```

Ejemplo con la configuración por defecto y 5 Pomodoros pendientes: 5 × 25 + 3 × 5 + 1 × 15 = **155 min**.

---

## Endpoints

Todas las rutas llevan el prefijo `/api/v1`. Salvo las de `/auth`, necesitan el header `Authorization: Bearer <accessToken>`.

El detalle de cada endpoint (bodies, respuestas, errores y casos a validar) está en [docs/API.md](docs/API.md). Con la API en marcha también puedes probarlos desde **Swagger UI**: <http://localhost:8080/swagger-ui.html>.

| Método | Ruta | Descripción |
|---|---|---|
| **Autenticación** (pública) | | |
| `POST` | `/auth/register` | Registrarse; envía un código de verificación |
| `POST` | `/auth/verify-email` | Verificar el correo con el código |
| `POST` | `/auth/verify-email/resend` | Reenviar el código de verificación |
| `POST` | `/auth/login` | Iniciar sesión con contraseña |
| `POST` | `/auth/login/otp/request` | Pedir un código de inicio de sesión |
| `POST` | `/auth/login/otp/verify` | Iniciar sesión con el código |
| `POST` | `/auth/refresh` | Renovar los tokens (rota el refresh token) |
| `POST` | `/auth/logout` | Cerrar la sesión (revoca el refresh token) |
| **Perfil** | | |
| `GET` | `/users/me` | Ver mi perfil |
| `PATCH` | `/users/me` | Cambiar nombre de usuario o zona horaria |
| `PUT` | `/users/me/password` | Cambiar la contraseña |
| `PUT` | `/users/me/profile-picture` | Subir la foto de perfil (`multipart/form-data`) |
| `DELETE` | `/users/me/profile-picture` | Quitar la foto de perfil |
| **Proyectos** | | |
| `POST` | `/projects` | Crear un proyecto |
| `GET` | `/projects?status=` | Listar mis proyectos, con filtro de estado opcional |
| `GET` | `/projects/{id}` | Ver un proyecto |
| `PATCH` | `/projects/{id}` | Editar nombre o descripción |
| `POST` | `/projects/{id}/complete` | Completar el proyecto y sus tareas |
| `POST` | `/projects/{id}/reopen` | Reabrir el proyecto y restaurar sus tareas |
| `DELETE` | `/projects/{id}` | Eliminar el proyecto y ocultar sus tareas |
| **Tareas** | | |
| `POST` | `/projects/{id}/tasks` | Crear una tarea en un proyecto |
| `GET` | `/projects/{id}/tasks?status=` | Listar las tareas de un proyecto |
| `POST` | `/tasks` | Crear una tarea sin proyecto |
| `GET` | `/tasks?status=&withoutProject=&includeCleared=` | Listar todas mis tareas, o solo las que no tienen proyecto |
| `GET` | `/tasks/{id}` | Ver una tarea |
| `PATCH` | `/tasks/{id}` | Editar nombre, descripción o estimación |
| `POST` | `/tasks/{id}/complete` | Completar la tarea |
| `POST` | `/tasks/{id}/reopen` | Reabrir la tarea |
| `DELETE` | `/tasks/{id}` | Eliminar la tarea |
| `POST` | `/projects/{id}/tasks/clear-completed` | Quitar de la lista las tareas completadas de un proyecto |
| `POST` | `/tasks/clear-completed` | Quitar de la lista las completadas sin proyecto |
| **Plantillas de tareas** | | |
| `GET` | `/task-templates` | Listar mis plantillas con sus tareas |
| `POST` | `/task-templates` | Crear una plantilla |
| `PATCH` | `/task-templates/{id}` | Cambiarle el nombre o las tareas |
| `DELETE` | `/task-templates/{id}` | Eliminarla (sus tareas ya creadas siguen) |
| `POST` | `/task-templates/{id}/apply` | Crear sus tareas en un proyecto o sin él |
| **Semana** | | |
| `GET` | `/week/items?week=` | Ver mi semana, o la anterior con `PREVIOUS` |
| `POST` | `/week/items` | Añadir una tarea a la semana |
| `PATCH` | `/week/items/{id}` | Editar, clasificar, ordenar o marcar |
| `DELETE` | `/week/items/{id}` | Borrar una tarea de la semana |
| `POST` | `/week/items/{id}/convert-to-task` | Convertirla en tarea, con o sin proyecto |
| `POST` | `/week/items/{id}/convert-to-project` | Convertirla en proyecto con sus primeras tareas |
| **Listas del año** | | |
| `POST` | `/goal-lists` | Crear la lista de un año |
| `GET` | `/goal-lists` | Ver mis años con su progreso |
| `GET` | `/goal-lists/{year}` | Ver la lista de un año |
| `DELETE` | `/goal-lists/{year}` | Borrar la lista de un año |
| `POST` | `/goal-lists/{year}/sections` | Crear una sección o subsección |
| `PATCH` | `/goal-sections/{id}` | Editar u ordenar una sección |
| `DELETE` | `/goal-sections/{id}` | Borrar una sección y su contenido |
| `POST` | `/goal-sections/{id}/items` | Añadir un elemento |
| `PATCH` | `/goal-items/{id}` | Editar, mover, ordenar o marcar un elemento |
| `DELETE` | `/goal-items/{id}` | Borrar un elemento |
| `POST` | `/goal-items/{id}/convert-to-task` | Convertirlo en tarea, con o sin proyecto |
| `POST` | `/goal-items/{id}/convert-to-project` | Convertirlo en proyecto con sus primeras tareas |
| **Pomodoro** | | |
| `GET` | `/pomodoro/settings` | Ver mi configuración |
| `PATCH` | `/pomodoro/settings` | Cambiar mi configuración (parcial) |
| `GET` | `/pomodoro/cycle` | Qué Pomodoro del ciclo toca y qué descanso le sigue |
| `POST` | `/pomodoro/cycle/completed` | Contar un Pomodoro completado en el ciclo |
| `POST` | `/pomodoro/cycle/reset` | Reiniciar el ciclo |
| `POST` | `/tasks/{id}/sessions` | Registrar una sesión de concentración terminada |
| `GET` | `/tasks/{id}/sessions` | Ver las sesiones de una tarea |
| **Métricas** | | |
| `GET` | `/metrics?period=` | Métricas de `TODAY`, `WEEK`, `MONTH` o `YEAR` |
| `GET` | `/metrics/timeline?period=` | Tiempo de concentración y Pomodoros por día (por mes con `YEAR`) |
| `GET` | `/metrics/estimation?projectId=` | Estimación de finalización (global o de un proyecto) |

Además, `GET /actuator/health` (sin prefijo y público) indica si la API está en marcha.

---

## Modelo de dominio

| Entidad | Atributos principales |
|---|---|
| **User** | email, username, passwordHash, profilePicturePath, emailVerified, timezone, createdAt, updatedAt |
| **Project** | user, name, description, status, createdAt, updatedAt, completedAt, deletedAt |
| **Task** | project (opcional), user, name, description, estimatedPomodoros, completedPomodoros, status, position, statusBeforeProjectCompletion, createdAt, updatedAt, completedAt, clearedAt, deletedAt |
| **TaskTemplate** | user, name, tasks (name, description, estimatedPomodoros), createdAt |
| **WeekItem** | user, title, date, category (`GENERAL`, `ESSENTIAL`, `NOT_ESSENTIAL`), position, createdAt, doneAt, project, task |
| **GoalList** | user, year, createdAt |
| **GoalSection** | list, user, parent, name, icon, position, createdAt |
| **GoalItem** | section, user, title, date, recurring, position, createdAt, doneAt, project, task |
| **PomodoroSession** | user, task, startedAt, endedAt, status (`COMPLETED`, `INTERRUPTED`), createdAt |
| **PomodoroSettings** | user, focusMinutes, shortBreakMinutes, longBreakMinutes, longBreakInterval, autoCompleteTasks, autoStartBreaks, autoStartFocus |
| **PomodoroCycle** | user, completed, lastCompletedAt |
| **OtpCode** | user, codeHash, purpose (`EMAIL_VERIFICATION`, `LOGIN`), expiresAt, attempts, used |
| **RefreshToken** | user, tokenHash, expiresAt, revokedAt |

- `statusBeforeProjectCompletion` guarda el estado de la tarea cuando la completa su proyecto, para poder restaurarlo al reabrirlo.
- El esquema `ftask` lo gestiona Flyway (`src/main/resources/db/migration`). Hibernate solo lo valida.

---

## Arquitectura

**Clean Architecture** organizada por funcionalidad. Cada módulo tiene cuatro capas, y las dependencias siempre apuntan hacia el dominio:

```
com.jimmyerc.ftask
├── shared      // Security (JWT), Problem Details error handling, OpenAPI, config
├── user        // Registration, profile, profile picture
├── auth        // Email verification, OTP, login, refresh tokens
├── project     // Projects and their status
├── task        // Tasks and their status (depends on project)
├── template    // Task templates (depends on task)
├── week        // To-dos of the week, without Pomodoros
├── goal        // Yearly lists with sections, without Pomodoros
├── pomodoro    // Settings, cycle and focus sessions
└── metrics     // Period metrics and finish estimation (read-only)

Each module:
├── domain          // Models, rules and ports: no Spring, no JPA
├── application     // Use cases (transactions)
├── infrastructure  // JPA entities, adapters, mail, storage
└── presentation    // REST controllers and DTOs
```

- **Sin ciclos entre módulos.** `task` depende de `project`, nunca al revés. Cuando `project` necesita algo de las tareas, publica un evento de Spring (`ProjectCompletedEvent`, `ProjectReopenedEvent`, `ProjectDeletedEvent`) o usa un puerto (`ProjectProgress`) que implementa `task`. Del mismo modo, `user` avisa a `auth` y a `pomodoro` con `UserRegisteredEvent` y `PasswordChangedEvent`.
- **Errores:** el dominio lanza excepciones propias (`ResourceNotFound`, `Conflict`, `InvalidRequest`…) y un único `GlobalExceptionHandler` las convierte en Problem Details con el código HTTP adecuado.
- **Métricas:** se calculan con consultas SQL agregadas de solo lectura, sin cargar entidades.

---

## Tecnologías

| Área | Tecnología |
|---|---|
| Lenguaje y framework | Java 25, Spring Boot 4.2 (Web MVC, Data JPA, Validation, Mail, Actuator) |
| Seguridad | Spring Security como OAuth2 Resource Server: JWT HS256, BCrypt |
| Datos | PostgreSQL 17 (Supabase), Flyway, Hibernate 7 |
| Archivos | Supabase Storage (fotos de perfil) |
| Correo | Gmail API (OAuth 2.0, HTTPS) en producción; SMTP con Mailpit en local |
| Documentación | springdoc-openapi (OpenAPI 3.1 + Swagger UI) |
| Tests | JUnit 5, AssertJ, MockMvcTester, Testcontainers |
| Build y despliegue | Maven Wrapper, Docker (multi-stage), GitHub Actions, GHCR, Northflank |

---

## Instalación

### Requisitos

- [Java 25](https://adoptium.net/)
- [Docker Desktop](https://docs.docker.com/desktop/) (o Docker Engine)
- [Supabase CLI](https://supabase.com/docs/guides/local-development/cli/getting-started)

No hace falta instalar Maven: el proyecto incluye el Maven Wrapper (`./mvnw`).

### Levantar el entorno local

1. Clona el repositorio:

   ```bash
   git clone https://github.com/JimmyERC/FTask-API.git
   ```

   ```bash
   cd FTask-API
   ```

2. Abre Docker Desktop y espera a que el motor esté en marcha.

   > En Linux, si `docker` no conecta, activa el contexto de Docker Desktop con `docker context use desktop-linux`.

3. Levanta Supabase en local. La primera vez descarga las imágenes y tarda unos minutos:

   ```bash
   supabase start
   ```

   Quedan disponibles:

   | Servicio | Dirección |
   |---|---|
   | PostgreSQL | `127.0.0.1:54322` |
   | Supabase Studio | <http://127.0.0.1:54323> |
   | Mailpit (bandeja de correo de pruebas: aquí llegan los códigos OTP) | <http://127.0.0.1:54324> |

4. Solo la primera vez, crea el bucket de fotos de perfil definido en `supabase/config.jsonc`:

   ```bash
   supabase seed buckets
   ```

5. Para subir fotos de perfil en local, crea un archivo `.env` a partir de `.env.example` y pon en `SUPABASE_LOCAL_SECRET_KEY` el `SECRET_KEY` que muestra `supabase status`.

   > Es la clave del stack local, pero GitHub la detecta como secreto y bloquea el push, por eso no va en el repositorio. El resto de la API funciona sin `.env`.

6. Arranca la API:

   ```bash
   ./mvnw spring-boot:run
   ```

   Usa el perfil `dev` por defecto, conectado al Supabase local. Flyway crea el esquema `ftask` y aplica las migraciones al arrancar. La API queda en <http://localhost:8080> y Swagger UI en <http://localhost:8080/swagger-ui.html>.

Para detener Supabase al terminar (los datos se conservan):

```bash
supabase stop
```

### Probar la API

1. Regístrate con `POST /api/v1/auth/register`.
2. Abre Mailpit (<http://127.0.0.1:54324>) y copia el código que llegó.
3. Verifica el correo con `POST /api/v1/auth/verify-email`.
4. Inicia sesión con `POST /api/v1/auth/login` y usa el `accessToken` en el resto de endpoints. En Swagger UI, pégalo en **Authorize**.

[docs/API.md](docs/API.md) tiene bodies de ejemplo y una lista de casos a validar para cada endpoint.

### Perfiles

| Perfil | Base de datos y servicios | Cómo se activa |
|---|---|---|
| `dev` | Supabase local; correos en Mailpit; Swagger activo | Por defecto, sin configuración |
| `prod` | Supabase en la nube; correos por la Gmail API; Swagger apagado salvo con `SWAGGER_ENABLED=true` | `SPRING_PROFILES_ACTIVE=prod` (la imagen Docker ya lo fija), con las credenciales en variables de entorno |

Todas las variables de `prod` están documentadas en [.env.example](.env.example). Para ejecutar en local contra Supabase en la nube, rellena el `.env` con los valores reales y arranca con:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=prod
```

---

## Calidad y CI/CD

Para ejecutar todos los tests:

```bash
./mvnw verify
```

- Los tests necesitan **Docker en marcha**, pero **no** Supabase ni `.env`: [Testcontainers](https://testcontainers.com/) crea un PostgreSQL 17 desechable en cada ejecución, y el correo y Storage se sustituyen por dobles en memoria.
- La mayoría son tests de integración que recorren la API completa (HTTP → base de datos). Se suman tests unitarios del dominio para las reglas con casos límite: estados, períodos y zonas horarias, y fórmula de la estimación.

Workflows de GitHub Actions:

| Workflow | Cuándo se ejecuta | Qué hace |
|---|---|---|
| **CI** (`ci.yml`) | Cada PR hacia `development` o `main`, y cada push a `development` | `./mvnw verify` con Java 25 |
| **CD** (`cd.yml`) | Cada merge en `main` (y los tags `v*`) | Tests → imagen en GHCR → deploy en Render (respaldo) |
| **Dependabot** | Cada lunes | PRs con actualizaciones de Maven, GitHub Actions e imágenes Docker |

Northflank no depende del CD: construye y despliega `main` por su cuenta en cada merge.

El flujo de ramas y las convenciones de commits están en [CONTRIBUTING.md](CONTRIBUTING.md).

---

## Despliegue

La API se ejecuta en **Northflank** como contenedor Docker, construido desde el `Dockerfile` del repositorio:

- La imagen se construye en dos etapas (JDK para compilar y JRE 25 Alpine para ejecutar) y corre con un usuario sin privilegios.
- La base de datos y Storage están en **Supabase**, y los correos salen de **Gmail** a través de la Gmail API: va por HTTPS, así que funciona aunque el hosting bloquee el SMTP saliente.
- La web, un sitio estático en Render, reenvía `/api/*` a la API: el navegador habla con un solo origen y no hace falta CORS.
- Un segundo servicio en **Render**, con la misma base de datos, queda como respaldo.

La configuración inicial, que se hace una sola vez, está paso a paso en [docs/DEPLOY.md](docs/DEPLOY.md): Supabase en la nube, la Gmail API, el servicio en Northflank y el respaldo en Render. Ahí también se explica cómo probar la imagen en local.

> Northflank no duerme el servicio, al contrario que el plan gratuito de Render. Tras un reinicio, la API tarda unos 3 minutos en arrancar.

---

## Roadmap

- [x] Autenticación (registro, verificación de correo, login con contraseña u OTP, refresh tokens)
- [x] Perfil de usuario (nombre, zona horaria, foto)
- [x] Proyectos y tareas (CRUD, completar, reabrir)
- [x] Sesiones y configuración Pomodoro
- [x] Métricas y estimación de finalización
- [x] Documentación de la API (OpenAPI / Swagger)
- [x] CI con GitHub Actions
- [x] Despliegue en Northflank, con respaldo en Render
- [x] Tareas de la semana
- [x] Listas del año
- [x] Convertir en tareas o proyectos
- [x] Plantillas de tareas
- [x] Frontend en Angular ([FTask-Web](https://github.com/JimmyERC/FTask-Web))

---

## Licencia

Este proyecto está bajo la licencia [MIT](LICENSE).

## Autor

**Jimmy Ernesto Ramos Castaneda** — [GitHub](https://github.com/JimmyERC)
