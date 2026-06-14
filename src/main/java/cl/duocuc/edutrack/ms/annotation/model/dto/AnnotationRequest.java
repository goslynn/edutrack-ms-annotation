package cl.duocuc.edutrack.ms.annotation.model.dto;

import cl.duocuc.edutrack.ms.infrastructure.jackson.Views;
import cl.duocuc.edutrack.ms.infrastructure.validation.Validations;
import com.fasterxml.jackson.annotation.JsonView;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Request unico del recurso anotacion (convencion "1 Request + 1 Response"). Solo se
 * usa en el alta ({@code POST}); el docente autor NO viaja en el body: se toma de la
 * identidad propagada por el Gateway.
 *
 * <p>Las restricciones de <b>presencia</b> ({@code @NotNull}/{@code @NotBlank}) van en
 * el grupo {@code OnCreate} y producen {@code 400} via Bean Validation. La excepcion
 * deliberada es {@link #type}: la spec exige que "anotacion sin tipo" responda
 * {@code 422} ({@code BE-ANN-001}), status que el handler de {@code ConstraintViolation}
 * (400) no produce; por eso el tipo viaja como {@code String} <b>sin</b> {@code @NotBlank}
 * y su validez la verifica el servicio como invariante de dominio (mismo patron que el
 * RUT del Student Service).</p>
 */
@Schema(description = "Datos de registro de una anotacion.")
public record AnnotationRequest(

        @JsonView(Views.Create.class)
        @Schema(description = "Alumno anotado")
        @NotNull(groups = Validations.OnCreate.class) UUID studentId,

        @JsonView(Views.Create.class)
        @Schema(description = "Tipo de la anotacion", examples = {"POSITIVE", "NEGATIVE"})
        @Size(max = 20) String type,

        @JsonView(Views.Create.class)
        @Schema(description = "Texto de la anotacion", examples = "Participacion destacada en clases")
        @Size(max = 1000)
        @NotBlank(groups = Validations.OnCreate.class) String content,

        @JsonView(Views.Create.class)
        @Schema(description = "Fecha de la anotacion (ISO-8601); por defecto hoy", examples = "2026-06-14")
        @PastOrPresent LocalDate date
) {}
