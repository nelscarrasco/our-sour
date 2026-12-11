package cl.duoc.oursour.order_service.controller;

import cl.duoc.oursour.order_service.dto.AgregarItemRequest;
import cl.duoc.oursour.order_service.entity.Pedido;
import cl.duoc.oursour.order_service.model.EstadoPedido;
import cl.duoc.oursour.order_service.security.UsuarioAutenticado;
import cl.duoc.oursour.order_service.service.PedidoService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// Dos peticiones seguidas del mismo usuario (por ejemplo, dos toques en "Agregar") no pueden crear dos carritos
class CarritoControllerTest {

    final UsuarioAutenticado ana = new UsuarioAutenticado(4L, "ana@demo.cl", List.of("ROLE_USER"));
    final UsuarioAutenticado luis = new UsuarioAutenticado(5L, "luis@demo.cl", List.of("ROLE_USER"));

    // Imita el "buscar y, si no hay, crear" de la base de datos: entre buscar y crear pasa un rato,
    // y en ese rato otra peticion puede no ver todavia el carrito que se esta creando.
    class BaseFalsa {
        final AtomicInteger carritosCreados = new AtomicInteger();
        volatile Pedido carrito;

        Pedido obtenerOCrear(UsuarioAutenticado usuario) {
            Pedido existente = carrito;
            if (existente != null) {
                return existente;
            }
            pausa();
            Pedido nuevo = new Pedido();
            nuevo.setId(100L + carritosCreados.incrementAndGet());
            nuevo.setUsuarioId(usuario.uid());
            nuevo.setEstado(EstadoPedido.ABIERTO);
            nuevo.setTotal(BigDecimal.ZERO);
            carrito = nuevo;
            return nuevo;
        }

        void pausa() {
            try {
                Thread.sleep(30);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    @Test
    void variasPeticionesSimultaneasDelMismoUsuarioCreanUnSoloCarrito() throws Exception {
        BaseFalsa base = new BaseFalsa();
        PedidoService servicio = mock(PedidoService.class);
        when(servicio.agregarItem(any(), anyInt(), anyInt())).thenAnswer(inv -> base.obtenerOCrear(inv.getArgument(0)));
        CarritoController controller = new CarritoController(servicio);

        int peticiones = 8;
        ExecutorService hilos = Executors.newFixedThreadPool(peticiones);
        CountDownLatch salida = new CountDownLatch(1);
        List<Future<?>> trabajos = new ArrayList<>();
        for (int i = 0; i < peticiones; i++) {
            trabajos.add(hilos.submit(() -> {
                salida.await();
                return controller.agregar(ana, new AgregarItemRequest(1, 1));
            }));
        }
        salida.countDown();
        for (Future<?> trabajo : trabajos) {
            trabajo.get(10, TimeUnit.SECONDS);
        }
        hilos.shutdown();

        assertThat(base.carritosCreados.get()).isEqualTo(1);
    }

    @Test
    void usuariosDistintosNoSeEsperanEntreSi() throws Exception {
        BaseFalsa baseAna = new BaseFalsa();
        BaseFalsa baseLuis = new BaseFalsa();
        PedidoService servicio = mock(PedidoService.class);
        when(servicio.agregarItem(any(), anyInt(), anyInt())).thenAnswer(inv -> {
            UsuarioAutenticado u = inv.getArgument(0);
            return (u.uid().equals(ana.uid()) ? baseAna : baseLuis).obtenerOCrear(u);
        });
        CarritoController controller = new CarritoController(servicio);

        ExecutorService hilos = Executors.newFixedThreadPool(2);
        Future<?> deAna = hilos.submit(() -> controller.agregar(ana, new AgregarItemRequest(1, 1)));
        Future<?> deLuis = hilos.submit(() -> controller.agregar(luis, new AgregarItemRequest(1, 1)));
        deAna.get(10, TimeUnit.SECONDS);
        deLuis.get(10, TimeUnit.SECONDS);
        hilos.shutdown();

        assertThat(baseAna.carritosCreados.get()).isEqualTo(1);
        assertThat(baseLuis.carritosCreados.get()).isEqualTo(1);
    }
}
