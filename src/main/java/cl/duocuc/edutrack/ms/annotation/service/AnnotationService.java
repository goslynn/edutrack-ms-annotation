package cl.duocuc.edutrack.ms.annotation.service;

import cl.duocuc.edutrack.ms.annotation.model.entity.Annotation;
import cl.duocuc.edutrack.ms.annotation.model.entity.AnnotationType;
import cl.duocuc.edutrack.ms.annotation.repository.AnnotationRepository;
import cl.duocuc.edutrack.ms.infrastructure.exception.ConflictException;
import cl.duocuc.edutrack.ms.infrastructure.exception.DomainException;
import cl.duocuc.edutrack.ms.infrastructure.exception.NotFoundException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Logica de dominio de anotaciones: alta (con tipo valido), listado filtrado,
 * lectura y borrado logico. Una anotacion <b>negativa</b> publica, al registrarse, el
 * evento async que Notification consume para avisar al apoderado ({@code BE-ANN-002}).
 *
 * <p>Colaboradores inyectados por campo (visibilidad de paquete) para permitir tests
 * unitarios planos con Mockito sin arrancar Quarkus.</p>
 */
@ApplicationScoped
public class AnnotationService {

    @Inject
    AnnotationRepository annotationRepository;

    @Inject
    AnnotationEventPublisher eventPublisher;

    /**
     * Registra una anotacion. El {@code rawType} se valida como invariante de dominio
     * ({@link AnnotationType#from}: ausente/desconocido ⇒ {@code 422}, {@code BE-ANN-001}).
     * La fecha por defecto es hoy. Si el tipo {@link AnnotationType#notifiesGuardian()
     * notifica al apoderado} (negativa), se publica el evento async.
     *
     * @param studentId alumno anotado
     * @param teacherId docente autor (identidad propagada por el Gateway)
     * @param rawType   tipo recibido en el request (texto)
     * @param content   texto de la anotacion
     * @param date      fecha de la anotacion; {@code null} ⇒ hoy
     * @throws DomainException ({@code 422}) si la anotacion no trae un tipo valido
     */
    @Transactional
    public Annotation create(UUID studentId, UUID teacherId, String rawType, String content, LocalDate date) {
        AnnotationType type = AnnotationType.from(rawType);

        Annotation annotation = new Annotation();
        annotation.studentId = studentId;
        annotation.teacherId = teacherId;
        annotation.type = type;
        annotation.content = content;
        annotation.date = date != null ? date : LocalDate.now();
        annotationRepository.persist(annotation);

        if (type.notifiesGuardian()) {
            eventPublisher.publish(AnnotationEvent.negativeRegistered(annotation));
        }
        return annotation;
    }

    /**
     * Listado de anotaciones vigentes, con filtros opcionales por alumno y tipo
     * ({@code null} = sin filtrar por ese campo).
     */
    public List<Annotation> list(UUID studentId, AnnotationType type) {
        return annotationRepository.list(studentId, type);
    }

    /** Busca por id o lanza {@code 404}. Devuelve tambien anotaciones borradas. */
    public Annotation findById(UUID id) {
        return annotationRepository.findByIdOptional(id)
                .orElseThrow(() -> new NotFoundException("ANNOTATION.ANNOTATION.NOT_FOUND",
                        "Anotacion no encontrada").with("id", id));
    }

    /**
     * Borrado logico: sella {@code deletedAt} preservando la fila. La anotacion deja de
     * aparecer en el listado de vigentes.
     *
     * @throws ConflictException ({@code 409}) si la anotacion ya estaba borrada
     */
    @Transactional
    public void delete(UUID id) {
        Annotation annotation = findById(id);
        if (annotation.deletedAt != null) {
            throw new ConflictException("ANNOTATION.ANNOTATION.ALREADY_DELETED",
                    "La anotacion ya esta eliminada").with("id", id);
        }
        annotation.deletedAt = Instant.now();
    }
}
