package cl.duoc.oursour.order_service.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** order-service NO firma: solo valida el token con el secreto compartido y extrae los claims. */
@Service
public class JwtService {

    private final SecretKey key;

    public JwtService(@Value("${oursour.jwt.secret}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    @SuppressWarnings("unchecked")
    public UsuarioAutenticado aUsuario(String token) {
        Claims c = parse(token);
        Long uid = c.get("uid", Number.class).longValue();
        String email = c.get("email", String.class);
        Object roles = c.get("roles");
        List<String> listaRoles = roles instanceof List<?> l ? (List<String>) l : List.of();
        return new UsuarioAutenticado(uid, email, listaRoles);
    }
}
