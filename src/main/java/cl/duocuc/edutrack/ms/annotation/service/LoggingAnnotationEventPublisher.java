package cl.duocuc.edutrack.ms.annotation.service;

import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

/**
 * Implementacion por defecto de {@link AnnotationEventPublisher}: <b>stub de log</b>.
 * Escribe cada evento al log mientras el broker RabbitMQ real y sus consumidores
 * (Notification) estan pendientes (ver spec {@code async-events}).
 *
 * <p>Cumple el contrato de resiliencia: captura cualquier excepcion de "transporte"
 * (aqui, del logging) y la degrada a un {@code WARN}, de modo que la publicacion nunca
 * tumbe el registro de la anotacion que la disparo.</p>
 */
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
