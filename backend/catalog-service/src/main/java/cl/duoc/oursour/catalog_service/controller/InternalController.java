package cl.duoc.oursour.catalog_service.controller;

import cl.duoc.oursour.catalog_service.dto.ProductoSnapshotResponse;
import cl.duoc.oursour.catalog_service.service.CatalogMapper;
import cl.duoc.oursour.catalog_service.service.ProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// solo para order-service por Feign; el gateway no lo expone (docs/internal-contract.md)
@RestController
@RequestMapping("/api/v1/internal")
@Tag(name = "Interno", description = "Snapshot de productos para order-service (no expuesto por el gateway)")
@SecurityRequirement(name = "bearerAuth")
public class InternalController {

    private final ProductoService productoService;

    public InternalController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @Operation(summary = "Lote de 1 a 50 productos, incluidos los inactivos")
    @GetMapping("/productos")
    public ResponseEntity<List<ProductoSnapshotResponse>> productos(
            @RequestParam(required = false) List<Integer> ids) {
        return ResponseEntity.ok(productoService.snapshots(ids).stream()
                .map(CatalogMapper::toSnapshot)
                .toList());
    }
}
