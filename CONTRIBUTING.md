# Guía de contribución

Este documento explica cómo se trabaja en **FTask API**: cómo se nombran las ramas, cómo se escriben los commits y qué pasos sigue un cambio hasta llegar a producción.

---

## 1. Flujo de ramas

| Rama | Propósito | ¿Quién escribe en ella? |
|---|---|---|
| `main` | Producción. Cada merge se despliega automáticamente en Northflank (y en el respaldo de Render). | Solo PRs desde `development`. |
| `development` | Integración. Aquí se juntan las funcionalidades terminadas. Es la rama por defecto. | Solo PRs desde ramas de trabajo. |
| `feature/*`, `fix/*`, … | Ramas de trabajo, una por issue. Se borran al fusionarse. | Commits directos. |

`main` y `development` están **protegidas**: no se puede hacer push directo, borrarlas ni forzar push (`--force`). Todo cambio entra mediante un Pull Request.

```
feature/12-user-registration ──PR──▶ development ──PR (release)──▶ main ──▶ Northflank
```

1. Toda rama de trabajo nace de `development` actualizado.
2. Al terminar, vuelve a `development` mediante un PR.
3. Cuando `development` reúne un conjunto estable de cambios, se abre un PR de `development` a `main` (una *release*) y se etiqueta la versión (`v0.1.0`).

---

## 2. Nombres de ramas

Formato: `<tipo>/<número-de-issue>-<descripción-corta>`, en minúsculas y con guiones (*kebab-case*). Si no hay issue, se omite el número.

| Prefijo | Cuándo usarlo | Ejemplo |
|---|---|---|
| `feature/` | Nueva funcionalidad o cambio de comportamiento de la API. | `feature/12-user-registration` |
| `fix/` | Corregir algo que no funciona como debería (un bug). | `fix/27-task-status-on-reopen` |
| `chore/` | Mantenimiento que no cambia el comportamiento: dependencias, configuración, herramientas. | `chore/local-env-and-testing` |
| `docs/` | Solo documentación. | `docs/contributing` |
| `ci/` | Pipelines de CI/CD (GitHub Actions, despliegue). | `ci/maven-verify` |

---

## 3. Commits

### Commits atómicos

Un commit atómico contiene **un solo cambio lógico**, que se puede describir en una frase sin usar "y". Además, el proyecto debe compilar y los tests deben pasar después de cada commit.

- ✅ `feat(user): add registration use case`
- ❌ `feat: add registration, fix typo in README and update dependencies`. Son tres cambios, así que van en tres commits.

### Formato: Conventional Commits

```
<tipo>(<ámbito>): <descripción>
```

- **tipo**: qué clase de cambio es (tabla de abajo).
- **ámbito** (opcional): la parte del proyecto afectada, por ejemplo `user`, `task`, `project`, `pomodoro`, `shared`, `deps`.
- **descripción**: en inglés, en imperativo y en minúsculas, sin punto final. Debe completar la frase *"If applied, this commit will…"*.

| Tipo | Uso | Ejemplo |
|---|---|---|
| `feat` | Nueva funcionalidad. | `feat(task): add endpoint to reopen a task` |
| `fix` | Corrección de un bug. | `fix(task): keep project IN_PROGRESS when task reopens` |
| `test` | Añadir o corregir tests. | `test(user): cover duplicated email on registration` |
| `refactor` | Cambiar el código sin cambiar su comportamiento. | `refactor(project): extract status rules to domain` |
| `docs` | Documentación. | `docs(readme): document local setup` |
| `chore` | Mantenimiento, configuración o dependencias. | `chore(deps): add testcontainers` |
| `build` | Sistema de construcción (Maven, Docker). | `build: add multi-stage Dockerfile` |
| `ci` | Pipelines de CI/CD. | `ci: run maven verify on pull requests` |
| `perf` | Mejora de rendimiento. | `perf(metrics): index pomodoro sessions by started_at` |

---

## 4. Pull Requests

- **Origen**: la rama de trabajo. **Destino**: `development`, la rama por defecto.
- **Título**: en formato Conventional Commit, por ejemplo `feat(user): user registration`.
- **Descripción**: se rellena la plantilla, que aparece automáticamente al abrir el PR. Debe incluir `Closes #N` para que el issue se cierre al fusionar.
- **Método de merge**: *Create a merge commit*, el único habilitado. Conserva los commits atómicos en el historial.
- Al fusionar, GitHub borra la rama remota. La local se borra con:

  ```bash
  git switch development
  git pull
  git branch -d feature/12-user-registration
  ```

---

## 5. Definición de terminado

Un cambio está terminado cuando:

1. El issue está en *In progress* y la rama se creó desde `development`.
2. Los cambios se revisaron **antes de cada commit** y los commits son atómicos y siguen Conventional Commits.
3. Si cambia la base de datos, incluye su migración de Flyway.
4. Los tests pasan en local: `./mvnw verify`.
5. La colección de Postman está actualizada y sus tests pasan contra el entorno `local`.
6. La rama completa se revisó **antes de abrir el PR** y se aplicaron las correcciones.
7. El PR apunta a `development`, usa la plantilla, incluye `Closes #N` y la CI está en verde.
8. Tras el merge, el issue pasa a *Done* automáticamente.
