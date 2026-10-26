package cl.duoc.oursour.order_service.client;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(name = "oursour.catalog.stub", havingValue = "true", matchIfMissing = true)
public class CatalogClientStub implements CatalogClient {

    // copia de los 12 productos del seed de catalog-service (data.sql); si cambia el seed, actualizar aqui
    private static final Map<Integer, ProductoSnapshotResponse> SEED = List.of(
            p(1,  "OS-MIX-001", "Mix Sour Clásico 500 ml",        4990.00, 120, true),
            p(2,  "OS-MIX-002", "Mix Maracuyá 500 ml",            5290.00,  80, true),
            p(3,  "OS-MIX-003", "Mix Piña Colada 500 ml",         5490.00,  60, true),
            p(4,  "OS-MIX-004", "Mix Mojito 500 ml",              4990.00,  95, true),
            p(5,  "OS-SYR-001", "Jarabe de Goma Premium 250 ml",  3290.00, 150, true),
            p(6,  "OS-SYR-002", "Jarabe de Jengibre 250 ml",      3690.00,  70, true),
            p(7,  "OS-JUG-001", "Jugo de Arándano Premium 1 L",   4390.00, 110, true),
            p(8,  "OS-MIX-005", "Mix Pomelo y Tónica 500 ml",     5190.00,  45, true),
            p(9,  "OS-ACC-001", "Coctelera de Acero 500 ml",     12990.00,  25, true),
            p(10, "OS-ACC-002", "Set de Vasos Sour x4",          15990.00,  18, true),
            p(11, "OS-ACC-003", "Jigger Medidor Doble",           6490.00,  40, true),
            p(12, "OS-ACC-004", "Set Cucharas Mezcladoras x2",    7990.00,   0, true)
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
