package cl.duoc.oursour.catalog_service.entity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "consulta_ingrediente")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConsultaIngrediente {

    @EmbeddedId
    private ConsultaIngredienteId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("consultaId")
    @JoinColumn(name = "consulta_id")
    private Consulta consulta;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("ingredienteId")
    @JoinColumn(name = "ingrediente_id")
    private Ingrediente ingrediente;
}