package cl.duoc.oursour.order_service.controller;

import cl.duoc.oursour.order_service.dto.*;
import cl.duoc.oursour.order_service.security.UsuarioAutenticado;
import cl.duoc.oursour.order_service.service.PedidoMapper;
import cl.duoc.oursour.order_service.service.PedidoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

@RestController
@RequestMapping("/api/v1/carrito")
@Tag(name = "Carrito", description = "Carrito (pedido ABIERTO) y confirmacion")
@SecurityRequirement(name = "bearerAuth")
public class CarritoController {

    private final PedidoService pedidoService;

    // Un candado por usuario: dos peticiones seguidas del mismo usuario (por ejemplo, tocar dos
    // botones "Agregar") no pueden crear dos carritos a la vez. El candado va aqui, fuera de la
    // transaccion del servicio, para que la segunda peticion vea lo que guardo la primera.
    private final ConcurrentHashMap<Long, Object> candados = new ConcurrentHashMap<>();

    private <T> T conCandado(UsuarioAutenticado usuario, Supplier<T> accion) {
        synchronized (candados.computeIfAbsent(usuario.uid(), id -> new Object())) {
            return accion.get();
        }
    }

    public CarritoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @Operation(summary = "Obtener o crear el carrito ABIERTO")
    @GetMapping
    public ResponseEntity<PedidoResponse> verCarrito(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(PedidoMapper.toResponse(conCandado(usuario, () -> pedidoService.obtenerOCrearCarrito(usuario))));
    }

    @Operation(summary = "Agregar item (valida via catalog, copia precio/nombre/sku)")
    @PostMapping("/items")
    public ResponseEntity<PedidoResponse> agregar(@AuthenticationPrincipal UsuarioAutenticado usuario,
                                                  @Valid @RequestBody AgregarItemRequest req) {
        return ResponseEntity.ok(PedidoMapper.toResponse(
                conCandado(usuario, () -> pedidoService.agregarItem(usuario, req.productoId(), req.cantidad()))));
    }

    @Operation(summary = "Cambiar cantidad de un item")
    @PutMapping("/items/{itemId}")
    public ResponseEntity<PedidoResponse> actualizar(@AuthenticationPrincipal UsuarioAutenticado usuario,
                                                     @PathVariable Long itemId,
                                                     @Valid @RequestBody ActualizarCantidadRequest req) {
        return ResponseEntity.ok(PedidoMapper.toResponse(
                conCandado(usuario, () -> pedidoService.actualizarItem(usuario, itemId, req.cantidad()))));
    }

    @Operation(summary = "Quitar un item")
    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<PedidoResponse> quitar(@AuthenticationPrincipal UsuarioAutenticado usuario,
                                                 @PathVariable Long itemId) {
        return ResponseEntity.ok(PedidoMapper.toResponse(conCandado(usuario, () -> pedidoService.quitarItem(usuario, itemId))));
    }

    @Operation(summary = "Confirmar el carrito -> pedido SOLICITADO")
    @PostMapping("/confirmar")
    public ResponseEntity<PedidoResponse> confirmar(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(PedidoMapper.toResponse(conCandado(usuario, () -> pedidoService.confirmar(usuario))));
    }
}
