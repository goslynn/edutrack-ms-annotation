package cl.duocuc.edutrack.ms.annotation.service;

/**
 * Contrato de publicacion del evento de anotacion negativa. Es el punto de
 * extension (patron Strategy/Adapter) que desacopla al servicio del transporte:
 * hoy la unica implementacion es un stub de log
 * ({@link LoggingAnnotationEventPublisher}); cuando RabbitMQ entre, una nueva
 * implementacion la sustituye sin tocar la capa de servicio.
 *
 * <p>Contrato de resiliencia (spec {@code async-events}): la operacion de negocio
 * principal (registrar la anotacion) NO debe fallar por un fallo del broker. Las
 * implementaciones <b>no deben propagar excepciones</b> de transporte; un fallo se
 * maneja de forma resiliente (log / reintento) sin escalar al caller.</p>
 */
public interface AnnotationEventPublisher {

    /**
     * Publica un evento de dominio de forma asincrona/resiliente. No lanza ante
     * fallos de transporte.
     */
    void publish(AnnotationEvent event);
}
