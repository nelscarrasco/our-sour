package cl.duoc.oursour.order_service.client;

import cl.duoc.oursour.order_service.error.ApiException;
import feign.FeignException;
import feign.Request;
import feign.Response;
import feign.RetryableException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// una prueba por fila de la seccion 3 de docs/internal-contract.md, sin Spring ni red
class CatalogErrorDecoderTest {

    private final CatalogErrorDecoder decoder = new CatalogErrorDecoder();

    @Test
    void error400DelCatalogoEsErrorInternoNuestro() {
        assertThat(codigo(decoder.decode("k", respuesta(400)))).isEqualTo("ERROR_INTERNO");
    }

    @Test
    void error401DelCatalogoNuncaLlegaComo401ALaApp() {
        Exception ex = decoder.decode("k", respuesta(401));
        assertThat(codigo(ex)).isEqualTo("ERROR_INTERNO");
        assertThat(((ApiException) ex).getStatus().value()).isEqualTo(500);
    }

    @Test
    void errores5xxDelCatalogoSon503() {
        assertThat(codigo(decoder.decode("k", respuesta(503)))).isEqualTo("CATALOGO_NO_DISPONIBLE");
        assertThat(codigo(decoder.decode("k", respuesta(500)))).isEqualTo("CATALOGO_NO_DISPONIBLE");
    }

    @Test
    void otrosCodigosQuedanComoFeignException() {
        assertThat(decoder.decode("k", respuesta(404))).isInstanceOf(FeignException.class);
    }

    // caso de frontera 2: catalog apagado -> 503, no 500 ni peticion colgada
    @Test
    void conexionRechazadaEs503() {
        CatalogFeign feign = mock(CatalogFeign.class);
        when(feign.obtenerProductos(anyList())).thenThrow(new RetryableException(
                -1, "Connection refused", Request.HttpMethod.GET, (Long) null, peticion()));

        assertThatThrownBy(() -> new CatalogClientFeign(feign).obtenerProductos(List.of(1)))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getCodigo()).isEqualTo("CATALOGO_NO_DISPONIBLE");
                    assertThat(e.getStatus().value()).isEqualTo(503);
                });
    }

    private static String codigo(Exception ex) {
        assertThat(ex).isInstanceOf(ApiException.class);
        return ((ApiException) ex).getCodigo();
    }

    private static Response respuesta(int status) {
        return Response.builder()
                .status(status)
                .reason("x")
                .request(peticion())
                .headers(Map.of())
                .body("{}", StandardCharsets.UTF_8)
                .build();
    }

    private static Request peticion() {
        return Request.create(Request.HttpMethod.GET, "http://catalog/api/v1/internal/productos",
                Map.of(), null, StandardCharsets.UTF_8, null);
    }
}
