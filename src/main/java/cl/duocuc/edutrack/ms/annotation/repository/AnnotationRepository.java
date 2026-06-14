package cl.duocuc.edutrack.ms.annotation.repository;

import cl.duocuc.edutrack.ms.annotation.model.entity.Annotation;
import cl.duocuc.edutrack.ms.annotation.model.entity.AnnotationType;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import io.quarkus.panache.common.Parameters;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.UUID;

/**
 * Repositorio Panache de {@link Annotation}. Expone las queries de dominio; el CRUD
 * basico ({@code persist}, {@code findByIdOptional}) lo aporta
 * {@link PanacheRepositoryBase}.
 */
@ApplicationScoped
public class AnnotationRepository implements PanacheRepositoryBase<Annotation, UUID> {

    /**
     * Listado de anotaciones <b>vigentes</b> (no borradas logicamente), ordenadas por
     * fecha descendente. Los filtros son opcionales: un argumento {@code null} no
     * restringe por ese campo.
     *
     * @param studentId si no es {@code null}, limita al alumno indicado
     * @param type      si no es {@code null}, limita al tipo indicado
     */
    public List<Annotation> list(UUID studentId, AnnotationType type) {
        StringBuilder query = new StringBuilder("deletedAt is null");
        Parameters params = new Parameters();
        if (studentId != null) {
            query.append(" and studentId = :studentId");
            params.and("studentId", studentId);
        }
        if (type != null) {
            query.append(" and type = :type");
            params.and("type", type);
        }
        return list(query.toString(), Sort.by("date").descending(), params);
    }
}
