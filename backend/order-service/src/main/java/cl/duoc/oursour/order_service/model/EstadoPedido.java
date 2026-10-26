package cl.duoc.oursour.order_service.model;

import java.util.Map;
import java.util.Set;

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

    // correccion de errores del administrador: volver un paso atras.
    // Es seguro porque el stock no se descuenta al comprar.
    private static final Map<EstadoPedido, EstadoPedido> ANTERIOR = Map.of(
            EN_PREPARACION, SOLICITADO,
            COMPLETADO, EN_PREPARACION,
            CANCELADO, SOLICITADO
    );

    public boolean puedeTransicionarA(EstadoPedido destino) {
        return TRANSICIONES.getOrDefault(this, Set.of()).contains(destino);
    }

    public boolean puedeRevertirA(EstadoPedido destino) {
        return destino != null && destino == ANTERIOR.get(this);
    }
}
