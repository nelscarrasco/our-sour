package cl.duoc.oursour.order_service.controller;

import cl.duoc.oursour.order_service.dto.PaginaResponse;
import cl.duoc.oursour.order_service.dto.PedidoResponse;
import cl.duoc.oursour.order_service.dto.PedidoResumenResponse;
import cl.duoc.oursour.order_service.security.UsuarioAutenticado;
import cl.duoc.oursour.order_service.service.PedidoMapper;
import cl.duoc.oursour.order_service.service.PedidoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/pedidos")
@Tag(name = "Pedidos", description = "Historial propio y cancelacion")
@SecurityRequirement(name = "bearerAuth")
public class PedidoController {

    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @Operation(summary = "Historial propio (sin el carrito ABIERTO, mas nuevo primero)")
    @GetMapping
    public ResponseEntity<PaginaResponse<PedidoResumenResponse>> historial(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int tamano = Math.min(size, 50);
        var pageable = PageRequest.of(page, tamano, Sort.by(Sort.Direction.DESC, "creadoEn"));
        var resultado = pedidoService.historial(usuario, pageable)
                .map(p -> PedidoMapper.toResumen(p, false));
        return ResponseEntity.ok(PaginaResponse.de(resultado));
    }

    @Operation(summary = "Detalle de un pedido propio (ajeno -> 403)")
    @GetMapping("/{id}")
    public ResponseEntity<PedidoResponse> detalle(@AuthenticationPrincipal UsuarioAutenticado usuario,
                                                  @PathVariable Long id) {
        return ResponseEntity.ok(PedidoMapper.toResponse(pedidoService.detalle(usuario, id)));
    }

    @Operation(summary = "Cancelar un pedido (solo en SOLICITADO)")
    @PostMapping("/{id}/cancelar")
    public ResponseEntity<PedidoResponse> cancelar(@AuthenticationPrincipal UsuarioAutenticado usuario,
                                                   @PathVariable Long id) {
        return ResponseEntity.ok(PedidoMapper.toResponse(pedidoService.cancelar(usuario, id)));
    }
}
