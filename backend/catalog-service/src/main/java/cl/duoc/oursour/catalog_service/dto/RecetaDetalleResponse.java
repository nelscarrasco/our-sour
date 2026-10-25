package cl.duoc.oursour.catalog_service.dto;

import java.util.List;

public record RecetaDetalleResponse(
        Integer id,
        String titulo,
        String descripcion,
        String preparacion,
        Boolean conAlcohol,
        String imagenUrl,
        ProductoResponse productoDestacado,
        List<RecetaIngredienteResponse> ingredientes
) {}
