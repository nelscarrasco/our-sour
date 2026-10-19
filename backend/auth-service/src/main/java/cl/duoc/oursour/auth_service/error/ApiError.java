package cl.duoc.oursour.auth_service.error;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Error uniforme del contrato (seccion 1.2). Toda respuesta 4xx/5xx usa esta forma,
 * incluidos 401/403 generados por Spring Security.
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record ApiError(
        LocalDateTime timestamp,
        int status,
        String codigo,
        String mensaje,
        List<CampoError> errores
) {
    public record CampoError(String campo, String mensaje) {}

    public static ApiError of(int status, String codigo, String mensaje) {
        return new ApiError(LocalDateTime.now(), status, codigo, mensaje, new ArrayList<>());
    }

    public static ApiError of(int status, String codigo, String mensaje, List<CampoError> errores) {
        return new ApiError(LocalDateTime.now(), status, codigo, mensaje, errores);
    }
}
