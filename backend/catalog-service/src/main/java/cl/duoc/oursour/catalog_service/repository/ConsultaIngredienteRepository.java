package cl.duoc.oursour.catalog_service.repository;

import cl.duoc.oursour.catalog_service.entity.ConsultaIngrediente;
import cl.duoc.oursour.catalog_service.entity.ConsultaIngredienteId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConsultaIngredienteRepository extends JpaRepository<ConsultaIngrediente, ConsultaIngredienteId> {

    List<ConsultaIngrediente> findByIdConsultaId(Long consultaId);

    List<ConsultaIngrediente> findByIdIngredienteId(Long ingredienteId);
}
