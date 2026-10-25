package cl.duoc.oursour.order_service.repository;

import cl.duoc.oursour.order_service.entity.Pedido;
import cl.duoc.oursour.order_service.model.EstadoPedido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

// los items se cargan junto al pedido: el mapper los lee fuera de la transaccion (open-in-view=false)
public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    @EntityGraph(attributePaths = "items")
    Optional<Pedido> findByUsuarioIdAndEstado(Long usuarioId, EstadoPedido estado);

    @Override
    @EntityGraph(attributePaths = "items")
    Optional<Pedido> findById(Long id);

    @EntityGraph(attributePaths = "items")
    Page<Pedido> findByUsuarioIdAndEstadoNot(Long usuarioId, EstadoPedido estado, Pageable pageable);

    @EntityGraph(attributePaths = "items")
    Page<Pedido> findByEstadoNot(EstadoPedido estado, Pageable pageable);

    @EntityGraph(attributePaths = "items")
    Page<Pedido> findByEstado(EstadoPedido estado, Pageable pageable);
}
