package cl.duoc.oursour.catalog_service.security;

import java.util.List;

public record UsuarioAutenticado(Long uid, String email, List<String> roles) {

    public boolean esAdmin() {
        return roles != null && roles.contains("ROLE_ADMIN");
    }
}
