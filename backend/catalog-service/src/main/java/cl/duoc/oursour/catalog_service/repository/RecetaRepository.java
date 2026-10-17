package cl.duoc.oursour.catalog_service.repository;

import cl.duoc.oursour.catalog_service.entity.Receta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RecetaRepository extends JpaRepository<Receta, Long> {

    List<Receta> findByActivoTrue();

    List<Receta> findByConAlcoholAndActivoTrue(Boolean conAlcohol);

    Optional<Receta> findByTituloIgnoreCase(String titulo);

    boolean existsByTituloIgnoreCase(String titulo);
}
