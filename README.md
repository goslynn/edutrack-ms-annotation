# Annotation Service — EduTrack

Microservicio de **anotaciones del libro de clases**: registra anotaciones positivas y negativas vinculadas a un alumno, un docente y una fecha. Una anotación negativa publica un evento asíncrono que Notification consume para avisar al apoderado.

- **Path raíz (Gateway):** `/annotation`
- **Schema BD:** `annotation` (PostgreSQL compartido)
- **App Fly.io:** `edutrack-annotation`
- **Specs:** `BE-ANN-001` (alta con tipo), `BE-ANN-002` (evento negativa)

---

## Requisitos previos

- Java 21
- Maven Wrapper incluido (`./mvnw`)
- PostgreSQL accesible con el schema `annotation` y el usuario `annotation_user`
- `edutrack-ms-commons:1.0.0` instalado en el repositorio Maven local (ver abajo)

### Instalar commons

```bash
# Desde la raíz del monorepo
cd ../commons
./mvnw install -DskipTests
```

---

## Levantar en desarrollo

```bash
./mvnw quarkus:dev
```

Arranca en `http://localhost:8080` con hot reload. Hibernate corre en modo `validate` (verifica que el mapeo JPA cuadre con el DDL de Flyway). Flyway migra automáticamente al iniciar.

Variables de entorno opcionales (tienen defaults para dev):

| Variable | Default | Descripción |
|---|---|---|
| `DB_HOST` | `localhost` | Host PostgreSQL |
| `DB_PORT` | `5432` | Puerto PostgreSQL |
| `DB_NAME` | `edutrack` | Base de datos |
| `DB_USER` | `annotation_user` | Usuario del schema `annotation` |
| `DB_PASSWORD` | `annotation_pass` | Contraseña |

---

## API

| Verbo | Path | Permiso requerido | Descripción |
|---|---|---|---|
| `GET` | `/annotation/annotations` | `READ` | Lista vigentes. Filtros: `?studentId=&type=` |
| `POST` | `/annotation/annotations` | `WRITE` | Registra anotación (`teacherId` = identidad del Gateway) |
| `GET` | `/annotation/annotations/{id}` | `READ` | Obtiene una por UUID |
| `DELETE` | `/annotation/annotations/{id}` | `WRITE` | Borrado lógico (sella `deleted_at`) |
| `GET` | `/annotation/meta/resources` | público | Catálogo de resource keys del servicio |

Los permisos son Unix-style sobre el recurso `annotation.annotations` (ver [autorización](#autorización)).

**Swagger UI** disponible en dev: `http://localhost:8080/annotation/q/swagger-ui`

### Body del POST

```json
{
  "studentId": "uuid-del-alumno",
  "type": "POSITIVE | NEGATIVE",
  "content": "Texto de la anotación (máx. 1000 chars)",
  "date": "2026-06-17"
}
```

`teacherId` **no va en el body** — se toma de `X-User-Id` (cabecera interna del Gateway).  
`date` es opcional; si se omite, se usa la fecha de hoy.  
`type` ausente o inválido responde `422` (no `400`).

---

## Base de datos

Flyway gestiona el DDL. La migración inicial (`V1__schema.sql`) crea:

```sql
annotation.annotations (
    id              UUID PK,
    student_id      UUID NOT NULL,
    teacher_id      UUID NOT NULL,
    type            VARCHAR(10) CHECK IN ('POSITIVE','NEGATIVE'),
    content         VARCHAR(1000) NOT NULL,
    annotation_date DATE NOT NULL,
    deleted_at      TIMESTAMPTZ,      -- null = vigente
    created_at      TIMESTAMPTZ NOT NULL,
    updated_at      TIMESTAMPTZ NOT NULL,
    creator_user    UUID NOT NULL,
    updater_user    UUID NOT NULL
)
```

El borrado es **lógico**: `DELETE /annotations/{id}` sella `deleted_at` y la fila persiste. Las queries de listado filtran `deleted_at IS NULL`.

---

## Autorización

El API Gateway propaga la identidad autenticada como cabeceras internas — el servicio nunca ve el JWT:

- `X-User-Id` → UUID del usuario autenticado
- `X-User-Roles` → roles asignados

`@RequirePermission(resource = "annotation.annotations", value = Permission.READ|WRITE)` en cada endpoint llama a `GET /auth/access` en Auth Service para evaluar si el usuario tiene el permiso Unix-style.

El grant `annotation.annotations` debe estar sembrado en Auth para que los endpoints respondan en lugar de `403`.

---

## Evento asíncrono

Al registrar una anotación **negativa**, el servicio publica:

```json
{
  "type": "ANNOTATION_NEGATIVE_REGISTERED",
  "annotationId": "uuid",
  "studentId": "uuid",
  "teacherId": "uuid",
  "content": "...",
  "timestamp": "2026-06-17T..."
}
```

Hoy la implementación es un **stub de log** (`LoggingAnnotationEventPublisher`). La interfaz `AnnotationEventPublisher` es el punto de extensión: cuando entre RabbitMQ se añade la implementación AMQP sin tocar `AnnotationService`. La publicación es resiliente: un fallo del broker no cancela el registro de la anotación.

---

## Tests

```bash
# Unitarios (JUnit 5 + Mockito, sin Quarkus ni DB)
./mvnw test

# Un solo test
./mvnw test -Dtest=AnnotationServiceTest

# Integración (deshabilitados por defecto)
./mvnw verify -DskipITs=false
```

Los tests unitarios prueban la lógica de dominio: el `422` ante tipo ausente/inválido (`BE-ANN-001`), que solo una negativa publica el evento (`BE-ANN-002`), y el borrado lógico.

---

## Build y empaquetado

```bash
./mvnw clean package
java -jar target/quarkus-app/quarkus-run.jar
```

La imagen Docker JVM está en `src/main/docker/Dockerfile.jvm`.

---

## Pendientes

- Implementar `AnnotationEventPublisher` con RabbitMQ real y consumidor en Notification.
- Sembrar el grant `annotation.annotations` en Auth.
- Registrar en `docker-compose` del monorepo y crear app `edutrack-annotation` en Fly.io.
