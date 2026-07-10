package cl.duocuc.edutrack.ms.annotation.service;

import cl.duocuc.edutrack.ms.annotation.model.entity.Annotation;
import cl.duocuc.edutrack.ms.annotation.model.entity.AnnotationType;
import cl.duocuc.edutrack.ms.clients.NotificationClient;
import cl.duocuc.edutrack.ms.clients.StudentClient;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests del publisher que resuelve el apoderado en Student y entrega a Notification via
 * los clients de commons (reemplazo del stub de log): verifican la resolucion del
 * destinatario (email en el payload), el filtrado de apoderados sin email y la
 * resiliencia ante fallos de transporte.
 */
@ExtendWith(MockitoExtension.class)
class NotificationClientAnnotationEventPublisherTest {

    @Mock
    StudentClient students;

    @Mock
    NotificationClient notifications;

    @InjectMocks
    NotificationClientAnnotationEventPublisher publisher;

    private Annotation negative() {
        Annotation a = new Annotation();
        a.id = UUID.randomUUID();
        a.studentId = UUID.randomUUID();
        a.teacherId = UUID.randomUUID();
        a.type = AnnotationType.NEGATIVE;
        a.content = "No entrego la tarea reiteradamente";
        return a;
    }

    @SuppressWarnings("unchecked")
    private void stubGuardians(List<GuardianView> guardians) {
        Response resp = org.mockito.Mockito.mock(Response.class);
        when(resp.getStatus()).thenReturn(200);
        when(resp.readEntity(any(GenericType.class))).thenReturn(guardians);
        when(students.listGuardians(any())).thenReturn(resp);
    }

    @Test
    @DisplayName("Resuelve el apoderado en Student y encola EMAIL_HTML con su email en el payload")
    @SuppressWarnings("unchecked")
    void publish_resolvesGuardianEmail_enqueuesWithEmail() {
        UUID guardianId = UUID.randomUUID();
        stubGuardians(List.of(new GuardianView(guardianId, "apoderado@correo.cl")));
        when(notifications.enqueue(any())).thenReturn(Response.accepted().build());
        Annotation a = negative();

        publisher.publish(AnnotationEvent.negativeRegistered(a));

        verify(students).listGuardians(a.studentId);
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(notifications).enqueue(captor.capture());
        Map<String, Object> req = (Map<String, Object>) captor.getValue();

        assertEquals("EMAIL_HTML", req.get("notificationType"));
        assertEquals("negative-annotation", req.get("templateId"));
        assertEquals(guardianId, req.get("recipientId"));
        Map<String, Object> payload = (Map<String, Object>) req.get("payload");
        assertEquals("apoderado@correo.cl", payload.get("email"));
        assertEquals(a.studentId, payload.get("studentId"));
        assertEquals(a.content, payload.get("content"));
    }

    @Test
    @DisplayName("Varios apoderados => un correo por cada uno con email; se omiten los sin email")
    void publish_multipleGuardians_enqueuesPerEmail() {
        stubGuardians(List.of(
                new GuardianView(UUID.randomUUID(), "madre@correo.cl"),
                new GuardianView(UUID.randomUUID(), "  "),           // sin email util => omitido
                new GuardianView(UUID.randomUUID(), "padre@correo.cl")));
        when(notifications.enqueue(any())).thenReturn(Response.accepted().build());

        publisher.publish(AnnotationEvent.negativeRegistered(negative()));

        verify(notifications, org.mockito.Mockito.times(2)).enqueue(any());
    }

    @Test
    @DisplayName("Alumno sin apoderados con email => no encola en Notification")
    void publish_noGuardianEmail_doesNotEnqueue() {
        stubGuardians(List.of());

        publisher.publish(AnnotationEvent.negativeRegistered(negative()));

        verify(notifications, never()).enqueue(any());
    }

    @Test
    @DisplayName("Fallo consultando Student => no se propaga y no encola (resiliente)")
    void publish_studentLookupFailure_doesNotThrow() {
        when(students.listGuardians(any())).thenThrow(new RuntimeException("connection refused"));

        assertDoesNotThrow(() -> publisher.publish(AnnotationEvent.negativeRegistered(negative())));
        verify(notifications, never()).enqueue(any());
    }
}
