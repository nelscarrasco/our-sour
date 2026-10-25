package cl.duoc.oursour.order_service.client;

import java.math.BigDecimal;

public record ProductoSnapshotResponse(
        Integer id,
        String sku,
        String nombre,
        BigDecimal precioUnitario,
        Integer stockSimulado,
        Boolean activo
) {}
