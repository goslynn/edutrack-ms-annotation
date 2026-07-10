package cl.duocuc.edutrack.ms.annotation.service;

import io.quarkus.arc.DefaultBean;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

/**
 * <b>Fallback</b> de {@link AnnotationEventPublisher}: stub de log. Solo se activa si no
 * hay otra implementacion del contrato ({@code @DefaultBean}); en la app real gana
 * {@link NotificationClientAnnotationEventPublisher}, que si entrega a Notification. Se
 * conserva como referencia/red de seguridad para escenarios sin el client (p. ej. tests
 * de integracion sin Notification levantado).
 *
 * <p>Cumple el contrato de resiliencia: captura cualquier excepcion de "transporte"
 * (aqui, del logging) y la degrada a un {@code WARN}, de modo que la publicacion nunca
 * tumbe el registro de la anotacion que la disparo.</p>
 */
@DefaultBean
@ApplicationScoped
public class LoggingAnnotationEventPublisher implements AnnotationEventPublisher {

    private static final Logger LOG = Logger.getLogger(LoggingAnnotationEventPublisher.class);

    @Override
    public void publish(AnnotationEvent event) {
        try {
            LOG.infof("[event] type=%s annotationId=%s studentId=%s teacherId=%s timestamp=%s",
                    event.type(), event.annotationId(), event.studentId(),
                    event.teacherId(), event.timestamp());
        } catch (RuntimeException e) {
            LOG.warnf(e, "No se pudo publicar el evento %s (annotationId=%s) — se ignora (resiliente)",
                    event.type(), event.annotationId());
        }
    }
}
