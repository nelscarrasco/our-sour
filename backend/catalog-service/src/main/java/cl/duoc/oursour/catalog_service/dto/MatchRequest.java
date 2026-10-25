package cl.duoc.oursour.catalog_service.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record MatchRequest(
        @NotNull List<Integer> ingredienteIds,
        Boolean incluirCasiPreparables,
        @Min(0) Integer maxFaltantes
) {}
