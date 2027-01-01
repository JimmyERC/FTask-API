# Despliegue

| Pieza | Dónde | Cómo se actualiza |
|---|---|---|
| **API (producción)** | Northflank | Construye el `Dockerfile` de `main` en cada merge |
| **API (respaldo)** | Render | Workflow **CD** de GitHub Actions |
| **Base de datos y fotos** | Supabase | Flyway aplica las migraciones al arrancar la API |
| **Web** | Render, [FTask-Web](https://github.com/JimmyERC/FTask-Web) | Su propio repositorio; reenvía `/api/*` a Northflank |

Northflank y el workflow **CD** (`.github/workflows/cd.yml`) trabajan por separado: Northflank **no espera** a los tests del CD, así que hay que fusionar en `main` solo con la CI en verde. El CD hace esto:

1. `./mvnw verify` (los mismos tests que la CI).
2. Construye la imagen Docker y la publica en GHCR: `ghcr.io/jimmyerc/ftask-api`, con las etiquetas `latest` y `sha-<commit>`.
3. Llama al *Deploy Hook* de Render con el digest exacto de esa imagen.

Un tag `v*` (p. ej. `v0.1.0`) publica también la imagen con su versión (`0.1.0`), sin desplegar.

Hay que montarlo **una sola vez**, siguiendo estos pasos.

## 1. Supabase en la nube

1. Crea el proyecto en <https://supabase.com> (región cercana, p. ej. `us-east-1`).
2. **Connect → Session pooler** (puerto 5432): de ahí salen `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`. La URL JDBC queda así: `jdbc:postgresql://aws-0-<region>.pooler.supabase.com:5432/postgres?sslmode=require`.
3. **Storage → New bucket** `avatars`: público, límite de 2 MB y tipos `image/png`, `image/jpeg` y `image/webp`.
4. **Project Settings → API Keys**: la *secret key* (`sb_secret_...`) es `SUPABASE_SECRET_KEY`; la URL del proyecto es `SUPABASE_URL`.

Flyway crea el esquema `ftask` y sus tablas en el primer arranque.

## 2. Gmail API

El plan gratuito de Render **bloquea la salida SMTP** (puertos 465 y 587) desde el 26/09/2025. Para no depender del hosting, en producción los correos se envían con la **Gmail API** por HTTPS. Siguen saliendo desde tu Gmail, con el mismo límite de unos 500 destinatarios cada 24 h (la API ya limita el reenvío de códigos a 1 por minuto).

Hay que hacerlo una sola vez:

1. **Proyecto:** en <https://console.cloud.google.com> crea un proyecto, p. ej. `ftask`.
2. **Activar la API:** *APIs & Services → Library* → busca **Gmail API** → *Enable*.
3. **Pantalla de consentimiento:** *Google Auth Platform* (o *APIs & Services → OAuth consent screen*):
   - Tipo **External**, nombre `FTask`, tu Gmail como correo de soporte y de contacto.
   - En *Audience*, añade tu Gmail como *test user*.
   - Después pulsa **Publish app** para pasarla a **In production**. Es importante: en modo *Testing*, Google caduca el refresh token a los 7 días y los correos dejarían de salir. No hace falta que Google verifique la app; al autorizarla tú mismo verás un aviso de "app no verificada" que puedes aceptar (*Advanced → Go to FTask*).
4. **Credenciales:** *Clients* (o *Credentials → Create credentials → OAuth client ID*):
   - Tipo **Web application**, nombre `ftask-api`.
   - En *Authorized redirect URIs* añade `https://developers.google.com/oauthplayground`.
   - Guarda el **Client ID** (`GMAIL_CLIENT_ID`) y el **Client secret** (`GMAIL_CLIENT_SECRET`).
5. **Refresh token**, con el OAuth Playground (<https://developers.google.com/oauthplayground>):
   1. Pulsa el engranaje ⚙️, marca **Use your own OAuth credentials** y pega el Client ID y el Client secret.
   2. En *Step 1*, escribe el scope `https://www.googleapis.com/auth/gmail.send` y pulsa **Authorize APIs**. Entra con la misma cuenta de `MAIL_USERNAME` y acepta.
   3. En *Step 2*, pulsa **Exchange authorization code for tokens** y copia el **Refresh token** (`GMAIL_REFRESH_TOKEN`).

El scope `gmail.send` solo permite **enviar**: la API no puede leer tu correo.

| Variable | Valor |
|---|---|
| `MAIL_USERNAME` | Tu Gmail (es el remitente y debe ser la cuenta que autorizaste) |
| `GMAIL_CLIENT_ID` | Paso 4 |
| `GMAIL_CLIENT_SECRET` | Paso 4 |
| `GMAIL_REFRESH_TOKEN` | Paso 5 |

`MAIL_PASSWORD` (la contraseña de aplicación) ya no hace falta en producción. Solo se usa si vuelves a SMTP con `MAIL_TRANSPORT=smtp`, por ejemplo en un plan de pago.

Si algún día los correos dejan de salir y el log dice `Google refused the Gmail refresh token`, el token se revocó (por ejemplo, al cambiar la contraseña de Google): repite el paso 5 y actualiza `GMAIL_REFRESH_TOKEN` en Northflank y en Render.

## 3. Servicio en Northflank (producción)

1. Crea un proyecto y, dentro, un **Combined service** (construye y ejecuta) conectado al repositorio `FTask-API`, rama `main`.
2. **Build:** `Dockerfile` en la raíz del repositorio.
3. **Puerto:** `8080`, HTTP y público.
4. **Variables de entorno** (nunca en el repo):

   | Variable | Valor |
   |---|---|
   | `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Paso 1 |
   | `JWT_SECRET` | `openssl rand -base64 48` (guárdalo: si cambia, todas las sesiones caducan) |
   | `MAIL_USERNAME`, `GMAIL_CLIENT_ID`, `GMAIL_CLIENT_SECRET`, `GMAIL_REFRESH_TOKEN` | Paso 2 |
   | `SUPABASE_URL`, `SUPABASE_SECRET_KEY` | Paso 1 |
   | `SWAGGER_ENABLED` | Opcional, `true` para publicar Swagger UI |

   La imagen ya fija `SPRING_PROFILES_ACTIVE=prod`.
5. Comprueba `https://<dominio de Northflank>/actuator/health` → `{"status":"UP"}`.
6. En la web, apunta la regla `/api/*` a ese dominio (está en el README de FTask-Web).

Para saber qué versión está en marcha, mira el commit en **Currently deployed**, en la página del servicio.

Los pasos 4 a 6 solo hacen falta para el respaldo en Render.

## 4. La imagen en GHCR

El primer merge en `main` crea el paquete `ftask-api` en GHCR, privado por defecto. Elige una opción:

- **Hacerlo público (recomendado, el repo ya es público y la imagen no lleva secretos):** GitHub → tu perfil → *Packages* → `ftask-api` → *Package settings* → *Change visibility* → Public.
- **Dejarlo privado:** crea un token clásico de GitHub con permiso `read:packages` y regístralo en Render (**Settings → Registry Credentials**, usuario `JimmyERC`, registro GitHub).

## 5. Servicio de respaldo en Render

1. **New → Web Service → Existing image**: `ghcr.io/jimmyerc/ftask-api:latest` (y la credencial del paso 4 si el paquete es privado).
2. Plan **Free** y región cercana a la de Supabase.
3. **Health Check Path:** `/actuator/health`.
4. **Environment:** las mismas variables que en Northflank, incluido el mismo `JWT_SECRET` para que las sesiones sirvan en ambos. Render pasa el puerto en `PORT`.
5. Crea el servicio y comprueba `https://<servicio>.onrender.com/actuator/health` → `{"status":"UP"}`.

## 6. Deploy Hook en GitHub

1. Render → el servicio → **Settings → Deploy Hook**: copia la URL.
2. GitHub → repo → **Settings → Secrets and variables → Actions → New repository secret**: `RENDER_DEPLOY_HOOK_URL` con esa URL.
3. (Opcional) **Settings → Environments → production**: el job de deploy ya usa ese entorno, así que puedes exigir tu aprobación antes de cada despliegue.

Sin ese secret, el workflow publica la imagen y avisa de que se salta el deploy.

## Probar la imagen en local

Contra el Supabase local (`supabase start`):

```bash
docker build -t ftask-api:local .
```

```bash
docker run --rm -p 8080:8080 \
  -e DB_URL=jdbc:postgresql://host.docker.internal:54322/postgres -e DB_USERNAME=postgres -e DB_PASSWORD=postgres \
  -e MAIL_USERNAME=test@example.com -e MAIL_TRANSPORT=smtp \
  -e JWT_SECRET="$(openssl rand -base64 48)" \
  -e SUPABASE_URL=http://host.docker.internal:54321 -e SUPABASE_SECRET_KEY="<SECRET_KEY de supabase status>" \
  ftask-api:local
```

Luego `curl http://localhost:8080/actuator/health` → `{"status":"UP"}`. Con `MAIL_TRANSPORT=smtp` y sin contraseña los correos no saldrían, así que para probar el registro usa el perfil `dev` (`./mvnw spring-boot:run`).

## Notas

- Northflank no duerme el servicio. Tras un reinicio, la API tarda unos 3 minutos en arrancar.
- El plan gratuito de Render sí duerme el servicio tras ~15 min sin peticiones; la primera petición tarda unos 30–60 s en despertarlo.
- La memoria de la JVM se ajusta al contenedor (`MaxRAMPercentage=75`) para caber en los 512 MB del plan gratuito.
