package cl.duoc.oursour.order_service.client;

import java.util.List;

public interface CatalogClient {

    List<ProductoSnapshotResponse> obtenerProductos(List<Integer> ids);
}
