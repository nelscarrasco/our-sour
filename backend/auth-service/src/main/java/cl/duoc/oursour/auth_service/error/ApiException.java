package cl.duoc.oursour.auth_service.error;

import org.springframework.http.HttpStatus;

/** Excepcion de negocio que ya conoce su codigo de contrato y su HTTP status. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String codigo;

    public ApiException(HttpStatus status, String codigo, String mensaje) {
        super(mensaje);
        this.status = status;
        this.codigo = codigo;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCodigo() {
        return codigo;
    }

    public static ApiException emailYaRegistrado() {
        return new ApiException(HttpStatus.CONFLICT, "EMAIL_YA_REGISTRADO",
                "El correo ya esta registrado.");
    }

    public static ApiException credencialesInvalidas() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "CREDENCIALES_INVALIDAS",
                "Credenciales invalidas.");
    }

    public static ApiException noEncontrado(String mensaje) {
        return new ApiException(HttpStatus.NOT_FOUND, "NO_ENCONTRADO", mensaje);
    }
}
