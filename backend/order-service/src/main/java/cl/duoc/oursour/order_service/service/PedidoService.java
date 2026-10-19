package cl.duoc.oursour.order_service.service;

import cl.duoc.oursour.order_service.client.CatalogClient;
import cl.duoc.oursour.order_service.client.ProductoSnapshotResponse;
import cl.duoc.oursour.order_service.entity.ItemPedido;
import cl.duoc.oursour.order_service.entity.Pedido;
import cl.duoc.oursour.order_service.error.ApiException;
import cl.duoc.oursour.order_service.model.EstadoPedido;
import cl.duoc.oursour.order_service.repository.PedidoRepository;
import cl.duoc.oursour.order_service.security.UsuarioAutenticado;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final CatalogClient catalogClient;

    public PedidoService(PedidoRepository pedidoRepository, CatalogClient catalogClient) {
        this.pedidoRepository = pedidoRepository;
        this.catalogClient = catalogClient;
    }

    // ---------- Carrito ----------

    /** A-08: obtiene el carrito ABIERTO del usuario o lo crea vacio. Uno por usuario. */
    @Transactional
    public Pedido obtenerOCrearCarrito(UsuarioAutenticado usuario) {
        return pedidoRepository.findByUsuarioIdAndEstado(usuario.uid(), EstadoPedido.ABIERTO)
                .orElseGet(() -> {
                    Pedido carrito = new Pedido();
                    carrito.setUsuarioId(usuario.uid());
                    carrito.setUsuarioEmail(usuario.email());
                    carrito.setEstado(EstadoPedido.ABIERTO);
                    carrito.setTotal(BigDecimal.ZERO);
                    return pedidoRepository.save(carrito);
                });
    }

    /** A-10: agrega un item (valida via catalog, copia precio/nombre/sku). Si existe, suma. */
    @Transactional
    public Pedido agregarItem(UsuarioAutenticado usuario, Integer productoId, int cantidad) {
        Pedido carrito = obtenerOCrearCarrito(usuario);
        ProductoSnapshotResponse prod = validarProducto(productoId);

        Optional<ItemPedido> existente = carrito.getItems().stream()
                .filter(i -> i.getProductoId().equals(productoId))
                .findFirst();

        int cantidadFinal = cantidad + existente.map(i -> i.getCantidad().intValue()).orElse(0);
        verificarStock(prod, cantidadFinal);

        if (existente.isPresent()) {
            existente.get().setCantidad((short) cantidadFinal);
        } else {
            ItemPedido item = new ItemPedido();
            item.setProductoId(prod.id());
            item.setNombreProducto(prod.nombre());
            item.setSku(prod.sku());
            item.setCantidad((short) cantidad);
            item.setPrecioUnitario(prod.precioUnitario());
            carrito.addItem(item);
        }
        recalcularTotal(carrito);
        return pedidoRepository.save(carrito);
    }

    /** A-10: cambia la cantidad de un item (revalida stock, no recopia precio). */
    @Transactional
    public Pedido actualizarItem(UsuarioAutenticado usuario, Long itemId, int cantidad) {
        Pedido carrito = obtenerOCrearCarrito(usuario);
        ItemPedido item = carrito.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> ApiException.noEncontrado("El item no existe en el carrito."));

        ProductoSnapshotResponse prod = validarProducto(item.getProductoId());
        verificarStock(prod, cantidad);
        item.setCantidad((short) cantidad);
        recalcularTotal(carrito);
        return pedidoRepository.save(carrito);
    }

    /** A-10: quita un item del carrito. */
    @Transactional
    public Pedido quitarItem(UsuarioAutenticado usuario, Long itemId) {
        Pedido carrito = obtenerOCrearCarrito(usuario);
        ItemPedido item = carrito.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> ApiException.noEncontrado("El item no existe en el carrito."));
        carrito.removeItem(item);
        recalcularTotal(carrito);
        return pedidoRepository.save(carrito);
    }

    /** A-10: confirma el carrito -> pedido SOLICITADO. Revalida todo en UNA llamada a catalog. */
    @Transactional
    public Pedido confirmar(UsuarioAutenticado usuario) {
        Pedido carrito = obtenerOCrearCarrito(usuario);
        if (carrito.getItems().isEmpty()) {
            throw ApiException.carritoVacio();
        }
        // Revalidacion en lote: una sola llamada interna (contrato interno, seccion 1).
        List<Integer> ids = carrito.getItems().stream().map(ItemPedido::getProductoId).distinct().toList();
        List<ProductoSnapshotResponse> productos = catalogClient.obtenerProductos(ids);

        for (ItemPedido item : carrito.getItems()) {
            ProductoSnapshotResponse prod = productos.stream()
                    .filter(p -> p.id().equals(item.getProductoId()))
                    .findFirst()
                    .orElseThrow(() -> ApiException.noEncontrado(
                            "El producto " + item.getProductoId() + " ya no existe en el catalogo."));
            if (Boolean.FALSE.equals(prod.activo())) {
                throw ApiException.productoInactivo("El producto " + prod.nombre() + " fue dado de baja.");
            }
            verificarStock(prod, item.getCantidad().intValue());
        }

        carrito.setEstado(EstadoPedido.SOLICITADO);
        carrito.setUsuarioEmail(usuario.email());
        recalcularTotal(carrito);
        return pedidoRepository.save(carrito);
    }

    // ---------- Pedidos (consumidor) ----------

    @Transactional(readOnly = true)
    public Page<Pedido> historial(UsuarioAutenticado usuario, Pageable pageable) {
        return pedidoRepository.findByUsuarioIdAndEstadoNot(usuario.uid(), EstadoPedido.ABIERTO, pageable);
    }

    @Transactional(readOnly = true)
    public Pedido detalle(UsuarioAutenticado usuario, Long id) {
        Pedido pedido = pedidoRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("El pedido no existe."));
        if (!pedido.getUsuarioId().equals(usuario.uid()) && !usuario.esAdmin()) {
            throw ApiException.accesoDenegado("El pedido pertenece a otro usuario.");
        }
        return pedido;
    }

    /** A-11: cancelar (solo en SOLICITADO), dueño o admin. */
    @Transactional
    public Pedido cancelar(UsuarioAutenticado usuario, Long id) {
        Pedido pedido = detalle(usuario, id);
        if (!pedido.getEstado().puedeTransicionarA(EstadoPedido.CANCELADO)) {
            throw ApiException.transicionInvalida(
                    "No se puede cancelar un pedido en estado " + pedido.getEstado() + ".");
        }
        pedido.setEstado(EstadoPedido.CANCELADO);
        return pedidoRepository.save(pedido);
    }

    // ---------- Admin ----------

    @Transactional(readOnly = true)
    public Page<Pedido> listarAdmin(EstadoPedido estado, Pageable pageable) {
        if (estado == null) {
            return pedidoRepository.findByEstadoNot(EstadoPedido.ABIERTO, pageable);
        }
        return pedidoRepository.findByEstado(estado, pageable);
    }

    /** A-11 (CU-16): cambio de estado admin segun transiciones validas. */
    @Transactional
    public Pedido cambiarEstado(Long id, EstadoPedido nuevoEstado) {
        Pedido pedido = pedidoRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("El pedido no existe."));
        if (!pedido.getEstado().puedeTransicionarA(nuevoEstado)) {
            throw ApiException.transicionInvalida(
                    "Transicion no permitida: " + pedido.getEstado() + " -> " + nuevoEstado + ".");
        }
        pedido.setEstado(nuevoEstado);
        return pedidoRepository.save(pedido);
    }

    // ---------- Apoyo ----------

    private ProductoSnapshotResponse validarProducto(Integer productoId) {
        List<ProductoSnapshotResponse> productos = catalogClient.obtenerProductos(List.of(productoId));
        ProductoSnapshotResponse prod = productos.stream()
                .filter(p -> p.id().equals(productoId))
                .findFirst()
                .orElseThrow(() -> ApiException.noEncontrado(
                        "El producto " + productoId + " no existe en el catalogo."));
        if (Boolean.FALSE.equals(prod.activo())) {
            throw ApiException.productoInactivo("El producto " + prod.nombre() + " esta dado de baja.");
        }
        return prod;
    }

    private void verificarStock(ProductoSnapshotResponse prod, int cantidad) {
        if (prod.stockSimulado() != null && cantidad > prod.stockSimulado()) {
            throw ApiException.stockInsuficiente(
                    "No hay stock suficiente de " + prod.nombre() + ".");
        }
    }

    private void recalcularTotal(Pedido carrito) {
        BigDecimal total = carrito.getItems().stream()
                .map(ItemPedido::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        carrito.setTotal(total);
    }
}
