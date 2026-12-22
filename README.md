# FTask API

[![CI](https://github.com/JimmyERC/FTask-API/actions/workflows/ci.yml/badge.svg?branch=development)](https://github.com/JimmyERC/FTask-API/actions/workflows/ci.yml)

API REST desarrollada con **Spring Boot** para gestionar proyectos y tareas con la **técnica Pomodoro** integrada. Permite personalizar los tiempos de concentración y descanso, iniciar sesión con contraseña u OTP enviado al correo, y consultar métricas de productividad con una estimación de la hora de finalización.

> Proyecto en desarrollo con fines de práctica y portafolio. El frontend se desarrollará en Angular en un repositorio aparte.

---

## Funcionalidades

### Autenticación y cuenta
- Registro de usuario.
- Verificación de correo electrónico.
- Inicio de sesión con **contraseña** o con **código OTP** enviado al correo.
- Edición de perfil: nombre de usuario y foto de perfil.
- Cambio de contraseña.

### Proyectos
- CRUD de proyectos.
- Estados: `PENDING`, `IN_PROGRESS`, `COMPLETED`.
- El proyecto pasa a `IN_PROGRESS` automáticamente cuando una de sus tareas pasa a `IN_PROGRESS`.
- Un proyecto completado puede reabrirse.
- El proyecto se marca como `COMPLETED` manualmente.
- Eliminación lógica (`deleted_at`): al eliminar un proyecto también se ocultan sus tareas, pero sus sesiones Pomodoro se conservan para las métricas históricas (la confirmación la gestiona el frontend).

### Tareas
- CRUD de tareas asociadas a un proyecto.
- Pomodoros estimados y pomodoros completados por tarea (los completados pueden superar a los estimados).
- Estados: `PENDING`, `IN_PROGRESS`, `COMPLETED`.
- La tarea pasa a `IN_PROGRESS` al iniciar su primer Pomodoro.
- Se puede completar manualmente en cualquier momento, aunque no haya alcanzado su meta de Pomodoros.
- Opcional: completar automáticamente al alcanzar la meta de Pomodoros (configurable por usuario).
- Una tarea completada puede reabrirse: vuelve a `IN_PROGRESS` si tiene Pomodoros registrados (lo que también reabre su proyecto) o a `PENDING` si no tiene.
- Eliminación lógica (`deleted_at`).

### Pomodoro
- Registro de sesiones Pomodoro de concentración con estado `COMPLETED` o `INTERRUPTED`.
- Los descansos no se registran como sesiones; solo se usan para calcular la estimación de finalización.
- Las sesiones interrumpidas conservan su duración real para las métricas de tiempo.
- Configuración personalizable por usuario:

| Parámetro | Valor por defecto |
|---|---|
| Tiempo de concentración | 25 min |
| Descanso corto | 5 min |
| Descanso largo | 15 min |
| Pomodoros antes del descanso largo | 4 |
| Completar tareas automáticamente al alcanzar la meta | Desactivado |

### Métricas
- Filtrables por período: **hoy**, **esta semana** (de lunes a domingo), **este mes** y **este año**, calculados según la zona horaria del usuario.
- Pomodoros completados.
- Tiempo total de concentración (incluye Pomodoros interrumpidos).
- Tareas completadas.
- Proyectos completados y en proceso.
- **Estimación de finalización** (fecha y hora) de las tareas pendientes, incluyendo pomodoros y descansos.

#### Cálculo de la estimación

```
n            = Σ max(0, estimatedPomodoros - completedPomodoros) of unfinished tasks
breaks       = max(0, n - 1)
longBreaks   = floor(breaks / longBreakInterval)
shortBreaks  = breaks - longBreaks

totalMinutes = n * focusMinutes + shortBreaks * shortBreakMinutes + longBreaks * longBreakMinutes
finishAt     = now + totalMinutes
```

---

## Modelo de dominio

| Entidad | Atributos principales |
|---|---|
| **User** | email, username, password, profilePicture, emailVerified, timezone, createdAt, updatedAt |
| **Project** | name, description, status, user, createdAt, updatedAt, deletedAt |
| **Task** | name, description, estimatedPomodoros, completedPomodoros, status, project, createdAt, updatedAt, deletedAt |
| **PomodoroSession** | task, startedAt, endedAt, status (`COMPLETED`, `INTERRUPTED`) |
| **PomodoroSettings** | focusMinutes, shortBreakMinutes, longBreakMinutes, longBreakInterval, autoCompleteTasks, user |
| **OtpCode** | user, code (hash), purpose (`EMAIL_VERIFICATION`, `LOGIN`), expiresAt, attempts, used |
| **RefreshToken** | user, token (hash), expiresAt, revokedAt |

> Los proyectos y tareas eliminados se ocultan de forma permanente (no hay papelera ni restauración).

---

## Arquitectura

El proyecto sigue **Clean Architecture**, organizado por funcionalidad:

```
com.jimmyerc.ftask
├── task
│   ├── domain          // Domain models and repository ports
│   ├── application     // Use cases
│   ├── infrastructure  // JPA entities, adapters, mappers
│   └── presentation    // REST controllers and DTOs
├── project
├── pomodoro
├── user
└── shared              // Security (JWT), exception handling, config
```

---

## Tecnologías

- Java 25
- Spring Boot 4.2
- Spring Web
- Spring Data JPA (Hibernate)
- Spring Security + JWT
- Spring Mail
- Bean Validation
- PostgreSQL (Supabase)
- Flyway
- Maven

---

## Instalación

### Requisitos

- [Java 25](https://adoptium.net/)
- [Docker Desktop](https://docs.docker.com/desktop/) (o Docker Engine)
- [Supabase CLI](https://supabase.com/docs/guides/local-development/cli/getting-started)

No hace falta instalar Maven: el proyecto incluye el Maven Wrapper (`./mvnw`).

### Levantar el entorno local

1. Clonar el repositorio:

   ```bash
   git clone https://github.com/JimmyERC/FTask-API.git
   cd FTask-API
   ```

2. Abrir Docker Desktop y esperar a que el motor esté en marcha.

   > En Linux, si `docker` no conecta, activa el contexto de Docker Desktop con `docker context use desktop-linux`.

3. Levantar Supabase en local (la primera vez descarga las imágenes y tarda unos minutos):

   ```bash
   supabase start
   ```

   La base de datos queda en `127.0.0.1:54322`, Supabase Studio en <http://127.0.0.1:54323> y la bandeja de correo de pruebas (Mailpit) en <http://127.0.0.1:54324>: ahí llegan los códigos OTP en local.

   La primera vez, crea también el bucket de fotos de perfil definido en `supabase/config.jsonc`:

   ```bash
   supabase seed buckets
   ```

   Para subir fotos de perfil en local, copia el `SECRET_KEY` que muestra `supabase status` en un archivo `.env` como `SUPABASE_LOCAL_SECRET_KEY` (ver `.env.example`). Es la clave del stack local, pero GitHub la detecta como secreto, por eso no va en el repositorio.

4. Arrancar la API:

   ```bash
   ./mvnw spring-boot:run
   ```

   Usa el perfil `dev` por defecto, conectado al Supabase local. Flyway crea el esquema `ftask` y aplica las migraciones al arrancar. La API queda en <http://localhost:8080>.

Para detener Supabase al terminar (los datos se conservan):

```bash
supabase stop
```

### Ejecutar los tests

```bash
./mvnw test
```

Los tests necesitan **Docker en marcha**, pero **no** Supabase: [Testcontainers](https://testcontainers.com/) crea un PostgreSQL 17 desechable para cada ejecución.

### Perfiles

| Perfil | Base de datos | Cómo se activa |
|---|---|---|
| `dev` | Supabase local (Supabase CLI); correos en Mailpit | Por defecto, sin configuración |
| `prod` | Supabase en la nube; correos por Gmail SMTP | `SPRING_PROFILES_ACTIVE=prod`, con las credenciales en variables de entorno o en un archivo `.env` (ver `.env.example`) |

En el proyecto de Supabase en la nube hay que crear a mano un bucket **público** llamado `avatars` (Storage > New bucket).

Para ejecutar en local contra la base de datos de Supabase en la nube:

```bash
cp .env.example .env   # rellenar con las credenciales reales
./mvnw spring-boot:run -Dspring-boot.run.profiles=prod
```

---

## Despliegue

Cada merge en `main` se prueba, se publica como imagen Docker en GHCR y se despliega en Render. La configuración inicial (Supabase en la nube, Gmail, Render y el *Deploy Hook*) está en [docs/DEPLOY.md](docs/DEPLOY.md).

---

## Documentación de la API

Todos los endpoints, con ejemplos y casos a validar: [docs/API.md](docs/API.md). Con la API en marcha, Swagger UI está en <http://localhost:8080/swagger-ui.html> (en producción, solo con `SWAGGER_ENABLED=true`).

---

## Roadmap

- [x] Autenticación (registro, verificación de correo, login con contraseña/OTP, refresh tokens)
- [x] Perfil de usuario
- [x] CRUD de proyectos
- [x] CRUD de tareas
- [x] Sesiones y configuración Pomodoro
- [x] Métricas y estimación de finalización
- [x] Documentación de la API (OpenAPI / Swagger)
- [x] CI con GitHub Actions
- [ ] Despliegue en Render (el pipeline está listo; falta crear el servicio, ver [docs/DEPLOY.md](docs/DEPLOY.md))
- [ ] Frontend en Angular (repositorio aparte)

---

## Licencia

Este proyecto está bajo la licencia [MIT](LICENSE).

## Autor

**Jimmy Ernesto Ramos Castaneda** — [GitHub](https://github.com/JimmyERC)
