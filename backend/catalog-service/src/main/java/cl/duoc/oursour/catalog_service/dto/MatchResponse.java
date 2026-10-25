package cl.duoc.oursour.catalog_service.dto;

import java.util.List;

public record MatchResponse(
        List<RecetaMatchResponse> preparables,
        List<RecetaMatchResponse> casiPreparables,
        List<Integer> ingredientesIgnorados,
        boolean sugerenciasDeInicio
) {}
