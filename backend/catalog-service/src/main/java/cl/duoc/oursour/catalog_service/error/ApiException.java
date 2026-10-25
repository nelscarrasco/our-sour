package cl.duoc.oursour.catalog_service.error;

import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String codigo;

    public ApiException(HttpStatus status, String codigo, String mensaje) {
        super(mensaje);
        this.status = status;
        this.codigo = codigo;
    }

    public HttpStatus getStatus() { return status; }
    public String getCodigo() { return codigo; }

    public static ApiException noEncontrado(String m) {
        return new ApiException(HttpStatus.NOT_FOUND, "NO_ENCONTRADO", m);
    }
    public static ApiException nombreDuplicado(String m) {
        return new ApiException(HttpStatus.CONFLICT, "NOMBRE_DUPLICADO", m);
    }
    public static ApiException validacion(String m) {
        return new ApiException(HttpStatus.BAD_REQUEST, "VALIDACION", m);
    }
}
