package cl.duoc.oursour.catalog_service.controller;

import cl.duoc.oursour.catalog_service.dto.MatchRequest;
import cl.duoc.oursour.catalog_service.dto.MatchResponse;
import cl.duoc.oursour.catalog_service.dto.PaginaResponse;
import cl.duoc.oursour.catalog_service.dto.RecetaDetalleResponse;
import cl.duoc.oursour.catalog_service.dto.RecetaRequest;
import cl.duoc.oursour.catalog_service.dto.RecetaResumenResponse;
import cl.duoc.oursour.catalog_service.security.UsuarioAutenticado;
import cl.duoc.oursour.catalog_service.service.CatalogMapper;
import cl.duoc.oursour.catalog_service.service.RecetaMatchService;
import cl.duoc.oursour.catalog_service.service.RecetaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/recetas")
@Tag(name = "Recetas", description = "Match, listado, detalle y mantenedor de recetas")
@SecurityRequirement(name = "bearerAuth")
public class RecetaController {

    private final RecetaService recetaService;
    private final RecetaMatchService recetaMatchService;

    public RecetaController(RecetaService recetaService, RecetaMatchService recetaMatchService) {
        this.recetaService = recetaService;
        this.recetaMatchService = recetaMatchService;
    }

    @Operation(summary = "Recetas preparables y casi preparables con la despensa (CU-06, CU-07, CU-18, CU-19)")
    @PostMapping("/match")
    public ResponseEntity<MatchResponse> match(@AuthenticationPrincipal UsuarioAutenticado usuario,
                                               @Valid @RequestBody MatchRequest req) {
        return ResponseEntity.ok(recetaMatchService.match(req, usuario));
    }

    @Operation(summary = "Listar recetas activas (paginado, filtro conAlcohol)")
    @GetMapping
    public ResponseEntity<PaginaResponse<RecetaResumenResponse>> listar(
            @RequestParam(required = false) Boolean conAlcohol,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var resultado = recetaService.listar(conAlcohol, Paginas.de(page, size, Sort.by("titulo")))
                .map(CatalogMapper::toResumen);
        return ResponseEntity.ok(PaginaResponse.de(resultado));
    }

    @Operation(summary = "Detalle de receta con ingredientes y productos que los cubren (CU-08)")
    @GetMapping("/{id}")
    public ResponseEntity<RecetaDetalleResponse> detalle(@AuthenticationPrincipal UsuarioAutenticado usuario,
                                                         @PathVariable Integer id) {
        return ResponseEntity.ok(recetaService.detalle(id, usuario));
    }

    @Operation(summary = "Crear receta con sus ingredientes (ADMIN, CU-15)")
    @PostMapping
    public ResponseEntity<RecetaDetalleResponse> crear(@Valid @RequestBody RecetaRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(recetaService.crear(req));
    }

    @Operation(summary = "Actualizar receta; reemplaza la lista de ingredientes (ADMIN)")
    @PutMapping("/{id}")
    public ResponseEntity<RecetaDetalleResponse> actualizar(@PathVariable Integer id,
                                                            @Valid @RequestBody RecetaRequest req) {
        return ResponseEntity.ok(recetaService.actualizar(id, req));
    }

    @Operation(summary = "Dar de baja una receta (ADMIN, baja logica)")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        recetaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
