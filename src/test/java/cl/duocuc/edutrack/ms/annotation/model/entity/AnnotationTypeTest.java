package cl.duocuc.edutrack.ms.annotation.model.entity;

import cl.duocuc.edutrack.ms.infrastructure.exception.DomainException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests de {@link AnnotationType}: el factory {@code from(String)} (que centraliza
 * la regla de la spec "anotacion sin tipo => 422", {@code BE-ANN-001}) y la regla
 * de negocio "una anotacion negativa notifica al apoderado" ({@code BE-ANN-002}).
 */
class AnnotationTypeTest {

    @Test
    @DisplayName("from reconoce POSITIVE/NEGATIVE y es case-insensitive + trim")
    void from_recognizesKnownTypes() {
        assertEquals(AnnotationType.POSITIVE, AnnotationType.from("POSITIVE"));
        assertEquals(AnnotationType.NEGATIVE, AnnotationType.from("NEGATIVE"));
        assertEquals(AnnotationType.POSITIVE, AnnotationType.from("positive"));
        assertEquals(AnnotationType.NEGATIVE, AnnotationType.from("  NEGATIVE  "));
    }

    @Test
    @DisplayName("from(null) => 422 (anotacion sin tipo, BE-ANN-001)")
    void from_null_unprocessable() {
        DomainException ex = assertThrows(DomainException.class, () -> AnnotationType.from(null));
        assertEquals(422, ex.status());
    }

    @Test
    @DisplayName("from(blank) => 422 (anotacion sin tipo, BE-ANN-001)")
    void from_blank_unprocessable() {
        assertEquals(422, assertThrows(DomainException.class, () -> AnnotationType.from("")).status());
        assertEquals(422, assertThrows(DomainException.class, () -> AnnotationType.from("   ")).status());
    }

    @Test
    @DisplayName("from(tipo desconocido) => 422")
    void from_unknown_unprocessable() {
        DomainException ex = assertThrows(DomainException.class, () -> AnnotationType.from("NEUTRAL"));
        assertEquals(422, ex.status());
    }

    @Test
    @DisplayName("notifiesGuardian: solo NEGATIVE notifica al apoderado")
    void notifiesGuardian_onlyNegative() {
        assertTrue(AnnotationType.NEGATIVE.notifiesGuardian());
        assertFalse(AnnotationType.POSITIVE.notifiesGuardian());
    }
}
