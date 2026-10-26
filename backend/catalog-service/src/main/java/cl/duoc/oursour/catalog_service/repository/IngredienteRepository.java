package cl.duoc.oursour.catalog_service.repository;

import cl.duoc.oursour.catalog_service.entity.Ingrediente;
import cl.duoc.oursour.catalog_service.model.CategoriaIngrediente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface IngredienteRepository extends JpaRepository<Ingrediente, Integer> {

    @Query("""
            select i from Ingrediente i
            where i.activo = true
              and (:categoria is null or i.categoria = :categoria)
              and (:q is null or lower(i.nombre) like lower(concat('%', :q, '%')))
            order by i.nombre asc
            """)
    List<Ingrediente> buscarActivos(@Param("categoria") CategoriaIngrediente categoria,
                                    @Param("q") String q);

    Optional<Ingrediente> findByIdAndActivoTrue(Integer id);

    List<Ingrediente> findByIdInAndActivoTrue(Collection<Integer> ids);

    List<Ingrediente> findByGenericoTrueAndActivoTrue();

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Integer id);
}
