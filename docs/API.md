# FTask API — guía de endpoints y pruebas

Referencia de todos los endpoints de la API y cómo probarlos. Se actualiza en el mismo PR de cada funcionalidad.

## Índice

- [Antes de empezar](#antes-de-empezar)
- [Formato de errores](#formato-de-errores)
- [Autenticación](#autenticación)
- [Usuario y perfil](#usuario-y-perfil)
- [Proyectos](#proyectos)
- [Tareas](#tareas)
- [Tareas de la semana](#tareas-de-la-semana)
- [Configuración Pomodoro](#configuración-pomodoro)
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
| `weekItemId` | `id` de una tarea de la semana |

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
  "createdAt": "2026-12-21T18:00:00Z",
  "updatedAt": "2026-12-21T18:00:00Z",
  "completedAt": null
}
```

**Qué validar**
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

Todos necesitan `Authorization: Bearer {{accessToken}}`. Una tarea siempre pertenece a un proyecto tuyo; la tarea o el proyecto de otro usuario responden `404`.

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
  "createdAt": "2026-12-22T01:04:09.357Z",
  "updatedAt": "2026-12-22T01:04:09.357Z",
  "completedAt": null
}
```

**Qué validar**
- [ ] Una tarea nueva empieza en `PENDING` con `completedPomodoros: 0`.
- [ ] Sin `estimatedPomodoros` → se guarda `1`. Con `0` o `101` → `400`.
- [ ] Crear una tarea en un proyecto `COMPLETED` lo reabre (vuelve a `PENDING`, o a `IN_PROGRESS` si alguna tarea tiene Pomodoros).
- [ ] En un proyecto de otro usuario o eliminado → `404`.

### Listar las tareas de un proyecto

`GET {{baseUrl}}/api/v1/projects/{{projectId}}/tasks`

`GET {{baseUrl}}/api/v1/projects/{{projectId}}/tasks?status=PENDING`

En orden de creación. Filtro opcional `status`.

### Listar todas mis tareas

`GET {{baseUrl}}/api/v1/tasks`

`GET {{baseUrl}}/api/v1/tasks?status=IN_PROGRESS`

Tareas de todos tus proyectos, en orden de creación. Útil para ver qué tienes pendiente sin entrar proyecto por proyecto.

**Qué validar**
- [ ] No aparecen tareas de otros usuarios ni de proyectos eliminados.
- [ ] `?status=DONE` → `400`.

### Ver una tarea

`GET {{baseUrl}}/api/v1/tasks/{{taskId}}`

### Editar una tarea

`PATCH {{baseUrl}}/api/v1/tasks/{{taskId}}`

```json
{ "name": "Diseñar el esquema", "description": "", "estimatedPomodoros": 6 }
```

Los tres campos son opcionales; solo cambia lo que envíes. `"description": ""` borra la descripción.

**Qué validar**
- [ ] Enviar solo `estimatedPomodoros` conserva nombre y descripción.
- [ ] `"estimatedPomodoros": 0` o `"name": "  "` → `400`.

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
      "createdAt": "2026-12-21T15:04:09.357Z"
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

**Errores**
- `400`: falta algún campo, `status` no válido, `endedAt` no es posterior a `startedAt`, `endedAt` en el futuro (se toleran 2 min de diferencia de reloj) o la sesión dura más de 24 h.
- `404`: la tarea no existe, está eliminada o es de otro usuario.

**Qué validar**
- [ ] Primera sesión → tarea y proyecto en `IN_PROGRESS`.
- [ ] Una sesión `INTERRUPTED` no suma Pomodoro.
- [ ] Con `autoCompleteTasks: true` y estimación 2, la segunda sesión completada deja la tarea en `COMPLETED`.
- [ ] Con `autoCompleteTasks: false`, la tarea sigue `IN_PROGRESS` aunque supere la estimación.
- [ ] Registrar en una tarea completada → `201`, sigue `COMPLETED` y suma 1.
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
