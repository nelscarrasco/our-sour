package cl.duoc.oursour.order_service.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ActualizarCantidadRequest(
        @NotNull(message = "cantidad es obligatoria")
        @Min(value = 1, message = "la cantidad debe ser al menos 1 (use DELETE para quitar)")
        @Max(value = 99, message = "la cantidad no puede superar 99")
        Integer cantidad
) {}
