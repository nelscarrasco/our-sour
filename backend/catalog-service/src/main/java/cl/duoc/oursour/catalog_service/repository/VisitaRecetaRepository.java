package cl.duoc.oursour.catalog_service.repository;

import cl.duoc.oursour.catalog_service.dto.RecetaTopResponse;
import cl.duoc.oursour.catalog_service.entity.VisitaReceta;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface VisitaRecetaRepository extends JpaRepository<VisitaReceta, Long> {

    @Query("""
            select new cl.duoc.oursour.catalog_service.dto.RecetaTopResponse(r.id, r.titulo, count(v))
            from VisitaReceta v
            join v.receta r
            where v.visitadoEn >= :desde and v.visitadoEn < :hasta
            group by r.id, r.titulo
            order by count(v) desc, r.titulo asc
            """)
    List<RecetaTopResponse> topRecetas(@Param("desde") LocalDateTime desde,
                                       @Param("hasta") LocalDateTime hasta,
                                       Pageable pageable);
}
