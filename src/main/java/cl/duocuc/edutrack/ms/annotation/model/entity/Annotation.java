package cl.duocuc.edutrack.ms.annotation.model.entity;

import cl.duocuc.edutrack.ms.infrastructure.persistence.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Anotacion del libro de clases: vincula un <b>alumno</b> ({@link #studentId}), el
 * <b>docente</b> autor ({@link #teacherId}) y una <b>fecha</b> ({@link #date}) con un
 * texto y un {@link AnnotationType tipo} (positivo/negativo). Hereda auditoria
 * completa de {@link AuditableEntity} ({@code id}, {@code createdAt}/{@code creatorUser},
 * {@code updatedAt}/{@code updaterUser}); PK UUID; campos {@code public} por convencion
 * Panache active record.
 *
 * <p>El {@link #teacherId} es la identidad del docente propagada por el Gateway, no un
 * dato del cliente: una anotacion no puede atribuirse a otro docente. Coincide con
 * {@code creatorUser} en el alta, pero se modela como columna de dominio propia porque
 * la spec exige el vinculo explicito alumno-docente-fecha.</p>
 *
 * <p>El borrado es <b>logico</b>: se sella {@link #deletedAt} preservando la fila (un
 * registro del libro de clases no desaparece). Las anotaciones no tienen una maquina de
 * estados: su ciclo de vida es binario (vigente / revocada), por lo que un sello nullable
 * basta — no se introduce un enum de estado que aqui seria sobre-ingenieria.</p>
 */
@Entity
@Table(name = "annotations", schema = "annotation")
public class Annotation extends AuditableEntity {

    /** Alumno anotado (id opaco, propiedad del Student Service). */
    @Column(name = "student_id", columnDefinition = "uuid", nullable = false)
    public UUID studentId;

    /** Docente autor de la anotacion (identidad propagada por el Gateway). */
    @Column(name = "teacher_id", columnDefinition = "uuid", nullable = false)
    public UUID teacherId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    public AnnotationType type;

    /** Texto de la anotacion. */
    @Column(nullable = false, length = 1000)
    public String content;

    /** Fecha a la que refiere la anotacion (por defecto, el dia de su registro). */
    @Column(name = "annotation_date", nullable = false)
    public LocalDate date;

    /** Instante del borrado logico; {@code null} mientras la anotacion este vigente. */
    @Column(name = "deleted_at")
    public Instant deletedAt;
}
