package cl.duoc.oursour.order_service.security;

import java.util.List;

/** Datos del usuario autenticado tomados de los claims del JWT (uid, email, roles). */
public record UsuarioAutenticado(Long uid, String email, List<String> roles) {

    public boolean esAdmin() {
        return roles != null && roles.contains("ROLE_ADMIN");
    }
}
