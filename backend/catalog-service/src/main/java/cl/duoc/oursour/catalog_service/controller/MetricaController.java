package cl.duoc.oursour.catalog_service.controller;

import cl.duoc.oursour.catalog_service.dto.IngredienteTopResponse;
import cl.duoc.oursour.catalog_service.dto.RecetaTopResponse;
import cl.duoc.oursour.catalog_service.service.MetricaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/metricas")
@Tag(name = "Admin Metricas", description = "Ingredientes y recetas mas consultados (ROLE_ADMIN, CU-17)")
@SecurityRequirement(name = "bearerAuth")
public class MetricaController {

    private final MetricaService metricaService;

    public MetricaController(MetricaService metricaService) {
        this.metricaService = metricaService;
    }

    @Operation(summary = "Ingredientes mas buscados en el match (fechas yyyy-MM-dd, ambas incluidas)")
    @GetMapping("/ingredientes-top")
    public ResponseEntity<List<IngredienteTopResponse>> ingredientesTop(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Integer limite) {
        return ResponseEntity.ok(metricaService.ingredientesTop(desde, hasta, limite));
    }

    @Operation(summary = "Recetas mas visitadas (apertura del detalle)")
    @GetMapping("/recetas-top")
    public ResponseEntity<List<RecetaTopResponse>> recetasTop(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Integer limite) {
        return ResponseEntity.ok(metricaService.recetasTop(desde, hasta, limite));
    }
}
