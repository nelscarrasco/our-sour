package cl.duoc.oursour.order_service.service;

import cl.duoc.oursour.order_service.client.CatalogClient;
import cl.duoc.oursour.order_service.client.ProductoSnapshotResponse;
import cl.duoc.oursour.order_service.entity.ItemPedido;
import cl.duoc.oursour.order_service.entity.Pedido;
import cl.duoc.oursour.order_service.error.ApiException;
import cl.duoc.oursour.order_service.model.EstadoPedido;
import cl.duoc.oursour.order_service.repository.PedidoRepository;
import cl.duoc.oursour.order_service.security.UsuarioAutenticado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Reglas del carrito contra un catalogo en memoria (lo que haria CatalogClient real).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PedidoServiceTest {

    @Mock PedidoRepository pedidoRepository;
    @Mock CatalogClient catalogClient;

    @InjectMocks PedidoService service;

    final UsuarioAutenticado valentina = new UsuarioAutenticado(2L, "valentina@demo.cl", List.of("ROLE_USER"));
    final UsuarioAutenticado matias = new UsuarioAutenticado(3L, "matias@demo.cl", List.of("ROLE_USER"));
    final Map<Integer, ProductoSnapshotResponse> catalogo = new HashMap<>();
    Pedido carrito;
    long siguienteItem = 300;

    @BeforeEach
    void setUp() {
        catalogo.put(1, prod(1, "Mix Sour Clasico 500 ml", "4990.00", 120, true));
        catalogo.put(9, prod(9, "Coctelera de Acero 500 ml", "12990.00", 25, true));
        catalogo.put(12, prod(12, "Set Cucharas Mezcladoras x2", "7990.00", 0, true));

        carrito = new Pedido();
        carrito.setId(88L);
        carrito.setUsuarioId(valentina.uid());
        carrito.setEstado(EstadoPedido.ABIERTO);

        when(pedidoRepository.findFirstByUsuarioIdAndEstadoOrderByIdAsc(eq(valentina.uid()), eq(EstadoPedido.ABIERTO)))
                .thenAnswer(inv -> carrito.getEstado() == EstadoPedido.ABIERTO
                        ? Optional.of(carrito) : Optional.empty());
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> {
            Pedido p = inv.getArgument(0);
            p.getItems().stream().filter(i -> i.getId() == null).forEach(i -> i.setId(siguienteItem++));
            return p;
        });
        when(catalogClient.obtenerProductos(anyList())).thenAnswer(inv -> {
            List<Integer> ids = inv.getArgument(0);
            return ids.stream().distinct().map(catalogo::get).filter(java.util.Objects::nonNull).toList();
        });
    }

    @Test
    void agregarCopiaPrecioNombreYSkuDelCatalogo() {
        Pedido p = service.agregarItem(valentina, 1, 2);

        ItemPedido item = p.getItems().get(0);
        assertThat(item.getNombreProducto()).isEqualTo("Mix Sour Clasico 500 ml");
        assertThat(item.getSku()).isEqualTo("SKU-1");
        assertThat(item.getPrecioUnitario()).isEqualByComparingTo("4990.00");
        assertThat(p.getTotal()).isEqualByComparingTo("9980.00");
    }

    @Test
    void agregarDosVecesElMismoProductoSumaCantidad() {
        service.agregarItem(valentina, 1, 2);
        Pedido p = service.agregarItem(valentina, 1, 3);

        assertThat(p.getItems()).hasSize(1);
        assertThat(p.getItems().get(0).getCantidad()).isEqualTo((short) 5);
        assertThat(p.getTotal()).isEqualByComparingTo("24950.00");
    }

    @Test
    void stockInsuficienteEs409() {
        assertThatThrownBy(() -> service.agregarItem(valentina, 12, 1))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCodigo()).isEqualTo("STOCK_INSUFICIENTE"));
    }

    @Test
    void productoInexistenteEs404() {
        assertThatThrownBy(() -> service.agregarItem(valentina, 777, 1))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCodigo()).isEqualTo("NO_ENCONTRADO"));
    }

    @Test
    void productoInactivoAlAgregarEs409() {
        catalogo.put(9, prod(9, "Coctelera de Acero 500 ml", "12990.00", 25, false));
        assertThatThrownBy(() -> service.agregarItem(valentina, 9, 1))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCodigo()).isEqualTo("PRODUCTO_INACTIVO"));
    }

    @Test
    void confirmarCarritoVacioEs409() {
        assertThatThrownBy(() -> service.confirmar(valentina))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCodigo()).isEqualTo("CARRITO_VACIO"));
    }

    // caso de frontera 3: producto dado de baja con el carrito abierto
    @Test
    void productoDadoDeBajaConCarritoAbiertoImpideConfirmarYNoCambiaElEstado() {
        service.agregarItem(valentina, 9, 1);
        catalogo.put(9, prod(9, "Coctelera de Acero 500 ml", "12990.00", 25, false));

        assertThatThrownBy(() -> service.confirmar(valentina))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCodigo()).isEqualTo("PRODUCTO_INACTIVO"));
        assertThat(carrito.getEstado()).isEqualTo(EstadoPedido.ABIERTO);
    }

    // caso de frontera 4: renombrar en el catalogo no altera lo ya comprado
    @Test
    void renombrarUnProductoNoCambiaElPedidoConfirmado() {
        service.agregarItem(valentina, 1, 1);
        Pedido confirmado = service.confirmar(valentina);
        catalogo.put(1, prod(1, "Mix Sour RENOMBRADO", "9990.00", 120, true));

        assertThat(confirmado.getEstado()).isEqualTo(EstadoPedido.SOLICITADO);
        assertThat(confirmado.getUsuarioEmail()).isEqualTo("valentina@demo.cl");
        assertThat(confirmado.getItems().get(0).getNombreProducto()).isEqualTo("Mix Sour Clasico 500 ml");
        assertThat(confirmado.getItems().get(0).getPrecioUnitario()).isEqualByComparingTo("4990.00");
    }

    @Test
    void confirmarVerificaTodosLosItemsEnUnaSolaLlamada() {
        service.agregarItem(valentina, 1, 1);
        service.agregarItem(valentina, 9, 1);
        org.mockito.Mockito.clearInvocations(catalogClient);

        service.confirmar(valentina);

        org.mockito.Mockito.verify(catalogClient, org.mockito.Mockito.times(1)).obtenerProductos(anyList());
    }

    @Test
    void cancelarFueraDeSolicitadoEs409() {
        Pedido completado = pedidoDe(valentina, EstadoPedido.COMPLETADO);
        when(pedidoRepository.findById(50L)).thenReturn(Optional.of(completado));

        assertThatThrownBy(() -> service.cancelar(valentina, 50L))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCodigo()).isEqualTo("TRANSICION_INVALIDA"));
    }

    @Test
    void verPedidoAjenoEs403() {
        Pedido ajeno = pedidoDe(matias, EstadoPedido.SOLICITADO);
        when(pedidoRepository.findById(51L)).thenReturn(Optional.of(ajeno));

        assertThatThrownBy(() -> service.detalle(valentina, 51L))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCodigo()).isEqualTo("ACCESO_DENEGADO"));
    }

    @Test
    void adminNoPuedeSaltarseEstados() {
        Pedido solicitado = pedidoDe(valentina, EstadoPedido.SOLICITADO);
        when(pedidoRepository.findById(52L)).thenReturn(Optional.of(solicitado));

        assertThatThrownBy(() -> service.cambiarEstado(52L, EstadoPedido.COMPLETADO))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCodigo()).isEqualTo("TRANSICION_INVALIDA"));
        assertThat(service.cambiarEstado(52L, EstadoPedido.EN_PREPARACION).getEstado())
                .isEqualTo(EstadoPedido.EN_PREPARACION);
    }

    @Test
    void adminPuedeVolverUnPasoAtrasParaCorregir() {
        Pedido cancelado = pedidoDe(valentina, EstadoPedido.CANCELADO);
        Pedido completado = pedidoDe(valentina, EstadoPedido.COMPLETADO);
        Pedido enPreparacion = pedidoDe(valentina, EstadoPedido.EN_PREPARACION);
        when(pedidoRepository.findById(60L)).thenReturn(Optional.of(cancelado));
        when(pedidoRepository.findById(61L)).thenReturn(Optional.of(completado));
        when(pedidoRepository.findById(62L)).thenReturn(Optional.of(enPreparacion));

        assertThat(service.cambiarEstado(60L, EstadoPedido.SOLICITADO).getEstado()).isEqualTo(EstadoPedido.SOLICITADO);
        assertThat(service.cambiarEstado(61L, EstadoPedido.EN_PREPARACION).getEstado())
                .isEqualTo(EstadoPedido.EN_PREPARACION);
        assertThat(service.cambiarEstado(62L, EstadoPedido.SOLICITADO).getEstado()).isEqualTo(EstadoPedido.SOLICITADO);
    }

    @Test
    void revertirSoloPermiteElPasoAnteriorInmediato() {
        Pedido completado = pedidoDe(valentina, EstadoPedido.COMPLETADO);
        Pedido cancelado = pedidoDe(valentina, EstadoPedido.CANCELADO);
        when(pedidoRepository.findById(63L)).thenReturn(Optional.of(completado));
        when(pedidoRepository.findById(64L)).thenReturn(Optional.of(cancelado));

        assertThatThrownBy(() -> service.cambiarEstado(63L, EstadoPedido.SOLICITADO))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCodigo()).isEqualTo("TRANSICION_INVALIDA"));
        assertThatThrownBy(() -> service.cambiarEstado(64L, EstadoPedido.COMPLETADO))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCodigo()).isEqualTo("TRANSICION_INVALIDA"));
        assertThatThrownBy(() -> service.cambiarEstado(64L, EstadoPedido.ABIERTO))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void elConsumidorNoPuedeReabrirUnPedidoCancelado() {
        Pedido cancelado = pedidoDe(valentina, EstadoPedido.CANCELADO);
        when(pedidoRepository.findById(65L)).thenReturn(Optional.of(cancelado));

        assertThatThrownBy(() -> service.cancelar(valentina, 65L))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCodigo()).isEqualTo("TRANSICION_INVALIDA"));
    }

    @Test
    void historialDevuelveResumenesConLaCantidadDeItems() {
        service.agregarItem(valentina, 1, 1);
        service.agregarItem(valentina, 9, 1);
        Pedido confirmado = service.confirmar(valentina);
        var pageable = org.springframework.data.domain.PageRequest.of(0, 20);
        when(pedidoRepository.findByUsuarioIdAndEstadoNot(valentina.uid(), EstadoPedido.ABIERTO, pageable))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(confirmado), pageable, 1));

        var pagina = service.historial(valentina, pageable);

        assertThat(pagina.getContent()).hasSize(1);
        assertThat(pagina.getContent().get(0).cantidadItems()).isEqualTo(2);
        assertThat(pagina.getContent().get(0).usuarioEmail()).isNull();
    }

    // ---------- fixtures ----------

    private static ProductoSnapshotResponse prod(int id, String nombre, String precio, int stock, boolean activo) {
        return new ProductoSnapshotResponse(id, "SKU-" + id, nombre, new BigDecimal(precio), stock, activo);
    }

    private static Pedido pedidoDe(UsuarioAutenticado u, EstadoPedido estado) {
        Pedido p = new Pedido();
        p.setUsuarioId(u.uid());
        p.setEstado(estado);
        return p;
    }
}
