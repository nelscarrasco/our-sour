package cl.duoc.oursour.catalog_service.service;

import cl.duoc.oursour.catalog_service.dto.IngredienteTopResponse;
import cl.duoc.oursour.catalog_service.dto.RecetaTopResponse;
import cl.duoc.oursour.catalog_service.error.ApiException;
import cl.duoc.oursour.catalog_service.repository.ConsultaIngredienteRepository;
import cl.duoc.oursour.catalog_service.repository.VisitaRecetaRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * CU-17. Ingredientes top salen de consulta_ingrediente (cada busqueda de match);
 * recetas top salen de visita_receta (cada apertura del detalle).
 */
@Service
public class MetricaService {

    static final int LIMITE_DEFECTO = 10;
    static final int LIMITE_TOPE = 50;
    static final int DIAS_DEFECTO = 30;

    private final ConsultaIngredienteRepository consultaIngredienteRepository;
    private final VisitaRecetaRepository visitaRecetaRepository;

    public MetricaService(ConsultaIngredienteRepository consultaIngredienteRepository,
                          VisitaRecetaRepository visitaRecetaRepository) {
        this.consultaIngredienteRepository = consultaIngredienteRepository;
        this.visitaRecetaRepository = visitaRecetaRepository;
    }

    @Transactional(readOnly = true)
    public List<IngredienteTopResponse> ingredientesTop(LocalDate desde, LocalDate hasta, Integer limite) {
        Rango r = rango(desde, hasta);
        return consultaIngredienteRepository.topIngredientes(
                r.desde().atStartOfDay(), r.hasta().plusDays(1).atStartOfDay(), PageRequest.of(0, limite(limite)));
    }

    @Transactional(readOnly = true)
    public List<RecetaTopResponse> recetasTop(LocalDate desde, LocalDate hasta, Integer limite) {
        Rango r = rango(desde, hasta);
        return visitaRecetaRepository.topRecetas(
                r.desde().atStartOfDay(), r.hasta().plusDays(1).atStartOfDay(), PageRequest.of(0, limite(limite)));
    }

    // ambas fechas incluidas; sin fechas, los ultimos 30 dias
    private Rango rango(LocalDate desde, LocalDate hasta) {
        LocalDate fin = hasta == null ? LocalDate.now() : hasta;
        LocalDate inicio = desde == null ? fin.minusDays(DIAS_DEFECTO) : desde;
        if (inicio.isAfter(fin)) {
            throw ApiException.validacion("La fecha desde no puede ser posterior a hasta.");
        }
        return new Rango(inicio, fin);
    }

    private int limite(Integer limite) {
        if (limite == null) return LIMITE_DEFECTO;
        if (limite < 1) throw ApiException.validacion("El limite debe ser mayor que 0.");
        return Math.min(limite, LIMITE_TOPE);
    }

    private record Rango(LocalDate desde, LocalDate hasta) {}
}
