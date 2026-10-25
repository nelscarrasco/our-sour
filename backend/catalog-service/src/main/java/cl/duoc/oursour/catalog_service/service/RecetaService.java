package cl.duoc.oursour.catalog_service.service;

import cl.duoc.oursour.catalog_service.dto.RecetaDetalleResponse;
import cl.duoc.oursour.catalog_service.dto.RecetaIngredienteRequest;
import cl.duoc.oursour.catalog_service.dto.RecetaIngredienteResponse;
import cl.duoc.oursour.catalog_service.dto.RecetaRequest;
import cl.duoc.oursour.catalog_service.entity.Ingrediente;
import cl.duoc.oursour.catalog_service.entity.Producto;
import cl.duoc.oursour.catalog_service.entity.Receta;
import cl.duoc.oursour.catalog_service.entity.RecetaIngrediente;
import cl.duoc.oursour.catalog_service.entity.RecetaIngredienteId;
import cl.duoc.oursour.catalog_service.entity.VisitaReceta;
import cl.duoc.oursour.catalog_service.error.ApiException;
import cl.duoc.oursour.catalog_service.repository.IngredienteRepository;
import cl.duoc.oursour.catalog_service.repository.RecetaIngredienteRepository;
import cl.duoc.oursour.catalog_service.repository.RecetaRepository;
import cl.duoc.oursour.catalog_service.repository.VisitaRecetaRepository;
import cl.duoc.oursour.catalog_service.security.UsuarioAutenticado;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class RecetaService {

    private final RecetaRepository recetaRepository;
    private final RecetaIngredienteRepository recetaIngredienteRepository;
    private final IngredienteRepository ingredienteRepository;
    private final VisitaRecetaRepository visitaRecetaRepository;
    private final ProductoService productoService;

    public RecetaService(RecetaRepository recetaRepository,
                         RecetaIngredienteRepository recetaIngredienteRepository,
                         IngredienteRepository ingredienteRepository,
                         VisitaRecetaRepository visitaRecetaRepository,
                         ProductoService productoService) {
        this.recetaRepository = recetaRepository;
        this.recetaIngredienteRepository = recetaIngredienteRepository;
        this.ingredienteRepository = ingredienteRepository;
        this.visitaRecetaRepository = visitaRecetaRepository;
        this.productoService = productoService;
    }

    @Transactional(readOnly = true)
    public Page<Receta> listar(Boolean conAlcohol, Pageable pageable) {
        return recetaRepository.buscarActivas(conAlcohol, pageable);
    }

    // CU-08: abrir el detalle cuenta como visita para "recetas mas consultadas" (CU-17)
    @Transactional
    public RecetaDetalleResponse detalle(Integer id, UsuarioAutenticado usuario) {
        Receta receta = obtenerActiva(id);
        VisitaReceta visita = new VisitaReceta();
        visita.setReceta(receta);
        visita.setUsuarioId(usuario == null ? null : usuario.uid());
        visita.setVisitadoEn(LocalDateTime.now());
        visitaRecetaRepository.save(visita);
        return armarDetalle(receta);
    }

    @Transactional
    public RecetaDetalleResponse crear(RecetaRequest req) {
        String titulo = req.titulo().trim();
        if (recetaRepository.existsByTituloIgnoreCase(titulo)) {
            throw ApiException.nombreDuplicado("Ya existe una receta llamada " + titulo + ".");
        }
        Map<Integer, Ingrediente> ingredientes = validarIngredientes(req.ingredientes());
        Receta receta = new Receta();
        aplicar(receta, req, titulo);
        receta.setActivo(true);
        receta = recetaRepository.save(receta);
        guardarIngredientes(receta, req.ingredientes(), ingredientes);
        return armarDetalle(receta);
    }

    // PUT reemplaza la lista completa de ingredientes
    @Transactional
    public RecetaDetalleResponse actualizar(Integer id, RecetaRequest req) {
        Receta receta = obtenerActiva(id);
        String titulo = req.titulo().trim();
        if (recetaRepository.existsByTituloIgnoreCaseAndIdNot(titulo, id)) {
            throw ApiException.nombreDuplicado("Ya existe una receta llamada " + titulo + ".");
        }
        Map<Integer, Ingrediente> ingredientes = validarIngredientes(req.ingredientes());
        aplicar(receta, req, titulo);
        recetaRepository.save(receta);
        recetaIngredienteRepository.borrarDeReceta(id);
        // el borrado masivo limpia el contexto de persistencia: se vuelve a cargar la receta
        receta = obtenerActiva(id);
        guardarIngredientes(receta, req.ingredientes(), recargar(ingredientes.keySet()));
        return armarDetalle(receta);
    }

    @Transactional
    public void eliminar(Integer id) {
        Receta receta = obtenerActiva(id);
        receta.setActivo(false);
        recetaRepository.save(receta);
    }

    private Receta obtenerActiva(Integer id) {
        return recetaRepository.findByIdAndActivoTrue(id)
                .orElseThrow(() -> ApiException.noEncontrado("La receta " + id + " no existe."));
    }

    private void aplicar(Receta receta, RecetaRequest req, String titulo) {
        receta.setTitulo(titulo);
        receta.setDescripcion(req.descripcion());
        receta.setPreparacion(req.preparacion());
        receta.setConAlcohol(req.conAlcohol());
        receta.setImagenUrl(req.imagenUrl());
        receta.setProducto(req.productoId() == null ? null : productoService.obtenerActivo(req.productoId()));
    }

    private Map<Integer, Ingrediente> validarIngredientes(List<RecetaIngredienteRequest> items) {
        if (items.stream().allMatch(RecetaIngredienteRequest::esOpcional)) {
            throw ApiException.validacion("La receta necesita al menos un ingrediente obligatorio.");
        }
        Set<Integer> ids = new HashSet<>();
        for (RecetaIngredienteRequest item : items) {
            if (!ids.add(item.ingredienteId())) {
                throw ApiException.validacion("El ingrediente " + item.ingredienteId() + " esta repetido.");
            }
        }
        Map<Integer, Ingrediente> encontrados = recargar(ids);
        for (Integer ingredienteId : ids) {
            if (!encontrados.containsKey(ingredienteId)) {
                throw ApiException.noEncontrado("El ingrediente " + ingredienteId + " no existe.");
            }
        }
        return encontrados;
    }

    private Map<Integer, Ingrediente> recargar(Set<Integer> ids) {
        return ingredienteRepository.findByIdInAndActivoTrue(ids).stream()
                .collect(Collectors.toMap(Ingrediente::getId, Function.identity()));
    }

    private void guardarIngredientes(Receta receta, List<RecetaIngredienteRequest> items,
                                     Map<Integer, Ingrediente> ingredientes) {
        List<RecetaIngrediente> filas = items.stream().map(item -> {
            RecetaIngrediente ri = new RecetaIngrediente();
            ri.setId(new RecetaIngredienteId(receta.getId(), item.ingredienteId()));
            ri.setReceta(receta);
            ri.setIngrediente(ingredientes.get(item.ingredienteId()));
            ri.setCantidad(item.cantidad());
            ri.setUnidad(item.unidad());
            ri.setOpcional(item.esOpcional());
            return ri;
        }).toList();
        recetaIngredienteRepository.saveAll(filas);
        recetaIngredienteRepository.flush();
    }

    private RecetaDetalleResponse armarDetalle(Receta receta) {
        List<RecetaIngrediente> filas = recetaIngredienteRepository.findDeReceta(receta.getId());
        Map<Integer, Producto> cubre = productoService.mapaPorIngrediente(
                filas.stream().map(ri -> ri.getIngrediente().getId()).toList());
        List<RecetaIngredienteResponse> ingredientes = filas.stream()
                .map(ri -> CatalogMapper.toResponse(ri, cubre.get(ri.getIngrediente().getId())))
                .toList();
        Producto destacado = receta.getProducto();
        boolean destacadoActivo = destacado != null && Boolean.TRUE.equals(destacado.getActivo());
        return new RecetaDetalleResponse(receta.getId(), receta.getTitulo(), receta.getDescripcion(),
                receta.getPreparacion(), receta.getConAlcohol(), receta.getImagenUrl(),
                destacadoActivo ? CatalogMapper.toResponse(destacado) : null, ingredientes);
    }
}
