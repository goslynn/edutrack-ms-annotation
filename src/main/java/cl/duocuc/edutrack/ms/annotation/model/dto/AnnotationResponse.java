package cl.duocuc.edutrack.ms.annotation.model.dto;

import cl.duocuc.edutrack.ms.annotation.model.entity.Annotation;
import cl.duocuc.edutrack.ms.annotation.model.entity.AnnotationType;
import cl.duocuc.edutrack.ms.infrastructure.jackson.Views;
import com.fasterxml.jackson.annotation.JsonView;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Response unico del recurso anotacion. Los campos base viajan en todas las vistas
 * (default {@code Views.Base}); los timestamps de auditoria y la marca de borrado solo
 * en vistas {@code Detailed}/{@code Admin}.
 */
@Schema(description = "Representacion de una anotacion.")
public record AnnotationResponse(
        @Schema(description = "UUID de la anotacion") UUID id,
        @Schema(description = "Alumno anotado") UUID studentId,
        @Schema(description = "Docente autor") UUID teacherId,
        @Schema(description = "Tipo de la anotacion") AnnotationType type,
        String content,
        @Schema(description = "Fecha de la anotacion") LocalDate date,

        @JsonView({Views.Detailed.class, Views.Admin.class}) Instant createdAt,
        @JsonView({Views.Detailed.class, Views.Admin.class}) Instant updatedAt,
        @JsonView({Views.Detailed.class, Views.Admin.class}) Instant deletedAt
) {

    /** Factory canonico: la instanciacion del DTO vive aqui, no en los call sites. */
    public static AnnotationResponse fromEntity(Annotation a) {
        return new AnnotationResponse(
                a.id, a.studentId, a.teacherId, a.type, a.content, a.date,
                a.createdAt, a.updatedAt, a.deletedAt);
    }
}
