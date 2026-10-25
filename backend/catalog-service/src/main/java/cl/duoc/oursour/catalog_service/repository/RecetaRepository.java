package cl.duoc.oursour.catalog_service.repository;

import cl.duoc.oursour.catalog_service.entity.Receta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RecetaRepository extends JpaRepository<Receta, Integer> {

    @Query("""
            select r from Receta r
            where r.activo = true
              and (:conAlcohol is null or r.conAlcohol = :conAlcohol)
            """)
    Page<Receta> buscarActivas(@Param("conAlcohol") Boolean conAlcohol, Pageable pageable);

    Optional<Receta> findByIdAndActivoTrue(Integer id);

    boolean existsByTituloIgnoreCase(String titulo);

    boolean existsByTituloIgnoreCaseAndIdNot(String titulo, Integer id);
}
