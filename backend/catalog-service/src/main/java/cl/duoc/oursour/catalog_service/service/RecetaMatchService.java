package cl.duoc.oursour.catalog_service.service;

import cl.duoc.oursour.catalog_service.dto.FaltanteResponse;
import cl.duoc.oursour.catalog_service.dto.MatchRequest;
import cl.duoc.oursour.catalog_service.dto.MatchResponse;
import cl.duoc.oursour.catalog_service.dto.RecetaMatchResponse;
import cl.duoc.oursour.catalog_service.entity.Consulta;
import cl.duoc.oursour.catalog_service.entity.ConsultaIngrediente;
import cl.duoc.oursour.catalog_service.entity.ConsultaIngredienteId;
import cl.duoc.oursour.catalog_service.entity.Ingrediente;
import cl.duoc.oursour.catalog_service.entity.Producto;
import cl.duoc.oursour.catalog_service.entity.Receta;
import cl.duoc.oursour.catalog_service.entity.RecetaIngrediente;
import cl.duoc.oursour.catalog_service.repository.ConsultaIngredienteRepository;
import cl.duoc.oursour.catalog_service.repository.ConsultaRepository;
import cl.duoc.oursour.catalog_service.repository.IngredienteRepository;
import cl.duoc.oursour.catalog_service.repository.RecetaIngredienteRepository;
import cl.duoc.oursour.catalog_service.security.UsuarioAutenticado;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Algoritmo de match (CU-06, CU-07, CU-18, CU-19).
 * Una receta es preparable si la despensa cubre todos sus ingredientes obligatorios;
 * casi preparable si le faltan entre 1 y maxFaltantes. Las que usan alguno de tus ingredientes
 * pero les faltan mas van en otrasConTusIngredientes. Los opcionales nunca cuentan.
 * Los ingredientes genericos (hielo) no bastan solos para que una receta coincida, porque estan
 * en casi todas. Si el usuario no los tiene, igual cuentan como faltantes.
 */
@Service
public class RecetaMatchService {

    static final int MAX_FALTANTES_DEFECTO = 2;
    static final int MAX_FALTANTES_TOPE = 3;
    static final int SUGERENCIAS_DE_INICIO = 5;
    static final int MAX_OTRAS = 10;

    private static final Comparator<RecetaMatchResponse> ORDEN =
            Comparator.comparingDouble(RecetaMatchResponse::cobertura).reversed()
                    .thenComparing(r -> r.receta().titulo());

    private final IngredienteRepository ingredienteRepository;
    private final RecetaIngredienteRepository recetaIngredienteRepository;
    private final ConsultaRepository consultaRepository;
    private final ConsultaIngredienteRepository consultaIngredienteRepository;
    private final ProductoService productoService;

    public RecetaMatchService(IngredienteRepository ingredienteRepository,
                              RecetaIngredienteRepository recetaIngredienteRepository,
                              ConsultaRepository consultaRepository,
                              ConsultaIngredienteRepository consultaIngredienteRepository,
                              ProductoService productoService) {
        this.ingredienteRepository = ingredienteRepository;
        this.recetaIngredienteRepository = recetaIngredienteRepository;
        this.consultaRepository = consultaRepository;
        this.consultaIngredienteRepository = consultaIngredienteRepository;
        this.productoService = productoService;
    }

    @Transactional
    public MatchResponse match(MatchRequest req, UsuarioAutenticado usuario) {
        boolean incluirCasi = req.incluirCasiPreparables() == null || req.incluirCasiPreparables();
        int maxFaltantes = req.maxFaltantes() == null
                ? MAX_FALTANTES_DEFECTO
                : Math.min(req.maxFaltantes(), MAX_FALTANTES_TOPE);

        // duplicados y nulos se ignoran; se conserva el orden en que llegaron
        Set<Integer> pedidos = req.ingredienteIds().stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        List<Ingrediente> validos = pedidos.isEmpty()
                ? List.of()
                : ingredienteRepository.findByIdInAndActivoTrue(pedidos);
        Set<Integer> despensa = validos.stream().map(Ingrediente::getId).collect(Collectors.toSet());
        List<Integer> ignorados = pedidos.stream().filter(id -> !despensa.contains(id)).toList();

        registrarConsulta(usuario, validos);

        Set<Integer> genericos = ingredienteRepository.findByGenericoTrueAndActivoTrue().stream()
                .map(Ingrediente::getId)
                .collect(Collectors.toSet());
        // la despensa sin los genericos: es lo que decide que recetas coinciden
        Set<Integer> propios = despensa.stream().filter(id -> !genericos.contains(id)).collect(Collectors.toSet());
        if (propios.isEmpty()) {
            return sugerenciasDeInicio(ignorados, despensa);
        }

        List<Integer> candidatas = recetaIngredienteRepository.findRecetasCandidatas(propios);
        if (candidatas.isEmpty()) {
            return new MatchResponse(List.of(), List.of(), List.of(), ignorados, false);
        }

        List<Grupo> grupos = agrupar(recetaIngredienteRepository.findDeRecetas(candidatas));

        List<Clasificada> preparables = new ArrayList<>();
        List<Clasificada> casi = new ArrayList<>();
        List<Clasificada> otras = new ArrayList<>();
        for (Grupo grupo : grupos) {
            Receta receta = grupo.receta();
            List<RecetaIngrediente> obligatorios = grupo.filas().stream().filter(ri -> !ri.getOpcional()).toList();
            List<Ingrediente> faltantes = obligatorios.stream()
                    .map(RecetaIngrediente::getIngrediente)
                    .filter(i -> !despensa.contains(i.getId()))
                    .sorted(Comparator.comparing(Ingrediente::getNombre))
                    .toList();
            double cobertura = cobertura(obligatorios.size() - faltantes.size(), obligatorios.size());
            Clasificada clasificada = new Clasificada(receta, cobertura, faltantes);
            if (faltantes.isEmpty()) {
                preparables.add(clasificada);
            } else if (!incluirCasi) {
                continue;
            } else if (faltantes.size() <= maxFaltantes) {
                casi.add(clasificada);
            } else {
                otras.add(clasificada);
            }
        }

        // las otras van de la que menos le falta a la que mas
        List<Clasificada> otrasOrdenadas = otras.stream()
                .sorted(Comparator.comparingInt((Clasificada c) -> c.faltantes().size())
                        .thenComparing(c -> c.receta().getTitulo()))
                .limit(MAX_OTRAS)
                .toList();
        List<Clasificada> conFaltantes = new ArrayList<>(casi);
        conFaltantes.addAll(otrasOrdenadas);
        Map<Integer, Producto> productos = productosPara(conFaltantes);
        return new MatchResponse(responder(preparables, productos), responder(casi, productos),
                otrasOrdenadas.stream().map(c -> aRespuesta(c, productos)).toList(), ignorados, false);
    }

    // despensa vacia (o solo con genericos): las recetas mas faciles de empezar,
    // con los obligatorios que no estan en la despensa como faltantes
    private MatchResponse sugerenciasDeInicio(List<Integer> ignorados, Set<Integer> despensa) {
        List<Clasificada> sugeridas = agrupar(recetaIngredienteRepository.findDeRecetasActivas()).stream()
                .map(g -> new Clasificada(g.receta(), 0.0, g.filas().stream()
                        .filter(ri -> !ri.getOpcional())
                        .map(RecetaIngrediente::getIngrediente)
                        .filter(i -> !despensa.contains(i.getId()))
                        .sorted(Comparator.comparing(Ingrediente::getNombre))
                        .toList()))
                .sorted(Comparator.comparingInt((Clasificada c) -> c.faltantes().size())
                        .thenComparing(c -> c.receta().getTitulo()))
                .limit(SUGERENCIAS_DE_INICIO)
                .toList();
        Map<Integer, Producto> productos = productosPara(sugeridas);
        List<RecetaMatchResponse> respuesta = sugeridas.stream()
                .map(c -> aRespuesta(c, productos))
                .toList();
        return new MatchResponse(respuesta, List.of(), List.of(), ignorados, true);
    }

    private void registrarConsulta(UsuarioAutenticado usuario, List<Ingrediente> validos) {
        Consulta consulta = new Consulta();
        consulta.setUsuarioId(usuario == null ? null : usuario.uid());
        consulta.setConsultadoEn(LocalDateTime.now());
        Consulta guardada = consultaRepository.save(consulta);
        List<ConsultaIngrediente> filas = validos.stream()
                .map(i -> new ConsultaIngrediente(
                        new ConsultaIngredienteId(guardada.getId(), i.getId()), guardada, i))
                .toList();
        consultaIngredienteRepository.saveAll(filas);
    }

    // se agrupa por id: las entidades no se usan como clave de un mapa
    private List<Grupo> agrupar(List<RecetaIngrediente> filas) {
        Map<Integer, Grupo> grupos = new LinkedHashMap<>();
        for (RecetaIngrediente ri : filas) {
            grupos.computeIfAbsent(ri.getReceta().getId(), k -> new Grupo(ri.getReceta(), new ArrayList<>()))
                    .filas().add(ri);
        }
        return new ArrayList<>(grupos.values());
    }

    private Map<Integer, Producto> productosPara(List<Clasificada> clasificadas) {
        Set<Integer> ids = clasificadas.stream()
                .flatMap(c -> c.faltantes().stream())
                .map(Ingrediente::getId)
                .collect(Collectors.toSet());
        return productoService.mapaPorIngrediente(ids);
    }

    private List<RecetaMatchResponse> responder(List<Clasificada> lista, Map<Integer, Producto> productos) {
        return lista.stream().map(c -> aRespuesta(c, productos)).sorted(ORDEN).toList();
    }

    private RecetaMatchResponse aRespuesta(Clasificada c, Map<Integer, Producto> productos) {
        List<FaltanteResponse> faltantes = c.faltantes().stream()
                .map(i -> new FaltanteResponse(i.getId(), i.getNombre(),
                        CatalogMapper.toResponse(productos.get(i.getId()))))
                .toList();
        return new RecetaMatchResponse(CatalogMapper.toResumen(c.receta()), c.cobertura(), faltantes);
    }

    static double cobertura(int cubiertos, int total) {
        if (total == 0) return 1.0;
        return Math.round(cubiertos * 100.0 / total) / 100.0;
    }

    private record Grupo(Receta receta, List<RecetaIngrediente> filas) {}

    private record Clasificada(Receta receta, double cobertura, List<Ingrediente> faltantes) {}
}
