package cl.duoc.oursour.order_service.model;

import java.util.Map;
import java.util.Set;

/**
 * Estados del pedido y sus transiciones validas (contrato seccion 2).
 *   ABIERTO        -> SOLICITADO                 (consumidor, /carrito/confirmar)
 *   SOLICITADO     -> EN_PREPARACION | CANCELADO (admin / consumidor dueño)
 *   EN_PREPARACION -> COMPLETADO                 (admin)
 *   COMPLETADO, CANCELADO: finales.
 */
public enum EstadoPedido {
    ABIERTO,
    SOLICITADO,
    EN_PREPARACION,
    COMPLETADO,
    CANCELADO;

    private static final Map<EstadoPedido, Set<EstadoPedido>> TRANSICIONES = Map.of(
            ABIERTO, Set.of(SOLICITADO),
            SOLICITADO, Set.of(EN_PREPARACION, CANCELADO),
            EN_PREPARACION, Set.of(COMPLETADO),
            COMPLETADO, Set.of(),
            CANCELADO, Set.of()
    );

    public boolean puedeTransicionarA(EstadoPedido destino) {
        return TRANSICIONES.getOrDefault(this, Set.of()).contains(destino);
    }
}
