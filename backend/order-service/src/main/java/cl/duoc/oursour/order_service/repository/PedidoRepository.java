package cl.duoc.oursour.order_service.repository;

import cl.duoc.oursour.order_service.entity.Pedido;
import cl.duoc.oursour.order_service.model.EstadoPedido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    Optional<Pedido> findByUsuarioIdAndEstado(Long usuarioId, EstadoPedido estado);

    Page<Pedido> findByUsuarioIdAndEstadoNot(Long usuarioId, EstadoPedido estado, Pageable pageable);

    Page<Pedido> findByEstadoNot(EstadoPedido estado, Pageable pageable);

    Page<Pedido> findByEstado(EstadoPedido estado, Pageable pageable);
}
