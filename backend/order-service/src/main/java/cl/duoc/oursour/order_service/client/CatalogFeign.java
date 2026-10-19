package cl.duoc.oursour.order_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Feign hacia el endpoint INTERNO de catalog (contrato interno).
 * GET /api/v1/internal/productos?ids=... Lote 1-50. Incluye inactivos.
 * El Authorization lo propaga FeignConfig; los errores los traduce CatalogErrorDecoder.
 */
@FeignClient(name = "catalog", url = "${oursour.catalog.url}", configuration = FeignConfig.class)
public interface CatalogFeign {

    @GetMapping("/api/v1/internal/productos")
    List<ProductoSnapshotResponse> obtenerProductos(@RequestParam("ids") List<Integer> ids);
}
