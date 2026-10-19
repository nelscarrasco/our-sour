package cl.duoc.oursour.order_service.dto;

import cl.duoc.oursour.order_service.model.EstadoPedido;
import jakarta.validation.constraints.NotNull;

public record CambiarEstadoRequest(
        @NotNull(message = "nuevoEstado es obligatorio")
        EstadoPedido nuevoEstado
) {}
