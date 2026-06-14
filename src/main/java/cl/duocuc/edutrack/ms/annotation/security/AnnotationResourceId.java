package cl.duocuc.edutrack.ms.annotation.security;

/**
 * Catalogo de <em>resource keys</em> que el Annotation Service protege con permisos
 * Unix-style (modelo de {@code infrastructure.security}). Cada clave es un
 * identificador estable y legible ({@code "<servicio>.<recurso>"}); es opaca para
 * Auth (solo se compara por igualdad) y constituye el contrato cross-servicio: el
 * mismo string nombra el recurso en ambos lados de un grant, sin UUIDs que coordinar.
 *
 * <p>Las claves se usan como valor de {@code @RequirePermission(resource = ...)} y
 * deben coincidir con los grants sembrados en Auth. El wildcard global vive en
 * {@code infrastructure.security.ResourceIds#ALL}.</p>
 */
public interface AnnotationResourceId {

    /** Anotaciones: {@code POST/GET/DELETE /annotation/annotations}. */
    String ANNOTATIONS = "annotation.annotations";
}
