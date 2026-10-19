package cl.duoc.oursour.auth_service.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(

        @NotBlank(message = "el email es obligatorio")
        String email,

        @NotBlank(message = "la password es obligatoria")
        String password
) {}
