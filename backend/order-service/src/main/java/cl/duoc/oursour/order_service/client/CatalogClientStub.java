package cl.duoc.oursour.order_service.client;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Doble de catalog con los 12 productos del seed (data-catalog.sql de Nelson).
 * Activo cuando oursour.catalog.stub=true. Permite avanzar order sin esperar a catalog.
 * El producto 12 tiene stock 0 a proposito (para probar 409 STOCK_INSUFICIENTE).
 */
@Component
@ConditionalOnProperty(name = "oursour.catalog.stub", havingValue = "true", matchIfMissing = true)
public class CatalogClientStub implements CatalogClient {

    private static final Map<Integer, ProductoSnapshotResponse> SEED = List.of(
            p(1,  "OS-MIX-001", "Mix Sour Clasico 500 ml",       4990.00, 40, true),
            p(2,  "OS-MIX-002", "Mix Maracuya 500 ml",           5290.00, 35, true),
            p(3,  "OS-MIX-003", "Mix Pisco Sour 500 ml",         5490.00, 25, true),
            p(4,  "OS-MIX-004", "Mix Mojito 500 ml",             4990.00, 30, true),
            p(5,  "OS-SYR-001", "Jarabe de Goma Premium 250 ml", 3290.00, 50, true),
            p(6,  "OS-SYR-002", "Jarabe de Granadina 250 ml",    3490.00, 45, true),
            p(7,  "OS-JUG-001", "Jugo de Arandano Premium 1 L",  4390.00, 20, true),
            p(8,  "OS-JUG-002", "Jugo de Limon Natural 500 ml",  3690.00, 28, true),
            p(9,  "OS-GAR-001", "Bitter Angostura 200 ml",       7990.00, 15, true),
            p(10, "OS-ACC-001", "Set Vasos Old Fashioned x2",    8990.00, 12, true),
            p(11, "OS-ACC-003", "Jigger Medidor Doble",          6490.00, 18, true),
            p(12, "OS-ACC-004", "Coctelera Profesional 500 ml",  9990.00,  0, true)
    ).stream().collect(Collectors.toMap(ProductoSnapshotResponse::id, x -> x));

    private static ProductoSnapshotResponse p(int id, String sku, String nombre,
                                               double precio, int stock, boolean activo) {
        return new ProductoSnapshotResponse(id, sku, nombre, BigDecimal.valueOf(precio), stock, activo);
    }

    @Override
    public List<ProductoSnapshotResponse> obtenerProductos(List<Integer> ids) {
        return ids.stream().distinct()
                .map(SEED::get)
                .filter(java.util.Objects::nonNull)
                .toList();
    }
}
