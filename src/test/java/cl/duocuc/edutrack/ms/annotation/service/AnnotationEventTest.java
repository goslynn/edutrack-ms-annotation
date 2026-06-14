package cl.duocuc.edutrack.ms.annotation.service;

import cl.duocuc.edutrack.ms.annotation.model.entity.Annotation;
import cl.duocuc.edutrack.ms.annotation.model.entity.AnnotationType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Tests del factory de {@link AnnotationEvent}: verifican la forma estandar del
 * evento de la spec {@code async-events} (type SCREAMING_SNAKE + id del agregado +
 * timestamp) y los campos extra que Notification necesita para avisar al apoderado.
 */
class AnnotationEventTest {

    @Test
    @DisplayName("negativeRegistered => ANNOTATION_NEGATIVE_REGISTERED con id, studentId, teacherId y timestamp")
    void negativeRegistered_hasStandardShape() {
        Annotation a = new Annotation();
        a.id = UUID.randomUUID();
        a.studentId = UUID.randomUUID();
        a.teacherId = UUID.randomUUID();
        a.type = AnnotationType.NEGATIVE;
        a.content = "No entrego la tarea reiteradamente";

        AnnotationEvent e = AnnotationEvent.negativeRegistered(a);

        assertEquals(AnnotationEvent.ANNOTATION_NEGATIVE_REGISTERED, e.type());
        assertEquals(a.id, e.annotationId());
        assertEquals(a.studentId, e.studentId());
        assertEquals(a.teacherId, e.teacherId());
        assertEquals(a.content, e.content());
        assertNotNull(e.timestamp());
    }
}
