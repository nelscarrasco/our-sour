package cl.duoc.oursour.catalog_service.entity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "visita_receta")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class VisitaReceta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "receta_id", nullable = false)
    private Receta receta;

    @Column(name = "usuario_id")
    private Long usuarioId;

    @Column(name = "visitado_en", nullable = false)
    private LocalDateTime visitadoEn = LocalDateTime.now();
}