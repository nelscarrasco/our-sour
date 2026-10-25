package cl.duoc.oursour.catalog_service.dto;

public record RecetaResumenResponse(
        Integer id,
        String titulo,
        String descripcion,
        Boolean conAlcohol,
        String imagenUrl
) {}
