package cl.duoc.oursour.order_service.repository;

import cl.duoc.oursour.order_service.entity.Pedido;
import cl.duoc.oursour.order_service.model.EstadoPedido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

// un pedido suelto trae sus items en la misma consulta: el mapper los lee fuera de la transaccion.
// Las paginas no usan @EntityGraph (Hibernate paginaria en memoria); se mapean en el servicio.
public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    // si por una carrera quedaron dos carritos abiertos, se usa el mas antiguo
    @EntityGraph(attributePaths = "items")
    Optional<Pedido> findFirstByUsuarioIdAndEstadoOrderByIdAsc(Long usuarioId, EstadoPedido estado);

    @Override
    @EntityGraph(attributePaths = "items")
    Optional<Pedido> findById(Long id);

    Page<Pedido> findByUsuarioIdAndEstadoNot(Long usuarioId, EstadoPedido estado, Pageable pageable);

    Page<Pedido> findByEstadoNot(EstadoPedido estado, Pageable pageable);

    Page<Pedido> findByEstado(EstadoPedido estado, Pageable pageable);
}
