package cl.duoc.oursour.order_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "catalog", url = "${oursour.catalog.url}", configuration = FeignConfig.class)
public interface CatalogFeign {

    @GetMapping("/api/v1/internal/productos")
    List<ProductoSnapshotResponse> obtenerProductos(@RequestParam("ids") List<Integer> ids);
}
