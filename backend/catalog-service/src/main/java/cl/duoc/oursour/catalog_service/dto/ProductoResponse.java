package cl.duoc.oursour.catalog_service.dto;

import java.math.BigDecimal;

public record ProductoResponse(
        Integer id,
        String sku,
        String nombre,
        String descripcion,
        BigDecimal precioUnitario,
        Integer stockSimulado,
        Integer ingredienteId,
        Boolean activo
) {}
