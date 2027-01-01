# FTask API — guía de endpoints y pruebas

Referencia de todos los endpoints de la API y cómo probarlos. Se actualiza en el mismo PR de cada funcionalidad.

## Índice

- [Antes de empezar](#antes-de-empezar)
- [Formato de errores](#formato-de-errores)
- [Autenticación](#autenticación)
- [Usuario y perfil](#usuario-y-perfil)
- [Proyectos](#proyectos)
- [Tareas](#tareas)
- [Plantillas de tareas](#plantillas-de-tareas)
- [Tareas de la semana](#tareas-de-la-semana)
- [Listas del año](#listas-del-año)
- [Convertir en tarea o proyecto](#convertir-en-tarea-o-proyecto)
- [Configuración Pomodoro](#configuración-pomodoro)
- [Ciclo Pomodoro](#ciclo-pomodoro)
- [Sesiones Pomodoro](#sesiones-pomodoro)
- [Métricas](#métricas)
- [Estimación de finalización](#estimación-de-finalización)

---

## Antes de empezar

1. Docker Desktop encendido y Supabase local en marcha: `supabase start`.
2. API en marcha: `./mvnw spring-boot:run` → `http://localhost:8080`.
3. **Swagger UI:** <http://localhost:8080/swagger-ui.html> (especificación en `/v3/api-docs`). Pulsa **Authorize**, pega el `accessToken` (sin `Bearer`) y podrás probar todos los endpoints desde el navegador; el token se conserva al recargar. En producción está desactivado salvo que se defina `SWAGGER_ENABLED=true`.
4. Correos (códigos OTP): bandeja de Mailpit en <http://127.0.0.1:54324>. En local todos los correos llegan ahí, sea cual sea la dirección.

### Variables de Postman

| Variable | Valor |
|---|---|
| `baseUrl` | `http://localhost:8080` |
| `accessToken` | `accessToken` de la respuesta de login (dura 1 h) |
| `refreshToken` | `refreshToken` de la respuesta de login (dura 30 días; cambia en cada refresh) |
| `projectId` | `id` de un proyecto creado |
| `taskId` | `id` de una tarea creada |
| `templateId` | `id` de una plantilla de tareas |
| `weekItemId` | `id` de una tarea de la semana |
| `sectionId` | `id` de una sección de una lista del año |
| `goalItemId` | `id` de un elemento de una lista del año |

Los endpoints protegidos necesitan el header:

```
Authorization: Bearer {{accessToken}}
```

Sin token, o con uno caducado o inválido, responden `401`.

---

## Formato de errores

Todos los errores siguen el estándar [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) (`application/problem+json`):

```json
{ "title": "Conflict", "status": 409, "detail": "The email is already registered" }
```

Los errores de validación (`400`) incluyen la lista de campos inválidos:

```json
{
  "title": "Bad Request",
  "status": 400,
  "detail": "One or more fields are invalid",
  "errors": [
    { "field": "email", "message": "must be a well-formed email address" }
  ]
}
```

| Código | Significado |
|---|---|
| `400` | Datos inválidos o regla de negocio incumplida |
| `401` | Sin autenticar, credenciales o código incorrectos |
| `403` | Autenticado, pero no permitido (p. ej. correo sin verificar) |
| `404` | No existe, o pertenece a otro usuario |
| `409` | Conflicto con el estado actual (duplicado, ya verificado) |
| `413` | Archivo demasiado grande |
| `429` | Demasiadas peticiones seguidas; espera un momento |
| `503` | Falló un servicio externo (correo o Storage) |
| `500` | Error inesperado (sin detalles internos) |

---

## Autenticación

Endpoints públicos (no necesitan token).

### Registrarse

`POST {{baseUrl}}/api/v1/auth/register`

```json
{
  "email": "jimmy@ftask.dev",
  "username": "jimmy",
  "password": "Secreta123",
  "timezone": "America/El_Salvador"
}
```

| Campo | Reglas |
|---|---|
| `email` | Obligatorio, formato de correo. Se guarda en minúsculas. |
| `username` | Obligatorio, 3–30 caracteres. |
| `password` | Obligatorio, 8–72 caracteres. |
| `timezone` | Opcional, zona IANA (p. ej. `America/Mexico_City`). Por defecto `America/El_Salvador`. El frontend la enviará sola. |

**Respuesta `201`:** el usuario, sin contraseña, con `emailVerified: false`. Se envía un código de verificación al correo y se crea la configuración Pomodoro por defecto.

**Qué validar**
- [ ] Llega el correo "FTask: verifica tu correo" a Mailpit con un código de 6 dígitos.
- [ ] Repetir el registro con el mismo correo (aunque cambien mayúsculas) → `409`.
- [ ] Correo mal formado, contraseña corta o `username` vacío → `400` con la lista de campos.
- [ ] `"timezone": "Mars/Base"` → `400`. Sin `timezone` → se usa `America/El_Salvador`.
- [ ] Intentar hacer login antes de verificar → `403`.

### Verificar correo

`POST {{baseUrl}}/api/v1/auth/verify-email`

```json
{ "email": "jimmy@ftask.dev", "code": "123456" }
```

**Respuesta `204`:** correo verificado.

**Qué validar**
- [ ] Código incorrecto, caducado (10 min) o ya usado → `400` con mensaje genérico.
- [ ] Tras 5 intentos fallidos, el código deja de servir aunque sea el correcto.
- [ ] Verificar un correo ya verificado → `409`.

### Reenviar código de verificación

`POST {{baseUrl}}/api/v1/auth/verify-email/resend`

```json
{ "email": "jimmy@ftask.dev" }
```

**Respuesta `202`:** `{ "message": "If the email can receive a code, it has been sent" }`

**Qué validar**
- [ ] Pedirlo antes de que pase 1 minuto desde el último código → `429`.
- [ ] Tras reenviar, el código anterior ya no sirve; el nuevo sí.
- [ ] Con un correo que no existe → `202` igualmente, y no llega ningún correo.
- [ ] Con un correo ya verificado → `409`.

### Iniciar sesión con contraseña

`POST {{baseUrl}}/api/v1/auth/login`

```json
{ "email": "jimmy@ftask.dev", "password": "Secreta123" }
```

**Respuesta `200`:**

```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 3600,
  "refreshToken": "q3V0...",
  "refreshExpiresIn": 2592000
}
```

`expiresIn` y `refreshExpiresIn` están en segundos (1 h y 30 días).

**Qué validar**
- [ ] Contraseña incorrecta y correo inexistente dan la misma respuesta: `401` "Invalid email or password".
- [ ] Correo sin verificar → `403`.
- [ ] El `accessToken` abre `GET /api/v1/users/me`.

### Pedir código para iniciar sesión sin contraseña

`POST {{baseUrl}}/api/v1/auth/login/otp/request`

```json
{ "email": "jimmy@ftask.dev" }
```

**Respuesta `202`:** siempre el mismo mensaje, exista o no el correo.

**Qué validar**
- [ ] Llega "FTask: tu código de inicio de sesión" a Mailpit.
- [ ] Pedirlo dos veces en menos de 1 minuto → solo llega un correo (la segunda petición se ignora en silencio).
- [ ] Con un correo inexistente o sin verificar → `202` y no llega nada.

### Iniciar sesión con código

`POST {{baseUrl}}/api/v1/auth/login/otp/verify`

```json
{ "email": "jimmy@ftask.dev", "code": "123456" }
```

**Respuesta `200`:** mismo formato que el login con contraseña.

**Qué validar**
- [ ] Código incorrecto, caducado o ya usado → `401`.
- [ ] El código solo sirve una vez.

### Renovar la sesión

`POST {{baseUrl}}/api/v1/auth/refresh`

```json
{ "refreshToken": "{{refreshToken}}" }
```

**Respuesta `200`:** tokens nuevos. El `refreshToken` usado deja de servir; guarda el nuevo.

**Qué validar**
- [ ] Usar dos veces el mismo `refreshToken` → la segunda vez `401`, y además se cierran **todas** las sesiones (el refresh token nuevo tampoco sirve). Es la protección contra robo de tokens.
- [ ] Un token inventado → `401`.

### Cerrar sesión

`POST {{baseUrl}}/api/v1/auth/logout`

```json
{ "refreshToken": "{{refreshToken}}" }
```

**Respuesta `204`.** El refresh token queda revocado. El access token sigue valiendo hasta que caduque (máximo 1 h).

**Qué validar**
- [ ] Después del logout, `POST /auth/refresh` con ese token → `401`.
- [ ] Repetir el logout con el mismo token → `204` (no es un error).

---

## Usuario y perfil

Todos necesitan `Authorization: Bearer {{accessToken}}`.

### Ver mi perfil

`GET {{baseUrl}}/api/v1/users/me`

**Respuesta `200`:**

```json
{
  "id": "c12faad9-43ab-4262-b619-5bcede78dd34",
  "email": "jimmy@ftask.dev",
  "username": "jimmy",
  "profilePictureUrl": null,
  "emailVerified": true,
  "timezone": "America/El_Salvador",
  "createdAt": "2026-12-18T21:16:35.337892Z",
  "updatedAt": "2026-12-18T21:16:36.018875Z"
}
```

### Editar perfil

`PATCH {{baseUrl}}/api/v1/users/me`

```json
{ "username": "Jimmy ERC", "timezone": "America/Mexico_City" }
```

Los dos campos son opcionales; solo cambia lo que envíes.

**Qué validar**
- [ ] Enviar solo `username` no cambia `timezone`, y al revés.
- [ ] `"timezone": "Mars/Base"` → `400`.
- [ ] `"username": "   "` o de menos de 3 caracteres → `400`.

### Cambiar contraseña

`PUT {{baseUrl}}/api/v1/users/me/password`

```json
{ "currentPassword": "Secreta123", "newPassword": "NuevaClave456" }
```

**Respuesta `204`.** Se cierran todas las sesiones abiertas (los refresh tokens dejan de servir).

**Qué validar**
- [ ] Contraseña actual incorrecta → `400`.
- [ ] Nueva contraseña de menos de 8 caracteres, o igual a la actual → `400`.
- [ ] Después del cambio: el login con la contraseña vieja → `401`, con la nueva → `200`, y el refresh token anterior → `401`.

### Subir o reemplazar la foto de perfil

`PUT {{baseUrl}}/api/v1/users/me/profile-picture`

Body → **form-data**: clave `file`, tipo **File**, con una imagen JPEG, PNG o WebP de hasta 2 MB.

**Respuesta `200`:** el perfil con `profilePictureUrl` apuntando a Supabase Storage. Abre esa URL en el navegador para ver la imagen.

**Qué validar**
- [ ] Un archivo que no es imagen (p. ej. un `.txt`, aunque lo renombres a `.png`) → `400`. El formato se detecta por el contenido.
- [ ] Una imagen de más de 2 MB → `413`.
- [ ] Al subir otra foto, la URL cambia y la anterior deja de existir.

> Si responde `503`, revisa que exista el bucket local (`supabase seed buckets`) y que `.env` tenga `SUPABASE_LOCAL_SECRET_KEY`.

### Eliminar la foto de perfil

`DELETE {{baseUrl}}/api/v1/users/me/profile-picture`

**Respuesta `204`.** `profilePictureUrl` vuelve a `null`. Si no había foto, también responde `204`.

---

## Proyectos

Todos necesitan `Authorization: Bearer {{accessToken}}`. Cada usuario solo ve y modifica sus propios proyectos: el proyecto de otro usuario responde `404`, como si no existiera.

Estados: `PENDING` → `IN_PROGRESS` → `COMPLETED`.

### Crear un proyecto

`POST {{baseUrl}}/api/v1/projects`

```json
{ "name": "FTask API", "description": "Backend de FTask en Spring Boot" }
```

| Campo | Reglas |
|---|---|
| `name` | Obligatorio, hasta 100 caracteres. |
| `description` | Opcional, hasta 1000 caracteres. |

**Respuesta `201`:**

```json
{
  "id": "8f1c2b0e-5d3a-4c71-9a3e-2f6b1d7c9e10",
  "name": "FTask API",
  "description": "Backend de FTask en Spring Boot",
  "status": "PENDING",
  "estimatedPomodoros": 0,
  "completedPomodoros": 0,
  "createdAt": "2026-12-21T18:00:00Z",
  "updatedAt": "2026-12-21T18:00:00Z",
  "completedAt": null
}
```

`estimatedPomodoros` y `completedPomodoros` son la **suma de sus tareas**: el proyecto no tiene una estimación propia y no se puede enviar.

**Qué validar**
- [ ] Al añadir, editar o borrar tareas, cambia la suma del proyecto.
- [ ] Un proyecto nuevo siempre empieza en `PENDING`.
- [ ] Sin `name`, con `name` en blanco o de más de 100 caracteres → `400`.

### Listar mis proyectos

`GET {{baseUrl}}/api/v1/projects`

`GET {{baseUrl}}/api/v1/projects?status=PENDING`

Filtro opcional `status`: `PENDING`, `IN_PROGRESS` o `COMPLETED`. Ordenados del más recientemente modificado al más antiguo.

**Qué validar**
- [ ] Solo aparecen tus proyectos (regístrate con otro correo, crea un proyecto y comprueba que no aparece).
- [ ] `?status=DONE` → `400`.
- [ ] Los proyectos eliminados no aparecen.

### Ver un proyecto

`GET {{baseUrl}}/api/v1/projects/{{projectId}}`

**Qué validar**
- [ ] Un `id` que no existe, de otro usuario o de un proyecto eliminado → `404`.
- [ ] Un `id` que no es UUID (p. ej. `/projects/abc`) → `400`.

### Editar un proyecto

`PATCH {{baseUrl}}/api/v1/projects/{{projectId}}`

```json
{ "name": "FTask API v1", "description": "API REST con Pomodoro" }
```

Los dos campos son opcionales; solo cambia lo que envíes. `"description": ""` borra la descripción.

**Qué validar**
- [ ] Enviar solo `name` conserva la descripción.
- [ ] `"name": "   "` → `400`.

### Completar un proyecto

`POST {{baseUrl}}/api/v1/projects/{{projectId}}/complete`

Sin body. **Respuesta `200`:** el proyecto con `status: "COMPLETED"` y `completedAt` con la fecha.

Se marca a mano, aunque tenga tareas sin terminar. Completar el proyecto también completa todas sus tareas, conservando sus Pomodoros.

**Qué validar**
- [ ] El proyecto aparece con `?status=COMPLETED`.
- [ ] Todas sus tareas pasan a `COMPLETED`, y cada una conserva su `completedPomodoros`.
- [ ] Completarlo otra vez → `409`.
- [ ] El proyecto de otro usuario → `404`.

### Reabrir un proyecto

`POST {{baseUrl}}/api/v1/projects/{{projectId}}/reopen`

Sin body. **Respuesta `200`:** el proyecto vuelve a `IN_PROGRESS` si alguna de sus tareas tiene Pomodoros registrados, o a `PENDING` si no. `completedAt` vuelve a `null`.

Sus tareas vuelven a como estaban antes de completar el proyecto: las que completó el proyecto recuperan su estado previo (si eran `PENDING` y mientras tanto recibieron Pomodoros, pasan a `IN_PROGRESS`), y las que ya estaban completadas siguen así.

**Qué validar**
- [ ] Sin tareas con Pomodoros, vuelve a `PENDING`.
- [ ] Con alguna tarea con Pomodoros (regístralos con `POST /tasks/{id}/sessions`), vuelve a `IN_PROGRESS`.
- [ ] Con 3 tareas: completa una a mano, luego completa el proyecto y reábrelo → la que completaste sigue `COMPLETED` y las otras dos vuelven a `PENDING`.
- [ ] Reabrir un proyecto que no está completado → `409`.

### Eliminar un proyecto

`DELETE {{baseUrl}}/api/v1/projects/{{projectId}}`

**Respuesta `204`.** Es un borrado lógico y definitivo: el proyecto desaparece de la API y no se puede restaurar. También se ocultan todas sus tareas; sus sesiones Pomodoro se conservan para las métricas.

**Qué validar**
- [ ] Después de borrarlo, `GET /projects/{{projectId}}` → `404` y no aparece en la lista.
- [ ] Sus tareas también dan `404` y desaparecen de `GET /tasks`.
- [ ] Borrarlo otra vez → `404`.

---

## Tareas

Todos necesitan `Authorization: Bearer {{accessToken}}`. Una tarea pertenece a un proyecto tuyo o a ninguno; la tarea o el proyecto de otro usuario responden `404`.

Estados: `PENDING` → `IN_PROGRESS` → `COMPLETED`. `completedPomodoros` no se edita a mano: lo sumarán las sesiones Pomodoro (#17) y puede superar a `estimatedPomodoros`.

### Crear una tarea

`POST {{baseUrl}}/api/v1/projects/{{projectId}}/tasks`

```json
{
  "name": "Diseñar la base de datos",
  "description": "Tablas, relaciones e índices",
  "estimatedPomodoros": 4
}
```

| Campo | Reglas |
|---|---|
| `name` | Obligatorio, hasta 200 caracteres. |
| `description` | Opcional, hasta 2000 caracteres. |
| `estimatedPomodoros` | Opcional, 1–100. Por defecto `1`. |

**Respuesta `201`:**

```json
{
  "id": "a579a328-6b14-4f05-9139-68a9e43d47c9",
  "projectId": "604cc686-044c-44f7-9d73-2e4e3a01f6c1",
  "name": "Diseñar la base de datos",
  "description": "Tablas, relaciones e índices",
  "estimatedPomodoros": 4,
  "completedPomodoros": 0,
  "status": "PENDING",
  "position": 0,
  "createdAt": "2026-12-22T01:04:09.357Z",
  "updatedAt": "2026-12-22T01:04:09.357Z",
  "completedAt": null
}
```

La tarea nueva se añade al final (`position` es su lugar en el proyecto, desde `0`).

**Qué validar**
- [ ] Una tarea nueva empieza en `PENDING` con `completedPomodoros: 0`.
- [ ] Sin `estimatedPomodoros` → se guarda `1`. Con `0` o `101` → `400`.
- [ ] Crear una tarea en un proyecto `COMPLETED` lo reabre (vuelve a `PENDING`, o a `IN_PROGRESS` si alguna tarea tiene Pomodoros).
- [ ] En un proyecto de otro usuario o eliminado → `404`.

### Crear una tarea sin proyecto

`POST {{baseUrl}}/api/v1/tasks`

```json
{ "name": "Llamar al banco", "estimatedPomodoros": 1 }
```

Mismos campos, reglas y respuesta `201` que en un proyecto, con `"projectId": null`. Se edita, completa, reabre y borra igual que las demás, y acepta sesiones Pomodoro.

**Qué validar**
- [ ] La respuesta tiene `projectId: null`.
- [ ] Registrar una sesión, completarla y reabrirla funciona sin ningún proyecto.
- [ ] Borrar un proyecto no la borra.

### Listar las tareas de un proyecto

`GET {{baseUrl}}/api/v1/projects/{{projectId}}/tasks`

`GET {{baseUrl}}/api/v1/projects/{{projectId}}/tasks?status=PENDING`

En tu orden (`position`). Filtro opcional `status`.

### Listar todas mis tareas

`GET {{baseUrl}}/api/v1/tasks`

`GET {{baseUrl}}/api/v1/tasks?status=IN_PROGRESS`

`GET {{baseUrl}}/api/v1/tasks?withoutProject=true` (solo las que no tienen proyecto)

`GET {{baseUrl}}/api/v1/tasks?includeCleared=true` (también las completadas que se limpiaron; no se aplica con `withoutProject=true`)

Todas tus tareas, con y sin proyecto, en orden de creación; con `withoutProject=true`, en tu orden. Los filtros se pueden combinar. Útil para ver qué tienes pendiente sin entrar proyecto por proyecto.

**Qué validar**
- [ ] No aparecen tareas de otros usuarios ni de proyectos eliminados.
- [ ] Con `withoutProject=true` no aparece ninguna tarea de un proyecto.
- [ ] `?status=DONE` → `400`.

### Ver una tarea

`GET {{baseUrl}}/api/v1/tasks/{{taskId}}`

### Editar una tarea

`PATCH {{baseUrl}}/api/v1/tasks/{{taskId}}`

```json
{ "name": "Diseñar el esquema", "description": "", "estimatedPomodoros": 6 }
```

```json
{ "position": 0 }
```

Los campos son opcionales; solo cambia lo que envíes. `"description": ""` borra la descripción.

`position` empieza en `0` y coloca la tarea en ese lugar de su proyecto (o entre las que no tienen proyecto), contando también las completadas; las demás se recolocan. Un número mayor que el total la deja al final.

**Qué validar**
- [ ] Enviar solo `estimatedPomodoros` conserva nombre y descripción.
- [ ] `"estimatedPomodoros": 0`, `"name": "  "` o `"position": -1` → `400`.
- [ ] Crea «Leer la sección 4» y después «Leer la sección 3»; envía `"position": 0` en la segunda → la lista sale 3, 4.

### Completar una tarea

`POST {{baseUrl}}/api/v1/tasks/{{taskId}}/complete`

Sin body. **Respuesta `200`:** la tarea con `status: "COMPLETED"` y `completedAt` con la fecha. Se puede completar en cualquier momento, aunque no haya llegado a sus `estimatedPomodoros`.

**Qué validar**
- [ ] Completar una tarea con 0 Pomodoros funciona.
- [ ] Completarla otra vez → `409`.
- [ ] Completar una tarea no completa su proyecto.

### Reabrir una tarea

`POST {{baseUrl}}/api/v1/tasks/{{taskId}}/reopen`

Sin body. **Respuesta `200`:** vuelve a `IN_PROGRESS` si tiene Pomodoros registrados, o a `PENDING` si no. `completedAt` vuelve a `null`.

Efectos sobre el proyecto:
- Si el proyecto estaba `COMPLETED`, se reabre (y sus otras tareas vuelven a como estaban).
- Si la tarea vuelve a `IN_PROGRESS` y el proyecto estaba `PENDING`, el proyecto pasa a `IN_PROGRESS`.

**Qué validar**
- [ ] Reabrir una tarea que no está completada → `409`.
- [ ] Reabrir una tarea de un proyecto completado → el proyecto deja de estar `COMPLETED`.

### Eliminar una tarea

`DELETE {{baseUrl}}/api/v1/tasks/{{taskId}}`

**Respuesta `204`.** Borrado lógico y definitivo (sin restauración). Sus sesiones Pomodoro se conservarán para las métricas.

**Qué validar**
- [ ] Después, `GET /tasks/{{taskId}}` → `404` y no aparece en las listas.

### Limpiar las tareas completadas

`POST {{baseUrl}}/api/v1/projects/{{projectId}}/tasks/clear-completed` (las de un proyecto)

`POST {{baseUrl}}/api/v1/tasks/clear-completed` (las que no tienen proyecto)

Sin body. **Respuesta `204`**, también si no había ninguna.

Las tareas `COMPLETED` dejan de aparecer en las listas, pero **no se eliminan**: siguen contando en las métricas, en los Pomodoros de su proyecto y como completadas en la semana o en el año. `GET /tasks?includeCleared=true` también las devuelve. Reabrir una la devuelve a su lista; reabrir su proyecto no.

**Errores:** `404` si el proyecto no existe o es de otro usuario.

**Qué validar**
- [ ] Desaparecen las completadas y se quedan las demás.
- [ ] `GET /metrics` y los Pomodoros del proyecto responden lo mismo que antes.
- [ ] Limpiar un proyecto no toca las tareas de otro ni las que no tienen proyecto.

---

## Plantillas de tareas

Todos necesitan `Authorization: Bearer {{accessToken}}`. Una plantilla guarda tareas que repites para añadirlas de una vez. La plantilla de otro usuario responde `404`.

### Crear una plantilla

`POST {{baseUrl}}/api/v1/task-templates`

```json
{
  "name": "Rutina de estudio",
  "tasks": [
    { "name": "Repasar apuntes", "description": "Los de ayer", "estimatedPomodoros": 2 },
    { "name": "Hacer ejercicios" }
  ]
}
```

| Campo | Reglas |
|---|---|
| `name` | Obligatorio, hasta 100 caracteres. |
| `tasks` | Obligatorio, de 1 a 100, en el orden en que se crearán. Cada una tiene las reglas de una tarea: `name` obligatorio (hasta 200), `description` opcional (hasta 2000) y `estimatedPomodoros` opcional (1–100, por defecto `1`). |

**Respuesta `201`:** la plantilla, con `id`, `name`, `tasks` y `createdAt`.

### Listar mis plantillas

`GET {{baseUrl}}/api/v1/task-templates`

**Respuesta `200`:** todas, con sus tareas, en orden de creación.

### Editar una plantilla

`PATCH {{baseUrl}}/api/v1/task-templates/{{templateId}}`

```json
{ "name": "Rutina de tarde", "tasks": [{ "name": "Leer", "estimatedPomodoros": 1 }] }
```

Los dos campos son opcionales. `tasks` **sustituye la lista entera**: envía todas las que quieras conservar.

### Usar una plantilla

`POST {{baseUrl}}/api/v1/task-templates/{{templateId}}/apply`

```json
{ "projectId": "{{projectId}}" }
```

Crea sus tareas al final del proyecto. Sin `projectId` (`{}` o sin body), son tareas sin proyecto. Un proyecto completado se reabre.

**Respuesta `201`:** la lista de tareas creadas.

### Eliminar una plantilla

`DELETE {{baseUrl}}/api/v1/task-templates/{{templateId}}`

**Respuesta `204`.** Las tareas que creó siguen existiendo.

**Qué validar**
- [ ] Usarla en un proyecto → todas las tareas tienen su `projectId`, y suben los Pomodoros estimados del proyecto.
- [ ] Usarla con `{}` → `projectId: null`, y aparecen en `GET /tasks?withoutProject=true`.
- [ ] Usarla dos veces crea las tareas dos veces.
- [ ] Editarla o borrarla no cambia las tareas ya creadas.
- [ ] Sin `name`, con `tasks` vacío o con una tarea sin nombre → `400`.
- [ ] Usarla en el proyecto de otro usuario → `404`.

---

## Tareas de la semana

Todos necesitan `Authorization: Bearer {{accessToken}}`. Son tareas sin Pomodoros y no pertenecen a ningún proyecto.

La semana va del lunes al **domingo a medianoche**, en tu zona horaria. En ese momento, lo marcado sale de la semana (se puede ver en la anterior y se borra una semana después) y lo no marcado sigue como estaba.

### Ver la semana

`GET {{baseUrl}}/api/v1/week/items`

`GET {{baseUrl}}/api/v1/week/items?week=PREVIOUS`

`week` admite `CURRENT` (por defecto) y `PREVIOUS`, que muestra la semana anterior tal y como acabó: lo que se marcó y lo que quedó pendiente.

**Respuesta `200`:**

```json
{
  "from": "2026-12-21",
  "to": "2026-12-27",
  "items": [
    {
      "id": "0d6f3f0e-6a0c-4d0e-9d1e-6b1f2f3a4b5c",
      "title": "Estudiar las presentaciones 1, 2 y 3 de POO",
      "date": "2026-12-23",
      "category": "ESSENTIAL",
      "position": 0,
      "done": false,
      "doneAt": null,
      "createdAt": "2026-12-21T15:04:09.357Z",
      "projectId": null,
      "taskId": null
    }
  ]
}
```

**Qué validar**
- [ ] Las tareas salen por grupo y, dentro de cada uno, en tu orden.
- [ ] `?week=PREVIOUS` → la semana pasada. `?week=NEXT` → `400`.

### Añadir una tarea a la semana

`POST {{baseUrl}}/api/v1/week/items`

```json
{
  "title": "Estudiar las presentaciones 1, 2 y 3 de POO",
  "date": "2026-12-23",
  "category": "ESSENTIAL"
}
```

| Campo | Reglas |
|---|---|
| `title` | Obligatorio, hasta 200 caracteres. |
| `date` | Opcional, `yyyy-MM-dd`. |
| `category` | Opcional: `GENERAL` (por defecto), `ESSENTIAL` o `NOT_ESSENTIAL`. |

**Respuesta `201`** con la tarea, que se añade al final de su grupo.

### Editar, clasificar, ordenar o marcar

`PATCH {{baseUrl}}/api/v1/week/items/{{weekItemId}}`

Todos los campos son opcionales:

```json
{
  "title": "Estudiar las presentaciones 1 y 2 de POO",
  "date": "",
  "category": "NOT_ESSENTIAL",
  "position": 0,
  "done": true
}
```

- `date` vacía quita la fecha.
- `position` empieza en `0` y coloca la tarea en ese lugar de su grupo; las demás se recolocan. Un número mayor que el total la deja al final.
- Al cambiar `category` sin `position`, va al final del grupo nuevo.

**Qué validar**
- [ ] Con `position: 0` pasa a ser la primera de su grupo.
- [ ] `done: true` rellena `doneAt`; `done: false` lo vacía.
- [ ] `position: -1`, un título vacío o una fecha imposible (`2026-02-31`) → `400`.
- [ ] La tarea de otro usuario → `404`.

### Borrar una tarea de la semana

`DELETE {{baseUrl}}/api/v1/week/items/{{weekItemId}}` → `204`

---

## Listas del año

"X cosas que quiero hacer en X año". Todos necesitan `Authorization: Bearer {{accessToken}}`.

Hay una lista por año, con secciones (y un nivel de subsecciones) que contienen elementos sin Pomodoros. No están conectadas con las tareas de la semana. El número de cosas no se guarda: es `total`, el recuento de elementos.

**Histórico:** al acabar el 31 de diciembre, en tu zona horaria, la lista del año se cierra (`closed: true`) y queda como estaba:
- se puede ver siempre, pero cualquier cambio en ella, sus secciones o sus elementos → `409`;
- completar, reabrir o borrar después un proyecto o una tarea no cambia lo que estaba marcado;
- sus elementos repetitivos se siguen copiando al crear el año siguiente.

### Crear la lista de un año

`POST {{baseUrl}}/api/v1/goal-lists`

```json
{ "year": 2027 }
```

`year` es obligatorio, hasta 2100, y no puede ser un año que ya acabó. **Respuesta `201`** con la lista (mismo formato que "Ver la lista de un año").

Si tienes una lista de un año anterior, la nueva empieza con sus elementos **repetitivos** (`recurring: true`), tomados de la más reciente:
- se copian solo las secciones y subsecciones que tengan alguno;
- los elementos llegan sin marcar, siguen siendo repetitivos y su fecha pasa al año nuevo (el 29 de febrero, al 28 si no es bisiesto);
- la lista anterior no cambia. Lo que marques como repetitivo después de crear la nueva ya no se copia.

**Qué validar**
- [ ] Con "Regalos" repetitivos en 2027, crear 2028 trae esa sección con las fechas de 2028.
- [ ] Repetir un año → `409`.
- [ ] Sin `year` o con un año pasado → `400`.

### Ver mis años

`GET {{baseUrl}}/api/v1/goal-lists`

```json
[
  { "year": 2027, "total": 65, "done": 0, "closed": false },
  { "year": 2026, "total": 87, "done": 66, "closed": true }
]
```

Los años con `closed: true` ya acabaron: son históricos de solo lectura.

### Ver la lista de un año

`GET {{baseUrl}}/api/v1/goal-lists/2027`

```json
{
  "year": 2027,
  "total": 1,
  "done": 0,
  "closed": false,
  "sections": [
    {
      "id": "5b1c0a52-3a53-4d3f-8f0e-0f5f3f1f8a11",
      "parentId": null,
      "name": "Libros / Mangas",
      "icon": "📚",
      "position": 0,
      "items": [],
      "subsections": [
        {
          "id": "9c7be3a0-57b4-4c0e-a7a5-2b8f7b0c1d22",
          "parentId": "5b1c0a52-3a53-4d3f-8f0e-0f5f3f1f8a11",
          "name": "Libros",
          "icon": null,
          "position": 0,
          "items": [
            {
              "id": "e2a4c6d8-1b3d-4f5a-9c7e-0a1b2c3d4e5f",
              "sectionId": "9c7be3a0-57b4-4c0e-a7a5-2b8f7b0c1d22",
              "title": "Leer Hábitos Atómicos",
              "date": null,
              "recurring": false,
              "position": 0,
              "done": false,
              "doneAt": null,
              "createdAt": "2026-12-24T04:30:00Z",
              "projectId": null,
              "taskId": null
            }
          ],
          "subsections": []
        }
      ]
    }
  ]
}
```

Sirve igual para los años anteriores. Un año sin lista → `404`.

### Borrar la lista de un año

`DELETE {{baseUrl}}/api/v1/goal-lists/2027` → `204`

⚠️ Borra también sus secciones y elementos. No se puede deshacer. Un año cerrado no se puede borrar (`409`).

### Crear una sección o subsección

`POST {{baseUrl}}/api/v1/goal-lists/2027/sections`

```json
{ "name": "Regalos", "icon": "🎁" }
```

Para una subsección, añade `parentId`:

```json
{ "name": "Mangas", "parentId": "{{sectionId}}" }
```

| Campo | Reglas |
|---|---|
| `name` | Obligatorio, hasta 100 caracteres. |
| `icon` | Opcional, hasta 50 caracteres (p. ej. un emoji). |
| `parentId` | Opcional: una sección de la misma lista. |

**Qué validar**
- [ ] Una subsección dentro de otra subsección → `400`.
- [ ] `parentId` de otra lista → `404`.

### Editar u ordenar una sección

`PATCH {{baseUrl}}/api/v1/goal-sections/{{sectionId}}`

```json
{ "name": "Regalos y fechas", "icon": "🎉", "position": 0 }
```

Todos los campos son opcionales. Un `icon` vacío lo quita. `position` empieza en `0` y cuenta entre las secciones del mismo nivel.

### Borrar una sección

`DELETE {{baseUrl}}/api/v1/goal-sections/{{sectionId}}` → `204`. Borra también sus subsecciones y elementos.

### Añadir un elemento

`POST {{baseUrl}}/api/v1/goal-sections/{{sectionId}}/items`

```json
{ "title": "Darle un regalo a mi mamá", "date": "2027-05-10", "recurring": true }
```

| Campo | Reglas |
|---|---|
| `title` | Obligatorio, hasta 200 caracteres. |
| `date` | Opcional, `yyyy-MM-dd`. |
| `recurring` | Opcional, `false` por defecto. Marca el elemento como repetitivo cada año. |

### Editar, mover, ordenar o marcar un elemento

`PATCH {{baseUrl}}/api/v1/goal-items/{{goalItemId}}`

```json
{
  "title": "Regalo del día de la madre",
  "date": "",
  "recurring": true,
  "sectionId": "{{sectionId}}",
  "position": 0,
  "done": true
}
```

Todos los campos son opcionales. `date` vacía quita la fecha. Al cambiar `sectionId` sin `position`, va al final de la sección nueva.

**Qué validar**
- [ ] Con `position: 0` pasa a ser el primero de su sección y los demás se recolocan.
- [ ] `done: true` suma en `done` de la lista; `done: false` lo resta.
- [ ] Moverlo a una sección de otro año → `400`.
- [ ] La lista, la sección o el elemento de otro usuario → `404`.

### Borrar un elemento

`DELETE {{baseUrl}}/api/v1/goal-items/{{goalItemId}}` → `204`

---

## Convertir en tarea o proyecto

Sirve igual para una tarea de la semana y para un elemento de una lista del año. Es opcional: lo que no necesita Pomodoros se marca a mano y ya está.

El elemento convertido **sigue en su sitio**, con `projectId` o `taskId`, y sigue a lo que creaste:
- se marca al completar el proyecto o la tarea, y se desmarca al reabrirlos; marcarlo a mano → `409`;
- si borras el proyecto o la tarea, vuelve a ser un elemento normal;
- borrar el elemento, o la limpieza de la semana, no borra el proyecto ni la tarea.

### Convertir en tarea

`POST {{baseUrl}}/api/v1/week/items/{{weekItemId}}/convert-to-task`

`POST {{baseUrl}}/api/v1/goal-items/{{goalItemId}}/convert-to-task`

```json
{ "projectId": "{{projectId}}", "estimatedPomodoros": 4 }
```

| Campo | Reglas |
|---|---|
| `projectId` | Opcional: un proyecto tuyo. Si está completado, se reabre. Sin él, la tarea no pertenece a ninguno. |
| `estimatedPomodoros` | Obligatorio, 1–100. |
| `name` | Opcional, hasta 200 caracteres. Por defecto, el título del elemento. |

### Convertir en proyecto

`POST {{baseUrl}}/api/v1/week/items/{{weekItemId}}/convert-to-project`

`POST {{baseUrl}}/api/v1/goal-items/{{goalItemId}}/convert-to-project`

```json
{
  "name": "Curso de Angular",
  "tasks": [
    { "name": "Ver la clase 1", "estimatedPomodoros": 2 },
    { "name": "Hacer la kata de la clase 1", "estimatedPomodoros": 3 }
  ]
}
```

| Campo | Reglas |
|---|---|
| `tasks` | Obligatorio, de 1 a 100 tareas. Cada una con `name` (hasta 200) y `estimatedPomodoros` (1–100), ambos obligatorios. |
| `name` | Opcional, hasta 100 caracteres. Por defecto, el título del elemento. |

La estimación del proyecto es la suma de sus tareas (5 en el ejemplo). El resto de las tareas se añaden después, con `POST /projects/{id}/tasks`.

**Respuesta `200`** de ambos: el elemento, con su `projectId` o `taskId`.

**Qué validar**
- [ ] Sin estimación o con `tasks` vacío → `400`.
- [ ] Convertir en tarea sin `projectId` crea una tarea con `projectId: null`.
- [ ] Un título de más de 100 caracteres sin `name` → `400` al convertir en proyecto.
- [ ] Convertirlo dos veces, o si ya está marcado → `409`.
- [ ] Completar y reabrir el proyecto o la tarea marca y desmarca el elemento.
- [ ] Un proyecto o elemento de otro usuario → `404`.

---

## Configuración Pomodoro

Todos necesitan `Authorization: Bearer {{accessToken}}`. Cada usuario tiene su propia configuración, creada al registrarse.

El cronómetro vive en el frontend: la API guarda la configuración y el frontend la aplica.

### Ver mi configuración

`GET {{baseUrl}}/api/v1/pomodoro/settings`

**Respuesta `200`** (valores por defecto):

```json
{
  "focusMinutes": 25,
  "shortBreakMinutes": 5,
  "longBreakMinutes": 15,
  "longBreakInterval": 4,
  "autoCompleteTasks": false,
  "autoStartBreaks": false,
  "autoStartFocus": false,
  "updatedAt": "2026-12-22T01:16:31.788Z"
}
```

| Campo | Significado | Rango |
|---|---|---|
| `focusMinutes` | Duración de cada sesión de concentración | 1–300 min (hasta 5 h) |
| `shortBreakMinutes` | Descanso corto | 1–300 min |
| `longBreakMinutes` | Descanso largo | 1–300 min |
| `longBreakInterval` | Sesiones de concentración antes del descanso largo | 1–10 |
| `autoCompleteTasks` | Completar la tarea al alcanzar sus Pomodoros estimados (se aplica al registrar sesiones) | `true`/`false` |
| `autoStartBreaks` | Al terminar la concentración, el descanso empieza solo (lo hace el frontend) | `true`/`false` |
| `autoStartFocus` | Al terminar el descanso, la concentración empieza sola (lo hace el frontend) | `true`/`false` |

### Cambiar mi configuración

`PATCH {{baseUrl}}/api/v1/pomodoro/settings`

```json
{
  "focusMinutes": 50,
  "shortBreakMinutes": 10,
  "longBreakMinutes": 30,
  "longBreakInterval": 3,
  "autoCompleteTasks": true,
  "autoStartBreaks": true,
  "autoStartFocus": false
}
```

Todos los campos son opcionales; solo cambia lo que envíes.

**Qué validar**
- [ ] Un usuario nuevo tiene 25 / 5 / 15 / 4 y los tres interruptores en `false`.
- [ ] Enviar solo `{"focusMinutes": 50}` no cambia el resto.
- [ ] `300` minutos se acepta; `301` o `0` → `400`.
- [ ] `longBreakInterval` `10` se acepta; `11` o `0` → `400`.
- [ ] Cambiar la configuración de un usuario no afecta a la de otro.

---

## Ciclo Pomodoro

Todos necesitan `Authorization: Bearer {{accessToken}}`.

El ciclo son los Pomodoros que van hasta el descanso largo. La API decide en cuál está el usuario y qué descanso toca; el frontend solo lo muestra. Es independiente de las sesiones: no las lee ni las cambia, y tampoco las métricas.

El ciclo empieza de nuevo:
- Al llegar al descanso largo, se tome o se salte.
- Si entre el fin del último Pomodoro completado y el inicio del siguiente pasa **más del doble** del descanso largo (con 15 min, más de 30). El cambio de día no influye.
- Cuando el usuario lo reinicia.

### Ver el ciclo

`GET {{baseUrl}}/api/v1/pomodoro/cycle`

**Respuesta `200`:** el lugar que ocupa un Pomodoro que empiece **ahora**. Los tres endpoints devuelven lo mismo.

```json
{
  "round": 1,
  "interval": 4,
  "nextBreak": "SHORT",
  "idleLimitMinutes": 30
}
```

| Campo | Significado |
|---|---|
| `round` | Número del Pomodoro en el ciclo, de `1` a `interval` |
| `interval` | Pomodoros por ciclo (`longBreakInterval`) |
| `nextBreak` | Descanso que toca al completar ese Pomodoro: `SHORT` o `LONG` |
| `idleLimitMinutes` | Inactividad máxima sin perder el ciclo. El frontend también la usa para descartar un Pomodoro que pasa más tiempo en pausa |

El frontend lo pide al iniciar un Pomodoro y guarda `nextBreak` para cuando termine.

### Contar un Pomodoro completado

`POST {{baseUrl}}/api/v1/pomodoro/cycle/completed`

```json
{ "startedAt": "2026-12-21T18:00:00Z", "endedAt": "2026-12-21T18:32:00Z" }
```

- Se envía al completar cualquier Pomodoro, **con o sin tarea**. Si tiene tarea, su sesión se registra además en `/tasks/{{taskId}}/sessions`.
- `startedAt` es la hora en que se pulsó empezar, **sin descontar las pausas**. Por eso puede ser distinta de la de la sesión.
- Los Pomodoros interrumpidos o descartados no se envían.

**Respuesta `200`:** el ciclo para el siguiente Pomodoro. Tras el último del ciclo, `round` vuelve a `1`.

Si `endedAt` no es posterior al del último Pomodoro contado, no suma nada: así se puede reenviar si se pierde la respuesta.

**Errores**
- `400`: falta algún campo, `endedAt` no es posterior a `startedAt` o está en el futuro (se toleran 2 min de diferencia de reloj).

### Reiniciar el ciclo

`POST {{baseUrl}}/api/v1/pomodoro/cycle/reset`

Sin body. **Respuesta `200`:** el ciclo en `round: 1`. Las sesiones y las métricas no cambian.

**Qué validar**
- [ ] Un usuario nuevo está en `round: 1`.
- [ ] Con el intervalo en 4, tras completar 3 → `round: 4` y `nextBreak: "LONG"`; tras el cuarto → `round: 1`.
- [ ] Con 15 min de descanso largo, a los 30 min justos el ciclo sigue; después, `round: 1`.
- [ ] Cambiar `longBreakMinutes` a 20 → `idleLimitMinutes: 40`.
- [ ] Enviar dos veces el mismo Pomodoro → solo cuenta uno.
- [ ] Reiniciar → `round: 1`, y `GET /metrics` responde lo mismo que antes.

---

## Sesiones Pomodoro

Todos necesitan `Authorization: Bearer {{accessToken}}`. El frontend lleva el cronómetro y, cuando termina una sesión de **concentración**, la envía aquí. Los descansos no se registran.

### Registrar una sesión

`POST {{baseUrl}}/api/v1/tasks/{{taskId}}/sessions`

```json
{
  "startedAt": "2026-12-21T18:00:00Z",
  "endedAt": "2026-12-21T18:25:00Z",
  "status": "COMPLETED"
}
```

- `startedAt` y `endedAt`: fechas ISO-8601 (`Z` o con desfase, p. ej. `2026-12-21T12:00:00-06:00`).
- `status`: `COMPLETED` (llegó al final) o `INTERRUPTED` (se detuvo antes). La sesión interrumpida guarda su duración real para las métricas, pero no suma Pomodoro.

**Respuesta `201`:** la sesión y la tarea tal como queda, para refrescarla en el frontend.

```json
{
  "session": {
    "id": "8764d595-...",
    "taskId": "e38f72c9-...",
    "startedAt": "2026-12-21T18:00:00Z",
    "endedAt": "2026-12-21T18:25:00Z",
    "status": "COMPLETED",
    "durationSeconds": 1500
  },
  "task": {
    "id": "e38f72c9-...",
    "status": "IN_PROGRESS",
    "estimatedPomodoros": 2,
    "completedPomodoros": 1
  }
}
```

Efectos:
- La primera sesión de una tarea `PENDING` (completada o interrumpida) la pasa a `IN_PROGRESS`, y su proyecto también pasa a `IN_PROGRESS` si estaba `PENDING`.
- Cada sesión `COMPLETED` suma 1 a `completedPomodoros`, aunque se pase de la estimación.
- Con `autoCompleteTasks` activado, al alcanzar `estimatedPomodoros` la tarea pasa a `COMPLETED`.
- Las tareas ya completadas también aceptan sesiones: siguen `COMPLETED` y suman Pomodoros.
- Reenviar la misma sesión (misma tarea, `startedAt`, `endedAt` y `status`) devuelve `201` con la ya registrada y no suma nada. Así el frontend puede reintentar si se pierde la respuesta.

**Errores**
- `400`: falta algún campo, `status` no válido, `endedAt` no es posterior a `startedAt`, `endedAt` en el futuro (se toleran 2 min de diferencia de reloj) o la sesión dura más de 24 h.
- `404`: la tarea no existe, está eliminada o es de otro usuario.

**Qué validar**
- [ ] Primera sesión → tarea y proyecto en `IN_PROGRESS`.
- [ ] Una sesión `INTERRUPTED` no suma Pomodoro.
- [ ] Con `autoCompleteTasks: true` y estimación 2, la segunda sesión completada deja la tarea en `COMPLETED`.
- [ ] Con `autoCompleteTasks: false`, la tarea sigue `IN_PROGRESS` aunque supere la estimación.
- [ ] Registrar en una tarea completada → `201`, sigue `COMPLETED` y suma 1.
- [ ] Enviar dos veces la misma sesión → ambas `201` con el mismo `session.id`, y `completedPomodoros` sube solo 1.
- [ ] `endedAt` dentro de una hora → `400`.

### Ver las sesiones de una tarea

`GET {{baseUrl}}/api/v1/tasks/{{taskId}}/sessions`

**Respuesta `200`:** lista de sesiones (mismo formato que `session` arriba), de la más reciente a la más antigua.

**Qué validar**
- [ ] Aparecen las completadas y las interrumpidas.
- [ ] La tarea de otro usuario → `404`.

---

## Métricas

`GET {{baseUrl}}/api/v1/metrics?period=WEEK`

Header `Authorization: Bearer {{accessToken}}`. `period` (en mayúsculas): `TODAY` (por defecto), `WEEK` (de lunes a domingo), `MONTH` o `YEAR`. Es siempre el período actual, calculado con la `timezone` de tu perfil.

**Respuesta `200`:**

```json
{
  "period": "WEEK",
  "timezone": "America/El_Salvador",
  "from": "2026-12-21T00:00:00-06:00",
  "to": "2026-12-28T00:00:00-06:00",
  "completedPomodoros": 1,
  "focusMinutes": 29,
  "focusSeconds": 1740,
  "completedTasks": 1,
  "completedProjects": 0,
  "inProgressProjects": 1
}
```

| Campo | Qué cuenta |
|---|---|
| `from` / `to` | Límites del período en tu zona horaria (`to` no se incluye) |
| `completedPomodoros` | Sesiones `COMPLETED` que empezaron en el período |
| `focusSeconds` / `focusMinutes` | Tiempo de todas las sesiones del período, también las interrumpidas (minutos redondeados hacia abajo) |
| `completedTasks` | Tareas completadas en el período que siguen completadas (también las que completó su proyecto) |
| `completedProjects` | Proyectos completados en el período que siguen completados |
| `inProgressProjects` | Proyectos `IN_PROGRESS` ahora mismo (no depende del período) |

Las tareas y proyectos eliminados no cuentan; las sesiones de tareas eliminadas sí (se conservan para el historial).

**Errores:** `400` si `period` no es uno de los cuatro valores (p. ej. `week` en minúsculas).

**Qué validar**
- [ ] Sin actividad, todo en `0`.
- [ ] Una sesión completada de 25 min y una interrumpida de 4 min → `completedPomodoros: 1`, `focusMinutes: 29`.
- [ ] Completar una tarea suma en `completedTasks`; reabrirla la resta.
- [ ] Cambia tu `timezone` a `Asia/Tokyo` en el perfil → `from` termina en `+09:00`.
- [ ] `WEEK` empieza el lunes a las 00:00.

### Concentración por día

`GET {{baseUrl}}/api/v1/metrics/timeline?period=WEEK`

Header `Authorization: Bearer {{accessToken}}`. Reparte el tiempo de concentración del período en puntos: uno por día, o uno por mes con `YEAR`. `period` admite los mismos valores que las métricas; por defecto, `WEEK`.

**Respuesta `200`:**

```json
{
  "period": "WEEK",
  "timezone": "America/El_Salvador",
  "granularity": "DAY",
  "points": [
    { "date": "2026-12-21", "completedPomodoros": 1, "focusMinutes": 29, "focusSeconds": 1740 },
    { "date": "2026-12-22", "completedPomodoros": 0, "focusMinutes": 0, "focusSeconds": 0 }
  ]
}
```

- `granularity`: `DAY` o `MONTH`. `date` es el primer día de cada punto, en tu zona horaria.
- Salen todos los días del período, también los vacíos y los que aún no llegan.
- Cada sesión cuenta en el día en que empezó, así que la suma coincide con la de `GET /metrics`.

**Qué validar**
- [ ] `WEEK` devuelve 7 puntos, de lunes a domingo; `YEAR`, 12.
- [ ] Una sesión a las 23:30 cuenta en ese día, no en el siguiente.
- [ ] `?period=week` → `400`.

---

## Estimación de finalización

`GET {{baseUrl}}/api/v1/metrics/estimation`

`GET {{baseUrl}}/api/v1/metrics/estimation?projectId={{projectId}}` (solo las tareas de ese proyecto)

Header `Authorization: Bearer {{accessToken}}`. Calcula a qué hora terminarías tus tareas sin completar si empezaras ahora, encadenando Pomodoros con los descansos de tu configuración (sin descanso después del último).

**Respuesta `200`** (dos tareas con 3 y 2 Pomodoros estimados, configuración por defecto):

```json
{
  "pendingTasks": 2,
  "remainingPomodoros": 5,
  "shortBreaks": 3,
  "longBreaks": 1,
  "totalMinutes": 155,
  "timezone": "America/El_Salvador",
  "finishAt": "2026-12-21T22:05:43.737-06:00"
}
```

Fórmula (la del README):

```
n            = Σ max(0, estimatedPomodoros - completedPomodoros) de las tareas sin completar
breaks       = max(0, n - 1)
longBreaks   = floor(breaks / longBreakInterval)
shortBreaks  = breaks - longBreaks
totalMinutes = n * focusMinutes + shortBreaks * shortBreakMinutes + longBreaks * longBreakMinutes
finishAt     = ahora + totalMinutes   (en tu zona horaria)
```

- Cuentan las tareas `PENDING` e `IN_PROGRESS` no eliminadas. Una tarea que ya superó su estimación aporta 0.
- Sin trabajo pendiente: todo en `0` y `finishAt` es ahora.

**Errores:** `404` si `projectId` no existe, está eliminado o es de otro usuario.

**Qué validar**
- [ ] Sin tareas → `totalMinutes: 0`.
- [ ] 1 Pomodoro restante → 25 min, sin descansos.
- [ ] 4 Pomodoros → 3 descansos cortos y ninguno largo (115 min).
- [ ] 5 Pomodoros → 3 cortos y 1 largo (155 min).
- [ ] Cambiar `focusMinutes` en la configuración cambia la estimación.
- [ ] Completar una tarea la saca del cálculo.
