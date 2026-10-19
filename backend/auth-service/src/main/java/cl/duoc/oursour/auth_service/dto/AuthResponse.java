package cl.duoc.oursour.auth_service.dto;

import java.util.List;

public record AuthResponse(
        String token,
        String email,
        String nombre,
        List<String> roles
) {}
