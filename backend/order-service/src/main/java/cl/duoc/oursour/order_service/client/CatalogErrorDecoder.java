package cl.duoc.oursour.order_service.client;

import cl.duoc.oursour.order_service.error.ApiException;
import feign.Response;
import feign.codec.ErrorDecoder;

// traduce los fallos http de catalogo a excepciones propias
public class CatalogErrorDecoder implements ErrorDecoder {

    private final ErrorDecoder defecto = new Default();

    @Override
    public Exception decode(String methodKey, Response response) {
        int status = response.status();
        return switch (status) {
            case 400, 401 -> ApiException.errorInterno(
                    "Fallo de comunicacion interna con el catalogo (HTTP " + status + ").");
            case 503 -> ApiException.catalogoNoDisponible();
            default -> {
                if (status >= 500) {
                    yield ApiException.catalogoNoDisponible();
                }
                yield defecto.decode(methodKey, response);
            }
        };
    }
}
