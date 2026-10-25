package cl.duoc.oursour.catalog_service.dto;

import java.util.List;

public record RecetaMatchResponse(
        RecetaResumenResponse receta,
        double cobertura,
        List<FaltanteResponse> faltantes
) {}
