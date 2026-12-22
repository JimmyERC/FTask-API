# Despliegue en Render

Cada merge en `main` ejecuta el workflow **CD** (`.github/workflows/cd.yml`):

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

## 2. Gmail

1. Activa la verificación en 2 pasos en la cuenta de Google.
2. **Cuenta de Google → Seguridad → Contraseñas de aplicaciones**: crea una. Sus 16 caracteres son `MAIL_PASSWORD`; el correo es `MAIL_USERNAME`.

Límite aproximado: 500 destinatarios cada 24 h (la API ya limita el reenvío de códigos a 1 por minuto).

## 3. La imagen en GHCR

El primer merge en `main` crea el paquete `ftask-api` en GHCR, privado por defecto. Elige una opción:

- **Hacerlo público (recomendado, el repo ya es público y la imagen no lleva secretos):** GitHub → tu perfil → *Packages* → `ftask-api` → *Package settings* → *Change visibility* → Public.
- **Dejarlo privado:** crea un token clásico de GitHub con permiso `read:packages` y regístralo en Render (**Settings → Registry Credentials**, usuario `JimmyERC`, registro GitHub).

## 4. Servicio web en Render

1. **New → Web Service → Existing image**: `ghcr.io/jimmyerc/ftask-api:latest` (y la credencial del paso 3 si el paquete es privado).
2. Plan **Free** y región cercana a la de Supabase.
3. **Health Check Path:** `/actuator/health`.
4. **Environment** (nunca en el repo):

   | Variable | Valor |
   |---|---|
   | `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Paso 1 |
   | `JWT_SECRET` | `openssl rand -base64 48` (guárdalo: si cambia, todas las sesiones caducan) |
   | `MAIL_USERNAME`, `MAIL_PASSWORD` | Paso 2 |
   | `SUPABASE_URL`, `SUPABASE_SECRET_KEY` | Paso 1 |
   | `SWAGGER_ENABLED` | Opcional, `true` para publicar Swagger UI |

   La imagen ya fija `SPRING_PROFILES_ACTIVE=prod`, y Render pasa el puerto en `PORT`.
5. Crea el servicio y comprueba `https://<servicio>.onrender.com/actuator/health` → `{"status":"UP"}`.

## 5. Deploy Hook en GitHub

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
  -e MAIL_USERNAME=test@example.com -e MAIL_PASSWORD=unused \
  -e JWT_SECRET="$(openssl rand -base64 48)" \
  -e SUPABASE_URL=http://host.docker.internal:54321 -e SUPABASE_SECRET_KEY="<SECRET_KEY de supabase status>" \
  ftask-api:local
```

Luego `curl http://localhost:8080/actuator/health` → `{"status":"UP"}`. Con el perfil `prod` los correos irían a Gmail, así que para probar el registro usa el perfil `dev` (`./mvnw spring-boot:run`).

## Notas

- El plan gratuito de Render duerme el servicio tras ~15 min sin peticiones; la primera petición tarda unos 30–60 s en despertarlo.
- La memoria de la JVM se ajusta al contenedor (`MaxRAMPercentage=75`) para caber en los 512 MB del plan gratuito.
