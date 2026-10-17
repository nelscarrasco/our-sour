package cl.duoc.oursour.catalog_service.repository;

import cl.duoc.oursour.catalog_service.entity.Ingrediente;
import cl.duoc.oursour.catalog_service.model.CategoriaIngrediente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IngredienteRepository extends JpaRepository<Ingrediente, Long> {

    List<Ingrediente> findByActivoTrueOrderByNombreAsc();

    List<Ingrediente> findByCategoriaAndActivoTrue(CategoriaIngrediente categoria);

    Optional<Ingrediente> findByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCase(String nombre);
}
