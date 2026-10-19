package cl.duoc.oursour.order_service.client;

import cl.duoc.oursour.order_service.error.ApiException;
import feign.Response;
import feign.codec.ErrorDecoder;

/**
 * Traduce la respuesta de catalog a los codigos del contrato interno (seccion 3).
 *   400/401 de catalog -> ERROR_INTERNO (defecto de order, nunca 401 al usuario)
 *   503 / timeout       -> CATALOGO_NO_DISPONIBLE
 * Los casos 409 (inactivo / sin stock) y 404 los decide el PedidoService con el
 * cuerpo 200, no el status; aqui solo se mapean los fallos de transporte/HTTP.
 */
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
