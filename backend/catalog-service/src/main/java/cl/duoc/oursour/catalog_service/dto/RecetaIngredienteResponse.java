package cl.duoc.oursour.catalog_service.dto;

import cl.duoc.oursour.catalog_service.model.CategoriaIngrediente;
import cl.duoc.oursour.catalog_service.model.UnidadMedida;

import java.math.BigDecimal;

public record RecetaIngredienteResponse(
        Integer ingredienteId,
        String nombre,
        CategoriaIngrediente categoria,
        BigDecimal cantidad,
        UnidadMedida unidad,
        Boolean opcional,
        ProductoResponse producto
) {}
