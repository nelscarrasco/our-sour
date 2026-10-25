package cl.duoc.oursour.catalog_service.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record RecetaRequest(
        @NotBlank @Size(max = 120) String titulo,
        @Size(max = 500) String descripcion,
        @NotBlank String preparacion,
        @NotNull Boolean conAlcohol,
        @Size(max = 255) String imagenUrl,
        Integer productoId,
        @NotEmpty List<@Valid @NotNull RecetaIngredienteRequest> ingredientes
) {}
