package cl.duoc.oursour.order_service.dto;

import cl.duoc.oursour.order_service.model.EstadoPedido;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PedidoResponse(
        Long id,
        EstadoPedido estado,
        BigDecimal total,
        LocalDateTime creadoEn,
        LocalDateTime actualizadoEn,
        List<ItemResponse> items
) {
    public record ItemResponse(
            Long id,
            Integer productoId,
            String nombreProducto,
            String sku,
            Integer cantidad,
            BigDecimal precioUnitario,
            BigDecimal subtotal
    ) {}
}
