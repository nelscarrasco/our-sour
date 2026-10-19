package cl.duoc.oursour.auth_service.security;

import cl.duoc.oursour.auth_service.entity.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

/**
 * Emite y valida el JWT. Es el unico servicio que FIRMA (auth); los demas solo validan
 * con la misma clave. Claims del contrato (seccion 1.3): sub=email, uid, email, roles, exp.
 */
@Service
public class JwtService {

    private final SecretKey key;
    private final long expirationMs;
    private final String issuer;

    public JwtService(
            @Value("${oursour.jwt.secret}") String secret,
            @Value("${oursour.jwt.expiration-ms:86400000}") long expirationMs,
            @Value("${oursour.jwt.issuer:oursour-auth}") String issuer) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
        this.issuer = issuer;
    }

    public String generarToken(Usuario usuario, List<String> roles) {
        Date ahora = new Date();
        Date exp = new Date(ahora.getTime() + expirationMs);
        return Jwts.builder()
                .subject(usuario.getEmail())
                .issuer(issuer)
                .claim("uid", usuario.getId())
                .claim("email", usuario.getEmail())
                .claim("roles", roles)
                .issuedAt(ahora)
                .expiration(exp)
                .signWith(key)
                .compact();
    }

    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extraerEmail(String token) {
        return parse(token).getSubject();
    }

    @SuppressWarnings("unchecked")
    public List<String> extraerRoles(String token) {
        Object roles = parse(token).get("roles");
        return roles instanceof List<?> l ? (List<String>) l : List.of();
    }
}
