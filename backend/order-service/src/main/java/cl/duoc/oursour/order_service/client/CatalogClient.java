package cl.duoc.oursour.order_service.client;

import java.util.List;

/**
 * Abstraccion del acceso a catalog-service. Dos implementaciones:
 *   - CatalogClientStub  (perfil/flag oursour.catalog.stub=true): datos fijos del seed.
 *   - CatalogClientFeign (stub=false): llamada HTTP real por el endpoint interno.
 * El swap es una linea de configuracion, como dice el plan (A-09).
 */
public interface CatalogClient {

    /** Devuelve los productos existentes del lote (1-50 ids). Inexistentes no aparecen. */
    List<ProductoSnapshotResponse> obtenerProductos(List<Integer> ids);
}
