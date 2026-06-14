package cl.duocuc.edutrack.ms.annotation.service;

import cl.duocuc.edutrack.ms.annotation.model.entity.Annotation;
import cl.duocuc.edutrack.ms.annotation.model.entity.AnnotationType;
import cl.duocuc.edutrack.ms.annotation.repository.AnnotationRepository;
import cl.duocuc.edutrack.ms.infrastructure.exception.DomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests del {@link AnnotationService}. Atomicos: el {@link AnnotationRepository} y
 * el {@link AnnotationEventPublisher} estan mockeados (sin Quarkus, sin DB), de modo
 * que se prueba la logica de dominio: el status {@code 422} que la spec exige para
 * "anotacion sin tipo" ({@code BE-ANN-001}) y que SOLO una anotacion negativa
 * publica el evento async ({@code BE-ANN-002}).
 */
class AnnotationServiceTest {

    private AnnotationRepository annotationRepository;
    private AnnotationEventPublisher eventPublisher;
    private AnnotationService service;

    private final UUID studentId = UUID.randomUUID();
    private final UUID teacherId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        annotationRepository = mock(AnnotationRepository.class);
        eventPublisher = mock(AnnotationEventPublisher.class);
        service = new AnnotationService();
        service.annotationRepository = annotationRepository;
        service.eventPublisher = eventPublisher;
    }

    /** Hace que persist() asigne un id a la anotacion (como haria Hibernate). */
    private void persistAssignsId() {
        doAnswer(inv -> {
            Annotation a = inv.getArgument(0);
            a.id = UUID.randomUUID();
            return null;
        }).when(annotationRepository).persist(any(Annotation.class));
    }

    private Annotation annotation(AnnotationType type) {
        Annotation a = new Annotation();
        a.id = UUID.randomUUID();
        a.studentId = studentId;
        a.teacherId = teacherId;
        a.type = type;
        a.content = "Texto de la anotacion";
        a.date = LocalDate.now();
        return a;
    }

    private AnnotationEvent capturePublished() {
        ArgumentCaptor<AnnotationEvent> captor = ArgumentCaptor.forClass(AnnotationEvent.class);
        verify(eventPublisher).publish(captor.capture());
        return captor.getValue();
    }

    // ── Alta ─────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Alta positiva: persiste POSITIVE, vincula alumno/docente y NO publica evento")
    void create_positive_persistsNoEvent() {
        persistAssignsId();

        Annotation a = service.create(studentId, teacherId, "POSITIVE", "Excelente disertacion",
                LocalDate.of(2026, 6, 14));

        assertEquals(AnnotationType.POSITIVE, a.type);
        assertEquals(studentId, a.studentId);
        assertEquals(teacherId, a.teacherId);
        assertEquals("Excelente disertacion", a.content);
        assertEquals(LocalDate.of(2026, 6, 14), a.date);
        verify(annotationRepository).persist(a);
        verify(eventPublisher, never()).publish(any());
    }

    @Test
    @DisplayName("Alta negativa: persiste NEGATIVE y publica ANNOTATION_NEGATIVE_REGISTERED (BE-ANN-002)")
    void create_negative_persistsAndPublishes() {
        persistAssignsId();

        Annotation a = service.create(studentId, teacherId, "NEGATIVE", "No entrego la tarea", null);

        assertEquals(AnnotationType.NEGATIVE, a.type);
        verify(annotationRepository).persist(a);

        AnnotationEvent event = capturePublished();
        assertEquals(AnnotationEvent.ANNOTATION_NEGATIVE_REGISTERED, event.type());
        assertEquals(a.id, event.annotationId());
        assertEquals(studentId, event.studentId());
        assertEquals(teacherId, event.teacherId());
    }

    @Test
    @DisplayName("Alta sin date: la fecha por defecto es hoy")
    void create_nullDate_defaultsToToday() {
        persistAssignsId();

        Annotation a = service.create(studentId, teacherId, "POSITIVE", "Buen trabajo", null);

        assertEquals(LocalDate.now(), a.date);
    }

    @Test
    @DisplayName("Alta sin tipo (null) => 422 y no persiste ni publica (BE-ANN-001)")
    void create_nullType_unprocessable() {
        DomainException ex = assertThrows(DomainException.class,
                () -> service.create(studentId, teacherId, null, "Texto", null));

        assertEquals(422, ex.status());
        verify(annotationRepository, never()).persist(any(Annotation.class));
        verify(eventPublisher, never()).publish(any());
    }

    @Test
    @DisplayName("Alta con tipo desconocido => 422 y no persiste ni publica")
    void create_unknownType_unprocessable() {
        DomainException ex = assertThrows(DomainException.class,
                () -> service.create(studentId, teacherId, "NEUTRAL", "Texto", null));

        assertEquals(422, ex.status());
        verify(annotationRepository, never()).persist(any(Annotation.class));
        verify(eventPublisher, never()).publish(any());
    }

    // ── Listado / lectura ────────────────────────────────────────────────────

    @Test
    @DisplayName("list delega en la query filtrada del repositorio (alumno + tipo)")
    void list_delegatesToRepository() {
        Annotation a = annotation(AnnotationType.POSITIVE);
        when(annotationRepository.list(studentId, AnnotationType.POSITIVE)).thenReturn(List.of(a));

        assertEquals(List.of(a), service.list(studentId, AnnotationType.POSITIVE));
        verify(annotationRepository).list(studentId, AnnotationType.POSITIVE);
    }

    @Test
    @DisplayName("findById de un id inexistente => 404")
    void findById_missing_notFound() {
        UUID id = UUID.randomUUID();
        when(annotationRepository.findByIdOptional(id)).thenReturn(Optional.empty());

        DomainException ex = assertThrows(DomainException.class, () -> service.findById(id));
        assertEquals(404, ex.status());
    }

    // ── Borrado logico ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("Borrado logico: sella deleted_at y no publica evento")
    void delete_softDeletes() {
        Annotation a = annotation(AnnotationType.NEGATIVE);
        when(annotationRepository.findByIdOptional(a.id)).thenReturn(Optional.of(a));

        service.delete(a.id);

        assertNotNull(a.deletedAt, "se sella deleted_at");
        verify(eventPublisher, never()).publish(any());
    }

    @Test
    @DisplayName("Borrar una anotacion ya borrada => 409")
    void delete_alreadyDeleted_conflict() {
        Annotation a = annotation(AnnotationType.POSITIVE);
        a.deletedAt = java.time.Instant.now();
        when(annotationRepository.findByIdOptional(a.id)).thenReturn(Optional.of(a));

        DomainException ex = assertThrows(DomainException.class, () -> service.delete(a.id));
        assertEquals(409, ex.status());
    }

    @Test
    @DisplayName("Borrar una anotacion inexistente => 404")
    void delete_missing_notFound() {
        UUID id = UUID.randomUUID();
        when(annotationRepository.findByIdOptional(id)).thenReturn(Optional.empty());

        DomainException ex = assertThrows(DomainException.class, () -> service.delete(id));
        assertEquals(404, ex.status());
    }
}
