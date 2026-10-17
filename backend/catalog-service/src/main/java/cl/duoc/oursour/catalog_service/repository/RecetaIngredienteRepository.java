package cl.duoc.oursour.catalog_service.repository;

import cl.duoc.oursour.catalog_service.entity.RecetaIngrediente;
import cl.duoc.oursour.catalog_service.entity.RecetaIngredienteId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RecetaIngredienteRepository extends JpaRepository<RecetaIngrediente, RecetaIngredienteId> {

    List<RecetaIngrediente> findByIdRecetaId(Long recetaId);

    List<RecetaIngrediente> findByIdIngredienteId(Long ingredienteId);
}
