package cl.duocuc.edutrack.ms.annotation.model.entity;

import cl.duocuc.edutrack.ms.infrastructure.exception.DomainException;

import java.util.Locale;

/**
 * Tipo de una anotacion del libro de clases. Solo dos valores: una anotacion es
 * <b>positiva</b> (reconocimiento) o <b>negativa</b> (falta de conducta/rendimiento).
 *
 * <p>El enum concentra dos reglas de dominio para que el servicio no las disperse en
 * condicionales:</p>
 * <ul>
 *   <li><b>{@link #from(String)}</b> — factory que parsea el tipo recibido en el
 *       request. La spec exige que una "anotacion sin tipo" responda {@code 422}
 *       ({@code BE-ANN-001}); por eso el tipo viaja como {@code String} (no como enum
 *       deserializado por Jackson, que produciria {@code 400}) y la validez es una
 *       <b>invariante de dominio</b>: ausente/desconocido ⇒ {@link DomainException}
 *       con status {@code 422}. Mismo patron que el RUT del Student Service.</li>
 *   <li><b>{@link #notifiesGuardian()}</b> — encapsula "una anotacion negativa
 *       notifica al apoderado" ({@code BE-ANN-002}). El servicio publica el evento
 *       async cuando este metodo devuelve {@code true}, sin volver a comparar el enum.</li>
 * </ul>
 */
public enum AnnotationType {

    /** Anotacion positiva: reconocimiento. No dispara notificacion. */
    POSITIVE,

    /** Anotacion negativa: falta. Dispara la notificacion async al apoderado. */
    NEGATIVE;

    /**
     * Resuelve el tipo desde el texto del request (case-insensitive, con trim).
     *
     * @param raw valor recibido; {@code null}/blanco ⇒ "anotacion sin tipo"
     * @return el tipo correspondiente
     * @throws DomainException ({@code 422}) si el tipo esta ausente
     *                         ({@code ANNOTATION.ANNOTATION.MISSING_TYPE}) o no se
     *                         reconoce ({@code ANNOTATION.ANNOTATION.INVALID_TYPE})
     */
    public static AnnotationType from(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new DomainException(422, "ANNOTATION.ANNOTATION.MISSING_TYPE",
                    "La anotacion debe indicar un tipo (POSITIVE o NEGATIVE)");
        }
        try {
            return AnnotationType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new DomainException(422, "ANNOTATION.ANNOTATION.INVALID_TYPE",
                    "Tipo de anotacion no reconocido: " + raw).with("type", raw);
        }
    }

    /**
     * @return {@code true} si una anotacion de este tipo debe notificar al apoderado
     *         (solo {@link #NEGATIVE}); {@code false} en caso contrario.
     */
    public boolean notifiesGuardian() {
        return this == NEGATIVE;
    }
}
