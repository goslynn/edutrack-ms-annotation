# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Responsabilidad del servicio

Annotation Service gestiona las **anotaciones** del libro de clases: registro de
anotaciones **positivas** y **negativas** vinculadas a un alumno, un docente y una
fecha, consulta filtrada y borrado logico. Al registrar una anotacion **negativa**
publica un **evento async** que Notification consume para avisar al apoderado. Schema
BD `annotation`. Path raiz `/annotation`. Implementa `BE-ANN-001..002`.

Spec fuente: `../openspec/specs/planned-services/spec.md` (+ `async-events`,
`data-persistence`, `authorization`, `api-conventions`, `error-handling`,
`request-context`).

## Stack

- Quarkus 3.35.3 + Java 21 (`quarkus-rest`, `quarkus-rest-jackson`,
  `quarkus-hibernate-orm-panache`, `quarkus-hibernate-validator`, `quarkus-flyway`,
  `quarkus-jdbc-postgresql`, `quarkus-smallrye-openapi`, `quarkus-smallrye-health`,
  `quarkus-rest-client-jackson`).
- `edutrack-ms-commons` 1.0.0 (artefacto): aporta `infrastructure.*` (security, context,
  exception, jackson, validation, persistence, discovery) y `clients.*`. **No** se
  duplica `infrastructure/` aqui.
- PostgreSQL schema `annotation` (Shared DB). Flyway gestiona el DDL; Hibernate
  `validate` en dev.

## Comandos

```bash
./mvnw quarkus:dev          # dev mode (requiere DB)
./mvnw test                 # tests unitarios (JUnit5 + Mockito, sin Quarkus ni DB)
./mvnw clean package        # build
./mvnw verify               # tests de integracion (skipITs=true por defecto)
./mvnw test -Dtest=NombreDelTest
```

## Estructura

| Paquete | Contenido |
|---|---|
| `model.entity` | `Annotation` (Panache active record, hereda `AuditableEntity` de commons), enum `AnnotationType`. |
| `model.dto` | `AnnotationRequest/Response`. Max 2 DTOs por recurso; granularidad con `@JsonView`; factory `fromEntity`. |
| `repository` | `AnnotationRepository` (`PanacheRepositoryBase`) con la query vigente filtrada. |
| `service` | `AnnotationService`, `AnnotationEventPublisher` (+ stub `LoggingAnnotationEventPublisher`), record `AnnotationEvent`. |
| `resource` | `AnnotationResource` (`/annotations`). |
| `security` | `AnnotationResourceId` (resource key `annotation.annotations`). |

## Decisiones de diseno

- **Anotacion sin tipo => `422`** (no `400`): la spec (`BE-ANN-001`) exige `422`. La
  presencia de un campo via Bean Validation produce `400` (`ConstraintViolation`), que no
  es el status pedido. Por eso `type` viaja como `String` (sin `@NotBlank`) y su validez
  es **invariante de dominio**: `AnnotationType.from(String)` lanza `DomainException(422,...)`
  ante tipo ausente o desconocido. Mismo patron que el RUT del Student Service.
- **Regla de negocio en el enum** (`AnnotationType`): `notifiesGuardian()` encapsula
  "una anotacion negativa notifica al apoderado" (`BE-ANN-002`). El servicio publica el
  evento cuando ese metodo es `true`, sin re-comparar el enum en condicionales.
- **Strategy/Adapter** (`AnnotationEventPublisher`): hoy stub de log; cuando entre
  RabbitMQ se sustituye la implementacion sin tocar el servicio. La publicacion es
  resiliente (no tumba el registro de la anotacion).
- **Factory Method** (`AnnotationEvent.negativeRegistered`, `AnnotationResponse.fromEntity`):
  el ensamble del evento/DTO vive en su tipo, no en los call sites.
- **Sin maquina de estados**: a diferencia de Student (`ACTIVE/TRANSFERRED/DELETED`), una
  anotacion tiene ciclo de vida binario (vigente / revocada). El borrado es **logico**
  (sello `deleted_at` nullable); introducir un enum de estado aqui seria sobre-ingenieria.
- **El docente NO viaja en el body**: `teacher_id` es la identidad propagada por el
  Gateway (`RequestContext.requireUserId()` => `401` si falta). Una anotacion no puede
  atribuirse a otro docente.

## Convenciones de plataforma (heredadas del monorepo)

- Identidad del request: inyectar `RequestContext` (commons). Prohibido leer cabeceras
  `X-...` a mano.
- Autorizacion: `@RequirePermission(resource = AnnotationResourceId.ANNOTATIONS, value = Permission.READ|WRITE)`.
  El `PermissionEvaluator`/`SuperUserResolver` por defecto (commons) consultan a Auth via
  `GET /auth/access`.
- Errores: `DomainException` + sugar (`ConflictException`/`NotFoundException`) con `code`
  estable `ANNOTATION.<ENTIDAD>.<CONDICION>`; el handler global (commons) los serializa al
  envelope `ErrorResponse`.
- Auditoria: `creator_user`/`updater_user` los rellena `AuditContext` (commons) desde
  `RequestContext`.

## Pendientes conocidos

- Broker RabbitMQ real + consumidor en Notification (hoy `AnnotationEventPublisher` es
  stub de log).
- Seed del grant (`annotation.annotations`) en Auth.
- Despliegue: app `edutrack-annotation` en Fly.io y entrada en `docker-compose` local.
