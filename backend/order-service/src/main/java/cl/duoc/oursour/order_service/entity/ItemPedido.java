package cl.duoc.oursour.order_service.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "item_pedido")
@Data
@NoArgsConstructor
public class ItemPedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_id", nullable = false)
    private Pedido pedido;

    /** OPACO: id en oursour_catalog, sin FK. */
    @Column(name = "producto_id", nullable = false)
    private Integer productoId;

    /** REPLICADO de catalog al agregar. */
    @Column(name = "nombre_producto", nullable = false, length = 120)
    private String nombreProducto;

    /** REPLICADO de catalog al agregar. */
    @Column(nullable = false, length = 30)
    private String sku;

    @Column(nullable = false)
    private Short cantidad;

    /** REPLICADO de catalog al agregar: precio congelado. */
    @Column(name = "precio_unitario", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioUnitario;

    public BigDecimal subtotal() {
        return precioUnitario.multiply(BigDecimal.valueOf(cantidad));
    }
}
