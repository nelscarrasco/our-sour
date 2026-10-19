package cl.duoc.oursour.order_service.client;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Configuracion del Feign de catalog. NO lleva @Configuration a proposito: se referencia
 * solo desde @FeignClient(configuration=...) para no volverse global.
 */
public class FeignConfig {

    /** Propaga el mismo Authorization del request entrante a la llamada interna. */
    @Bean
    public RequestInterceptor authForwardingInterceptor() {
        return template -> {
            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                String auth = attrs.getRequest().getHeader("Authorization");
                if (auth != null && !auth.isBlank()) {
                    template.header("Authorization", auth);
                }
            }
        };
    }

    @Bean
    public CatalogErrorDecoder catalogErrorDecoder() {
        return new CatalogErrorDecoder();
    }
}
