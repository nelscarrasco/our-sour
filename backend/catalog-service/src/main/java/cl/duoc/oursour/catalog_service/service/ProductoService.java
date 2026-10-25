package cl.duoc.oursour.catalog_service.service;

import cl.duoc.oursour.catalog_service.dto.ProductoRequest;
import cl.duoc.oursour.catalog_service.entity.Producto;
import cl.duoc.oursour.catalog_service.error.ApiException;
import cl.duoc.oursour.catalog_service.repository.ProductoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ProductoService {

    public static final int MAX_LOTE_INTERNO = 50;

    private final ProductoRepository productoRepository;
    private final IngredienteService ingredienteService;

    public ProductoService(ProductoRepository productoRepository, IngredienteService ingredienteService) {
        this.productoRepository = productoRepository;
        this.ingredienteService = ingredienteService;
    }

    @Transactional(readOnly = true)
    public Page<Producto> listar(String q, Pageable pageable) {
        String filtro = (q == null || q.isBlank()) ? null : q.trim();
        return productoRepository.buscarActivos(filtro, pageable);
    }

    @Transactional(readOnly = true)
    public Producto obtenerActivo(Integer id) {
        return productoRepository.findByIdAndActivoTrue(id)
                .orElseThrow(() -> ApiException.noEncontrado("El producto " + id + " no existe."));
    }

    @Transactional(readOnly = true)
    public List<Producto> porIngredientes(Collection<Integer> ingredienteIds) {
        if (ingredienteIds == null || ingredienteIds.isEmpty()) {
            throw ApiException.validacion("Debe indicar al menos un ingrediente en ids.");
        }
        return productoRepository.findActivosPorIngredientes(ingredienteIds);
    }

    // primer producto activo que cubre cada ingrediente; los genericos (hielo, menta) no aparecen
    @Transactional(readOnly = true)
    public Map<Integer, Producto> mapaPorIngrediente(Collection<Integer> ingredienteIds) {
        if (ingredienteIds.isEmpty()) return Map.of();
        return productoRepository.findActivosPorIngredientes(ingredienteIds).stream()
                .collect(Collectors.toMap(p -> p.getIngrediente().getId(), Function.identity(),
                        (primero, otro) -> primero));
    }

    // endpoint interno para order-service: incluye inactivos, ignora inexistentes y duplicados
    @Transactional(readOnly = true)
    public List<Producto> snapshots(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            throw ApiException.validacion("Debe indicar al menos un id.");
        }
        List<Integer> distintos = ids.stream().distinct().toList();
        if (distintos.size() > MAX_LOTE_INTERNO) {
            throw ApiException.validacion("El lote acepta como maximo " + MAX_LOTE_INTERNO + " ids.");
        }
        return productoRepository.findByIdIn(distintos);
    }

    @Transactional
    public Producto crear(ProductoRequest req) {
        String sku = req.sku().trim();
        if (productoRepository.existsBySkuIgnoreCase(sku)) {
            throw ApiException.nombreDuplicado("Ya existe un producto con SKU " + sku + ".");
        }
        Producto p = new Producto();
        aplicar(p, req, sku);
        p.setActivo(true);
        return productoRepository.save(p);
    }

    @Transactional
    public Producto actualizar(Integer id, ProductoRequest req) {
        Producto p = obtenerActivo(id);
        String sku = req.sku().trim();
        if (productoRepository.existsBySkuIgnoreCaseAndIdNot(sku, id)) {
            throw ApiException.nombreDuplicado("Ya existe un producto con SKU " + sku + ".");
        }
        aplicar(p, req, sku);
        return productoRepository.save(p);
    }

    @Transactional
    public void eliminar(Integer id) {
        Producto p = obtenerActivo(id);
        p.setActivo(false);
        productoRepository.save(p);
    }

    private void aplicar(Producto p, ProductoRequest req, String sku) {
        p.setSku(sku);
        p.setNombre(req.nombre().trim());
        p.setDescripcion(req.descripcion());
        p.setPrecioUnitario(req.precioUnitario());
        p.setStockSimulado(req.stockSimulado());
        p.setIngrediente(req.ingredienteId() == null ? null
                : ingredienteService.obtenerActivo(req.ingredienteId()));
    }
}
