package cl.duoc.oursour.catalog_service.repository;

import cl.duoc.oursour.catalog_service.entity.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductoRepository extends JpaRepository<Producto, Long> {

    Optional<Producto> findBySku(String sku);

    List<Producto> findByActivoTrue();

    List<Producto> findByIngredienteIdAndActivoTrue(Long ingredienteId);

    boolean existsBySku(String sku);
}
