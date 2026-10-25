package cl.duoc.oursour.catalog_service.dto;

import cl.duoc.oursour.catalog_service.model.CategoriaIngrediente;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record IngredienteRequest(
        @NotBlank @Size(max = 80) String nombre,
        @NotNull CategoriaIngrediente categoria
) {}
