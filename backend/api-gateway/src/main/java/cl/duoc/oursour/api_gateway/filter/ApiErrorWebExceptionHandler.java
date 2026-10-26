package cl.duoc.oursour.api_gateway.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.ConnectException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.concurrent.TimeoutException;

// errores que genera el propio gateway (ruta inexistente, URL invalida, servicio caido) con forma de ApiError
@Component
@Order(-2)
public class ApiErrorWebExceptionHandler implements ErrorWebExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiErrorWebExceptionHandler.class);

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.error(ex);
        }

        HttpStatusCode status = ex instanceof ResponseStatusException rse
                ? rse.getStatusCode()
                : HttpStatus.INTERNAL_SERVER_ERROR;
        String codigo;
        String mensaje;
        if (servicioCaido(ex) || status.value() == 503 || status.value() == 504) {
            // el servicio de destino no responde: la app puede reintentar
            log.warn("Servicio no disponible para {}: {}", exchange.getRequest().getURI().getPath(), ex.toString());
            status = HttpStatus.SERVICE_UNAVAILABLE;
            codigo = "SERVICIO_NO_DISPONIBLE";
            mensaje = "El servicio no está disponible en este momento. Reintenta en unos segundos.";
        } else if (status.value() == 404) {
            codigo = "NO_ENCONTRADO";
            mensaje = "El recurso no existe.";
        } else if (status.is4xxClientError()) {
            codigo = "VALIDACION";
            mensaje = "La petición no es válida.";
        } else {
            log.error("Error en el gateway hacia {}", exchange.getRequest().getURI().getPath(), ex);
            status = HttpStatus.INTERNAL_SERVER_ERROR;
            codigo = "ERROR_INTERNO";
            mensaje = "Ocurrió un error interno.";
        }

        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String cuerpo = """
                {"timestamp":"%s","status":%d,"codigo":"%s","mensaje":"%s","errores":[]}"""
                .formatted(LocalDateTime.now(), status.value(), codigo, mensaje);
        DataBuffer buffer = response.bufferFactory().wrap(cuerpo.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    // conexion rechazada, host desconocido (contenedor detenido) o tiempo agotado, en cualquier nivel de la causa
    private boolean servicioCaido(Throwable ex) {
        Throwable actual = ex;
        while (actual != null) {
            if (actual instanceof ConnectException || actual instanceof UnknownHostException
                    || actual instanceof TimeoutException) {
                return true;
            }
            actual = actual.getCause();
        }
        return false;
    }
}
