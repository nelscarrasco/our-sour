package cl.duoc.oursour.order_service.client;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

/** Implementacion real de CatalogClient: delega en Feign. Activa con oursour.catalog.stub=false. */
@Component
@ConditionalOnProperty(name = "oursour.catalog.stub", havingValue = "false")
public class CatalogClientFeign implements CatalogClient {

    private final CatalogFeign feign;

    public CatalogClientFeign(CatalogFeign feign) {
        this.feign = feign;
    }

    @Override
    public List<ProductoSnapshotResponse> obtenerProductos(List<Integer> ids) {
        return feign.obtenerProductos(ids.stream().distinct().toList());
    }
}
