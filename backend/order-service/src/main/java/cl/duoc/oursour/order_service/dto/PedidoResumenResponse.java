package cl.duoc.oursour.order_service.dto;

import cl.duoc.oursour.order_service.model.EstadoPedido;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PedidoResumenResponse(
        Long id,
        EstadoPedido estado,
        BigDecimal total,
        Integer cantidadItems,
        LocalDateTime creadoEn,
        String usuarioEmail   // solo se completa en /admin/pedidos
) {}
