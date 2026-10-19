package cl.duoc.oursour.order_service.error;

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
    public static ApiException accesoDenegado(String m) {
        return new ApiException(HttpStatus.FORBIDDEN, "ACCESO_DENEGADO", m);
    }
    public static ApiException stockInsuficiente(String m) {
        return new ApiException(HttpStatus.CONFLICT, "STOCK_INSUFICIENTE", m);
    }
    public static ApiException productoInactivo(String m) {
        return new ApiException(HttpStatus.CONFLICT, "PRODUCTO_INACTIVO", m);
    }
    public static ApiException pedidoNoEditable(String m) {
        return new ApiException(HttpStatus.CONFLICT, "PEDIDO_NO_EDITABLE", m);
    }
    public static ApiException carritoVacio() {
        return new ApiException(HttpStatus.CONFLICT, "CARRITO_VACIO", "El carrito no tiene items.");
    }
    public static ApiException transicionInvalida(String m) {
        return new ApiException(HttpStatus.CONFLICT, "TRANSICION_INVALIDA", m);
    }
    public static ApiException catalogoNoDisponible() {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "CATALOGO_NO_DISPONIBLE",
                "El catalogo no respondio a tiempo. Reintente.");
    }
    public static ApiException errorInterno(String m) {
        return new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "ERROR_INTERNO", m);
    }
}
