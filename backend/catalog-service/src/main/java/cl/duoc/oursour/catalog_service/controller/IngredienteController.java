package cl.duoc.oursour.catalog_service.controller;

import cl.duoc.oursour.catalog_service.dto.IngredienteRequest;
import cl.duoc.oursour.catalog_service.dto.IngredienteResponse;
import cl.duoc.oursour.catalog_service.model.CategoriaIngrediente;
import cl.duoc.oursour.catalog_service.service.CatalogMapper;
import cl.duoc.oursour.catalog_service.service.IngredienteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/ingredientes")
@Tag(name = "Ingredientes", description = "Catalogo de ingredientes declarables (CU-04)")
@SecurityRequirement(name = "bearerAuth")
public class IngredienteController {

    private final IngredienteService ingredienteService;

    public IngredienteController(IngredienteService ingredienteService) {
        this.ingredienteService = ingredienteService;
    }

    @Operation(summary = "Listar ingredientes activos, ordenados por nombre (sin paginar)")
    @GetMapping
    public ResponseEntity<List<IngredienteResponse>> listar(
            @RequestParam(required = false) CategoriaIngrediente categoria,
            @RequestParam(required = false) String q) {
        return ResponseEntity.ok(ingredienteService.listar(categoria, q).stream()
                .map(CatalogMapper::toResponse)
                .toList());
    }

    @Operation(summary = "Crear ingrediente (ADMIN)")
    @PostMapping
    public ResponseEntity<IngredienteResponse> crear(@Valid @RequestBody IngredienteRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CatalogMapper.toResponse(ingredienteService.crear(req)));
    }

    @Operation(summary = "Actualizar ingrediente (ADMIN)")
    @PutMapping("/{id}")
    public ResponseEntity<IngredienteResponse> actualizar(@PathVariable Integer id,
                                                          @Valid @RequestBody IngredienteRequest req) {
        return ResponseEntity.ok(CatalogMapper.toResponse(ingredienteService.actualizar(id, req)));
    }

    @Operation(summary = "Dar de baja un ingrediente (ADMIN, baja logica)")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        ingredienteService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
