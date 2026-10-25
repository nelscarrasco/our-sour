package cl.duoc.oursour.catalog_service.repository;

import cl.duoc.oursour.catalog_service.entity.VisitaReceta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VisitaRecetaRepository extends JpaRepository<VisitaReceta, Long> {

    List<VisitaReceta> findByRecetaId(Long recetaId);

    List<VisitaReceta> findByUsuarioId(Long usuarioId);
}
