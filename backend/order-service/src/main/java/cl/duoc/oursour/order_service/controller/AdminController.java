package cl.duoc.oursour.order_service.controller;

import cl.duoc.oursour.order_service.dto.CambiarEstadoRequest;
import cl.duoc.oursour.order_service.dto.PaginaResponse;
import cl.duoc.oursour.order_service.dto.PedidoResponse;
import cl.duoc.oursour.order_service.dto.PedidoResumenResponse;
import cl.duoc.oursour.order_service.model.EstadoPedido;
import cl.duoc.oursour.order_service.service.PedidoMapper;
import cl.duoc.oursour.order_service.service.PedidoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/pedidos")
@Tag(name = "Admin Pedidos", description = "Gestion de pedidos (ROLE_ADMIN)")
@SecurityRequirement(name = "bearerAuth")
public class AdminController {

    private final PedidoService pedidoService;

    public AdminController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @Operation(summary = "Listar pedidos por estado (no incluye ABIERTO)")
    @GetMapping
    public ResponseEntity<PaginaResponse<PedidoResumenResponse>> listar(
            @RequestParam(required = false) EstadoPedido estado,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int tamano = Math.min(size, 50);
        var pageable = PageRequest.of(page, tamano, Sort.by(Sort.Direction.DESC, "creadoEn"));
        var resultado = pedidoService.listarAdmin(estado, pageable)
                .map(p -> PedidoMapper.toResumen(p, true));
        return ResponseEntity.ok(PaginaResponse.de(resultado));
    }

    @Operation(summary = "Cambiar el estado de un pedido (transiciones validas)")
    @PatchMapping("/{id}/estado")
    public ResponseEntity<PedidoResponse> cambiarEstado(@PathVariable Long id,
                                                        @Valid @RequestBody CambiarEstadoRequest req) {
        return ResponseEntity.ok(PedidoMapper.toResponse(
                pedidoService.cambiarEstado(id, req.nuevoEstado())));
    }
}
