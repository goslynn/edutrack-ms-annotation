package cl.duocuc.edutrack.ms.annotation.service;

import cl.duocuc.edutrack.ms.annotation.model.entity.Annotation;

import java.time.Instant;
import java.util.UUID;

/**
 * Evento de dominio que Annotation publica al registrar una anotacion negativa
 * (contrato de la spec {@code async-events}, {@code BE-ANN-002}). Forma estandar:
 * {@code type} (SCREAMING_SNAKE), el identificador del agregado
 * ({@code annotationId}) y {@code timestamp} (UTC), mas los campos que Notification
 * necesita para avisar al apoderado ({@code studentId} para resolver el apoderado,
 * {@code teacherId} y {@code content} para el cuerpo del mensaje).
 *
 * <p>El <b>factory</b> estatico confina el ensamble (tipo + timestamp + extraccion de
 * campos de la entidad) al propio record; los call sites nunca construyen el evento a
 * mano.</p>
 *
 * @param type         tipo del evento ({@link #ANNOTATION_NEGATIVE_REGISTERED})
 * @param annotationId id de la anotacion afectada (agregado)
 * @param studentId    alumno anotado (para resolver el apoderado destinatario)
 * @param teacherId    docente autor
 * @param content      texto de la anotacion
 * @param timestamp    instante del evento (ISO-8601 UTC)
 */
public record AnnotationEvent(
        String type,
        UUID annotationId,
        UUID studentId,
        UUID teacherId,
        String content,
        Instant timestamp
) {

    public static final String ANNOTATION_NEGATIVE_REGISTERED = "ANNOTATION_NEGATIVE_REGISTERED";

    /**
     * {@code {type:"ANNOTATION_NEGATIVE_REGISTERED", annotationId, studentId,
     * teacherId, content, timestamp}} a partir de la anotacion negativa registrada.
     */
    public static AnnotationEvent negativeRegistered(Annotation a) {
        return new AnnotationEvent(ANNOTATION_NEGATIVE_REGISTERED, a.id, a.studentId,
                a.teacherId, a.content, Instant.now());
    }
}
