package cl.duoc.oursour.catalog_service.dto;

import cl.duoc.oursour.catalog_service.model.UnidadMedida;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record RecetaIngredienteRequest(
        @NotNull Integer ingredienteId,
        @NotNull @DecimalMin(value = "0.00", inclusive = false) @Digits(integer = 4, fraction = 2) BigDecimal cantidad,
        @NotNull UnidadMedida unidad,
        Boolean opcional
) {
    public boolean esOpcional() {
        return Boolean.TRUE.equals(opcional);
    }
}
