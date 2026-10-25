package cl.duoc.oursour.order_service.client;

import cl.duoc.oursour.order_service.error.ApiException;
import feign.RetryableException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConditionalOnProperty(name = "oursour.catalog.stub", havingValue = "false")
public class CatalogClientFeign implements CatalogClient {

    private final CatalogFeign feign;

    public CatalogClientFeign(CatalogFeign feign) {
        this.feign = feign;
    }

    @Override
    public List<ProductoSnapshotResponse> obtenerProductos(List<Integer> ids) {
        try {
            return feign.obtenerProductos(ids.stream().distinct().toList());
        } catch (RetryableException ex) {
            // conexion rechazada o timeout: no pasa por el ErrorDecoder porque no hubo respuesta
            throw ApiException.catalogoNoDisponible();
        }
    }
}
