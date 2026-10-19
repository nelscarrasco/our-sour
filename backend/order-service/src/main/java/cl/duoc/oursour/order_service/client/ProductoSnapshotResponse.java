package cl.duoc.oursour.order_service.client;

import java.math.BigDecimal;

/**
 * DTO propio de order para el contrato interno (seccion 2). Seis campos, ni uno mas.
 * NO se comparte por modulo comun: compartir DTO de dominio reacopla los servicios.
 */
public record ProductoSnapshotResponse(
        Integer id,
        String sku,
        String nombre,
        BigDecimal precioUnitario,
        Integer stockSimulado,
        Boolean activo
) {}
