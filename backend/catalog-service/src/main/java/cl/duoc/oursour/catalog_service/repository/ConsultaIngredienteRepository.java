package cl.duoc.oursour.catalog_service.repository;

import cl.duoc.oursour.catalog_service.dto.IngredienteTopResponse;
import cl.duoc.oursour.catalog_service.entity.ConsultaIngrediente;
import cl.duoc.oursour.catalog_service.entity.ConsultaIngredienteId;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ConsultaIngredienteRepository extends JpaRepository<ConsultaIngrediente, ConsultaIngredienteId> {

    @Query("""
            select new cl.duoc.oursour.catalog_service.dto.IngredienteTopResponse(i.id, i.nombre, count(ci))
            from ConsultaIngrediente ci
            join ci.ingrediente i
            join ci.consulta c
            where c.consultadoEn >= :desde and c.consultadoEn < :hasta
            group by i.id, i.nombre
            order by count(ci) desc, i.nombre asc
            """)
    List<IngredienteTopResponse> topIngredientes(@Param("desde") LocalDateTime desde,
                                                 @Param("hasta") LocalDateTime hasta,
                                                 Pageable pageable);
}
