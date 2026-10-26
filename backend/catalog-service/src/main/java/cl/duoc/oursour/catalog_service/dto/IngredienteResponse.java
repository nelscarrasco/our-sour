package cl.duoc.oursour.catalog_service.dto;

import cl.duoc.oursour.catalog_service.model.CategoriaIngrediente;

public record IngredienteResponse(
        Integer id,
        String nombre,
        CategoriaIngrediente categoria,
        Boolean activo,
        Boolean generico
) {}
