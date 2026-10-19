package cl.duoc.oursour.api_gateway.filter;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Valida el JWT de cada peticion. Rutas publicas (registro, login, swagger) pasan sin token.
 * Sin token o token invalido -> 401 uniforme con cuerpo ApiError (NO_AUTENTICADO), nunca 500 ni HTML.
 * El gateway solo valida firma/expiracion; la autorizacion por rol la hace cada servicio.
 */
@Component
public class JwtGlobalFilter implements GlobalFilter, Ordered {

    private static final List<String> RUTAS_PUBLICAS = List.of(
            "/api/v1/auth/registro",
            "/api/v1/auth/login"
    );

    private final SecretKey key;

    public JwtGlobalFilter(@Value("${oursour.jwt.secret}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        if (esPublica(path)) {
            return chain.filter(exchange);
        }

        String header = request.getHeaders().getFirst("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return rechazar(exchange, "Falta el token de autenticacion.");
        }

        try {
            Jwts.parser().verifyWith(key).build().parseSignedClaims(header.substring(7));
            return chain.filter(exchange);
        } catch (Exception ex) {
            return rechazar(exchange, "El token es invalido o expiro.");
        }
    }

    private boolean esPublica(String path) {
        if (RUTAS_PUBLICAS.contains(path)) {
            return true;
        }
        return path.startsWith("/swagger-ui") || path.startsWith("/v3/api-docs")
                || path.equals("/actuator/health");
    }

    private Mono<Void> rechazar(ServerWebExchange exchange, String mensaje) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String cuerpo = """
                {"timestamp":"%s","status":401,"codigo":"NO_AUTENTICADO","mensaje":"%s","errores":[]}"""
                .formatted(LocalDateTime.now(), mensaje);
        DataBuffer buffer = response.bufferFactory().wrap(cuerpo.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -1; // antes del enrutamiento
    }
}
