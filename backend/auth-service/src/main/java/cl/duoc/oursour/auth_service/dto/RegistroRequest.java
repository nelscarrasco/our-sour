package cl.duoc.oursour.auth_service.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegistroRequest(

        @NotBlank(message = "el email es obligatorio")
        @Email(message = "el email no tiene un formato valido")
        @Size(max = 120, message = "el email no puede superar 120 caracteres")
        String email,

        @NotBlank(message = "la password es obligatoria")
        @Size(min = 8, max = 72, message = "la password debe tener entre 8 y 72 caracteres")
        String password,

        @NotBlank(message = "el nombre es obligatorio")
        @Size(min = 1, max = 80, message = "el nombre debe tener entre 1 y 80 caracteres")
        String nombre
) {}
