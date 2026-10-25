package cl.duoc.oursour.catalog_service.repository;

import cl.duoc.oursour.catalog_service.entity.RecetaIngrediente;
import cl.duoc.oursour.catalog_service.entity.RecetaIngredienteId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface RecetaIngredienteRepository extends JpaRepository<RecetaIngrediente, RecetaIngredienteId> {

    @Query("""
            select ri from RecetaIngrediente ri
            join fetch ri.ingrediente i
            where ri.receta.id = :recetaId
            order by ri.opcional asc, i.nombre asc
            """)
    List<RecetaIngrediente> findDeReceta(@Param("recetaId") Integer recetaId);

    // match, paso 1: recetas activas que usan como obligatorio al menos un ingrediente de la despensa
    @Query("""
            select distinct ri.receta.id from RecetaIngrediente ri
            where ri.opcional = false
              and ri.receta.activo = true
              and ri.ingrediente.id in :ingredienteIds
            """)
    List<Integer> findRecetasCandidatas(@Param("ingredienteIds") Collection<Integer> ingredienteIds);

    // match, paso 2: todos los ingredientes de las candidatas en una sola consulta
    @Query("""
            select ri from RecetaIngrediente ri
            join fetch ri.receta r
            join fetch ri.ingrediente
            where r.id in :recetaIds
            """)
    List<RecetaIngrediente> findDeRecetas(@Param("recetaIds") Collection<Integer> recetaIds);

    // despensa vacia: ingredientes de todas las recetas activas
    @Query("""
            select ri from RecetaIngrediente ri
            join fetch ri.receta r
            join fetch ri.ingrediente
            where r.activo = true
            """)
    List<RecetaIngrediente> findDeRecetasActivas();

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from RecetaIngrediente ri where ri.receta.id = :recetaId")
    void borrarDeReceta(@Param("recetaId") Integer recetaId);
}
