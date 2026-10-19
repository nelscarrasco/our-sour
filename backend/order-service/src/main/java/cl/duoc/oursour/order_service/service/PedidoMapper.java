package cl.duoc.oursour.order_service.service;

import cl.duoc.oursour.order_service.dto.PedidoResponse;
import cl.duoc.oursour.order_service.dto.PedidoResumenResponse;
import cl.duoc.oursour.order_service.entity.ItemPedido;
import cl.duoc.oursour.order_service.entity.Pedido;

public final class PedidoMapper {

    private PedidoMapper() {}

    public static PedidoResponse toResponse(Pedido p) {
        var items = p.getItems().stream()
                .map(PedidoMapper::toItem)
                .toList();
        return new PedidoResponse(
                p.getId(), p.getEstado(), p.getTotal(),
                p.getCreadoEn(), p.getActualizadoEn(), items);
    }

    private static PedidoResponse.ItemResponse toItem(ItemPedido i) {
        return new PedidoResponse.ItemResponse(
                i.getId(), i.getProductoId(), i.getNombreProducto(), i.getSku(),
                i.getCantidad() == null ? null : i.getCantidad().intValue(),
                i.getPrecioUnitario(), i.subtotal());
    }

    public static PedidoResumenResponse toResumen(Pedido p, boolean incluirEmail) {
        return new PedidoResumenResponse(
                p.getId(), p.getEstado(), p.getTotal(),
                p.getItems().size(), p.getCreadoEn(),
                incluirEmail ? p.getUsuarioEmail() : null);
    }
}
