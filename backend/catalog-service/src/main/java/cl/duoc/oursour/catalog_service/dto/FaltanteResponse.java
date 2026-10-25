package cl.duoc.oursour.catalog_service.dto;

public record FaltanteResponse(
        Integer ingredienteId,
        String nombre,
        ProductoResponse producto
) {}
