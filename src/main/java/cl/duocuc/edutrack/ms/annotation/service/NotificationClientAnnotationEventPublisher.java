package cl.duocuc.edutrack.ms.annotation.service;

import cl.duocuc.edutrack.ms.clients.NotificationClient;
import cl.duocuc.edutrack.ms.clients.StudentClient;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Implementacion por defecto de {@link AnnotationEventPublisher}: ante una anotacion
 * negativa <b>resuelve el/los apoderado(s) del alumno consultando Student</b> (via el
 * {@link StudentClient} de commons) y encola en <b>Notification</b> (via
 * {@link NotificationClient}) un correo por cada apoderado con email, ya con la direccion
 * en el {@code payload}. Reemplaza al stub de log {@link LoggingAnnotationEventPublisher}
 * (fallback {@code @DefaultBean}).
 *
 * <p>Como Annotation no persiste el correo del apoderado, la <b>resolucion del
 * destinatario</b> (alumno ⇒ apoderados ⇒ email) se hace aqui, en linea, antes de
 * despachar: asi el job llega a Notification listo para el resolver v1
 * ({@code PayloadRecipientResolver} lee {@code payload.email}). El {@code recipientId} es
 * el apoderado. La consulta reenvia la identidad del usuario original
 * ({@code IdentityHeadersFactory}); requiere {@code READ} sobre {@code student.guardians}.</p>
 *
 * <p><b>Resiliencia (contrato del publisher):</b> fire-and-forget; cualquier fallo de
 * transporte (Student o Notification) o respuesta no-2xx se degrada a {@code WARN} y
 * <b>nunca</b> se propaga, de modo que el registro de la anotacion no falle. Cuando entre
 * RabbitMQ, un publisher de broker sustituye a este sin tocar {@link AnnotationService}.</p>
 */
@ApplicationScoped
public class NotificationClientAnnotationEventPublisher implements AnnotationEventPublisher {

    private static final Logger LOG = Logger.getLogger(NotificationClientAnnotationEventPublisher.class);
    private static final GenericType<List<GuardianView>> GUARDIAN_LIST = new GenericType<>() {};

    static final String EMAIL_HTML = "EMAIL_HTML";
    static final String NEGATIVE_TEMPLATE = "negative-annotation";

    @Inject
    @RestClient
    StudentClient students;

    @Inject
    @RestClient
    NotificationClient notifications;

    @Override
    public void publish(AnnotationEvent event) {
        try {
            boolean anySent = false;
            for (GuardianView guardian : fetchGuardians(event.studentId())) {
                if (guardian.email() == null || guardian.email().isBlank()) {
                    continue;
                }
                enqueue(event, guardian);
                anySent = true;
            }
            if (!anySent) {
                LOG.warnf("Sin apoderado con email para el alumno %s — no se envia aviso de la anotacion %s",
                        event.studentId(), event.annotationId());
            }
        } catch (RuntimeException e) {
            LOG.warnf(e, "No se pudo notificar la anotacion negativa %s (studentId=%s) — se ignora (resiliente)",
                    event.annotationId(), event.studentId());
        }
    }

    /** Consulta los apoderados del alumno en Student; ante cualquier fallo devuelve vacio. */
    private List<GuardianView> fetchGuardians(UUID studentId) {
        try (Response resp = students.listGuardians(studentId)) {
            if (resp.getStatus() >= 300) {
                LOG.warnf("Student devolvio status=%d al listar apoderados del alumno %s — sin aviso",
                        resp.getStatus(), studentId);
                return List.of();
            }
            List<GuardianView> guardians = resp.readEntity(GUARDIAN_LIST);
            return guardians != null ? guardians : List.of();
        }
    }

    /** Encola un correo de aviso para un apoderado concreto (con su email en el payload). */
    private void enqueue(AnnotationEvent event, GuardianView guardian) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("email", guardian.email());
        payload.put("studentId", event.studentId());
        payload.put("teacherId", event.teacherId());
        payload.put("content", event.content());

        Map<String, Object> request = new LinkedHashMap<>();
        request.put("notificationType", EMAIL_HTML);
        request.put("recipientId", guardian.id());
        request.put("templateId", NEGATIVE_TEMPLATE);
        request.put("payload", payload);

        try (Response resp = notifications.enqueue(request)) {
            if (resp.getStatus() >= 300) {
                LOG.warnf("Notification rechazo el aviso de anotacion %s para el apoderado %s (status=%d) — se ignora",
                        event.annotationId(), guardian.id(), resp.getStatus());
            }
        }
    }
}
