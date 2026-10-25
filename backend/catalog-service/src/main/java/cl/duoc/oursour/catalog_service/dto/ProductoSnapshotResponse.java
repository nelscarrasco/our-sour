package cl.duoc.oursour.catalog_service.dto;

import java.math.BigDecimal;

// contrato interno con order-service: seis campos, ni uno mas (docs/internal-contract.md)
public record ProductoSnapshotResponse(
        Integer id,
        String sku,
        String nombre,
        BigDecimal precioUnitario,
        Integer stockSimulado,
        Boolean activo
) {}
