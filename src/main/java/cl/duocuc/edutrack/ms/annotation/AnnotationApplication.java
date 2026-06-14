package cl.duocuc.edutrack.ms.annotation;

import cl.duocuc.edutrack.ms.infrastructure.discovery.ServiceIds;
import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;
import org.eclipse.microprofile.openapi.annotations.OpenAPIDefinition;
import org.eclipse.microprofile.openapi.annotations.info.Info;

/**
 * Punto de montaje JAX-RS del Annotation Service. El {@link ApplicationPath} es el
 * primer segmento del path y, por el contrato de discovery del Gateway, debe
 * coincidir con el nombre logico del servicio ({@link ServiceIds#ANNOTATION}) y con
 * el nombre de la app en Fly.io ({@code edutrack-annotation}).
 */
@ApplicationPath("/" + ServiceIds.ANNOTATION)
@OpenAPIDefinition(info = @Info(
        title = "Annotation Service API",
        version = "1.0.0-SNAPSHOT",
        description = "Anotaciones positivas y negativas del Colegio Bernardo O'Higgins"))
public class AnnotationApplication extends Application {
}
