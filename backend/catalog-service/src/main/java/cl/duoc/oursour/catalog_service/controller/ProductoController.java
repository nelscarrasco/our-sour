package cl.duoc.oursour.catalog_service.controller;

import cl.duoc.oursour.catalog_service.dto.PaginaResponse;
import cl.duoc.oursour.catalog_service.dto.ProductoRequest;
import cl.duoc.oursour.catalog_service.dto.ProductoResponse;
import cl.duoc.oursour.catalog_service.service.CatalogMapper;
import cl.duoc.oursour.catalog_service.service.ProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/productos")
@Tag(name = "Productos", description = "Catalogo Our Sour (CU-14)")
@SecurityRequirement(name = "bearerAuth")
public class ProductoController {

    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @Operation(summary = "Listar productos activos (paginado, filtro q por nombre o SKU)")
    @GetMapping
    public ResponseEntity<PaginaResponse<ProductoResponse>> listar(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var resultado = productoService.listar(q, Paginas.de(page, size, Sort.by("nombre")))
                .map(CatalogMapper::toResponse);
        return ResponseEntity.ok(PaginaResponse.de(resultado));
    }

    @Operation(summary = "Productos activos que cubren alguno de los ingredientes (CU-07)")
    @GetMapping("/por-ingrediente")
    public ResponseEntity<List<ProductoResponse>> porIngrediente(@RequestParam List<Integer> ids) {
        return ResponseEntity.ok(productoService.porIngredientes(ids).stream()
                .map(CatalogMapper::toResponse)
                .toList());
    }

    @Operation(summary = "Detalle de un producto activo")
    @GetMapping("/{id}")
    public ResponseEntity<ProductoResponse> detalle(@PathVariable Integer id) {
        return ResponseEntity.ok(CatalogMapper.toResponse(productoService.obtenerActivo(id)));
    }

    @Operation(summary = "Crear producto (ADMIN)")
    @PostMapping
    public ResponseEntity<ProductoResponse> crear(@Valid @RequestBody ProductoRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CatalogMapper.toResponse(productoService.crear(req)));
    }

    @Operation(summary = "Actualizar producto (ADMIN)")
    @PutMapping("/{id}")
    public ResponseEntity<ProductoResponse> actualizar(@PathVariable Integer id,
                                                       @Valid @RequestBody ProductoRequest req) {
        return ResponseEntity.ok(CatalogMapper.toResponse(productoService.actualizar(id, req)));
    }

    @Operation(summary = "Dar de baja un producto (ADMIN, baja logica)")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        productoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
