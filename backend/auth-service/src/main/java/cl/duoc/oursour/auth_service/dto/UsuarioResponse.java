package cl.duoc.oursour.auth_service.dto;

import java.util.List;

public record UsuarioResponse(
        Long id,
        String email,
        String nombre,
        List<String> roles
) {}
