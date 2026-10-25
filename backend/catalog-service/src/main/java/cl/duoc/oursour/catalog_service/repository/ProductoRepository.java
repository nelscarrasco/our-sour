package cl.duoc.oursour.catalog_service.repository;

import cl.duoc.oursour.catalog_service.entity.Producto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductoRepository extends JpaRepository<Producto, Integer> {

    @Query("""
            select p from Producto p
            where p.activo = true
              and (:q is null or lower(p.nombre) like lower(concat('%', :q, '%'))
                   or lower(p.sku) like lower(concat('%', :q, '%')))
            """)
    Page<Producto> buscarActivos(@Param("q") String q, Pageable pageable);

    Optional<Producto> findByIdAndActivoTrue(Integer id);

    // productos activos que cubren alguno de los ingredientes (puente comercial CU-07)
    @Query("""
            select p from Producto p
            where p.activo = true and p.ingrediente.id in :ingredienteIds
            order by p.id asc
            """)
    List<Producto> findActivosPorIngredientes(@Param("ingredienteIds") Collection<Integer> ingredienteIds);

    // endpoint interno: incluye inactivos a proposito
    List<Producto> findByIdIn(Collection<Integer> ids);

    boolean existsBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Integer id);
}
