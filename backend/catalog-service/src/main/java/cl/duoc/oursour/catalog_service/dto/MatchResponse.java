package cl.duoc.oursour.catalog_service.dto;

import java.util.List;

public record MatchResponse(
        List<RecetaMatchResponse> preparables,
        List<RecetaMatchResponse> casiPreparables,
        // usan al menos uno de tus ingredientes, pero les faltan mas de maxFaltantes
        List<RecetaMatchResponse> otrasConTusIngredientes,
        List<Integer> ingredientesIgnorados,
        boolean sugerenciasDeInicio
) {}
