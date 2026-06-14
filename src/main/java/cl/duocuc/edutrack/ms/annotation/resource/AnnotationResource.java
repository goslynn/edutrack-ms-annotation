package cl.duocuc.edutrack.ms.annotation.resource;

import cl.duocuc.edutrack.ms.annotation.model.dto.AnnotationRequest;
import cl.duocuc.edutrack.ms.annotation.model.dto.AnnotationResponse;
import cl.duocuc.edutrack.ms.annotation.model.entity.AnnotationType;
import cl.duocuc.edutrack.ms.annotation.security.AnnotationResourceId;
import cl.duocuc.edutrack.ms.annotation.service.AnnotationService;
import cl.duocuc.edutrack.ms.infrastructure.context.RequestContext;
import cl.duocuc.edutrack.ms.infrastructure.jackson.Views;
import cl.duocuc.edutrack.ms.infrastructure.security.Permission;
import cl.duocuc.edutrack.ms.infrastructure.security.RequirePermission;
import cl.duocuc.edutrack.ms.infrastructure.validation.Validations;
import com.fasterxml.jackson.annotation.JsonView;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.groups.ConvertGroup;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;
import java.util.UUID;

/**
 * Registro, consulta y borrado logico de anotaciones. Protegido con permisos
 * Unix-style sobre {@link AnnotationResourceId#ANNOTATIONS} (READ para lectura, WRITE
 * para mutaciones). El docente autor de cada anotacion se toma de la identidad
 * propagada por el Gateway ({@link RequestContext}), nunca del body.
 */
@Path("/annotations")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Annotations", description = "Anotaciones positivas y negativas")
public class AnnotationResource {

    @Inject
    AnnotationService annotationService;

    @Inject
    RequestContext requestContext;

    @GET
    @JsonView(Views.List.class)
    @RequirePermission(resource = AnnotationResourceId.ANNOTATIONS, value = Permission.READ)
    @Operation(summary = "Listar anotaciones vigentes",
            description = "Excluye anotaciones con borrado logico. Filtros opcionales por alumno y tipo. Requiere READ sobre annotation.annotations.")
    @APIResponse(responseCode = "200", description = "Listado de anotaciones",
            content = @Content(schema = @Schema(implementation = AnnotationResponse.class, type = SchemaType.ARRAY)))
    @APIResponse(responseCode = "403", description = "Permisos insuficientes")
    public List<AnnotationResponse> list(
            @Parameter(description = "Filtrar por alumno") @QueryParam("studentId") UUID studentId,
            @Parameter(description = "Filtrar por tipo (POSITIVE/NEGATIVE)") @QueryParam("type") AnnotationType type) {
        return annotationService.list(studentId, type).stream().map(AnnotationResponse::fromEntity).toList();
    }

    @POST
    @JsonView(Views.Detailed.class)
    @RequirePermission(resource = AnnotationResourceId.ANNOTATIONS, value = Permission.WRITE)
    @Operation(summary = "Registrar anotacion",
            description = "Crea una anotacion positiva o negativa para un alumno. Una anotacion negativa publica un evento async a Notification. Requiere WRITE sobre annotation.annotations.")
    @APIResponse(responseCode = "201", description = "Anotacion registrada",
            content = @Content(schema = @Schema(implementation = AnnotationResponse.class)))
    @APIResponse(responseCode = "400", description = "Body invalido")
    @APIResponse(responseCode = "403", description = "Permisos insuficientes")
    @APIResponse(responseCode = "422", description = "Anotacion sin tipo o con tipo no reconocido")
    public Response create(
            @Valid @ConvertGroup(to = Validations.Create.class)
            @JsonView(Views.Create.class) AnnotationRequest req) {
        UUID teacherId = requestContext.headers().requireUserId();
        var annotation = annotationService.create(
                req.studentId(), teacherId, req.type(), req.content(), req.date());
        return Response.status(Response.Status.CREATED)
                .entity(AnnotationResponse.fromEntity(annotation))
                .build();
    }

    @GET
    @Path("/{id}")
    @JsonView(Views.Detailed.class)
    @RequirePermission(resource = AnnotationResourceId.ANNOTATIONS, value = Permission.READ)
    @Operation(summary = "Obtener anotacion", description = "Requiere READ sobre annotation.annotations.")
    @APIResponse(responseCode = "200", description = "Anotacion encontrada",
            content = @Content(schema = @Schema(implementation = AnnotationResponse.class)))
    @APIResponse(responseCode = "403", description = "Permisos insuficientes")
    @APIResponse(responseCode = "404", description = "Anotacion no encontrada")
    public AnnotationResponse get(@Parameter(description = "UUID de la anotacion") @PathParam("id") UUID id) {
        return AnnotationResponse.fromEntity(annotationService.findById(id));
    }

    @DELETE
    @Path("/{id}")
    @RequirePermission(resource = AnnotationResourceId.ANNOTATIONS, value = Permission.WRITE)
    @Operation(summary = "Eliminar anotacion (borrado logico)",
            description = "Sella deleted_at preservando el registro. Requiere WRITE sobre annotation.annotations.")
    @APIResponse(responseCode = "204", description = "Anotacion eliminada")
    @APIResponse(responseCode = "403", description = "Permisos insuficientes")
    @APIResponse(responseCode = "404", description = "Anotacion no encontrada")
    @APIResponse(responseCode = "409", description = "La anotacion ya estaba eliminada")
    public Response delete(@Parameter(description = "UUID de la anotacion") @PathParam("id") UUID id) {
        annotationService.delete(id);
        return Response.noContent().build();
    }
}
