package cl.duoc.oursour.catalog_service.entity;

import cl.duoc.oursour.catalog_service.model.CategoriaIngrediente;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "ingrediente")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Ingrediente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 80)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CategoriaIngrediente categoria;

    @Column(nullable = false)
    private Boolean activo = true;

    // comun a casi todas las recetas (hielo): compartirlo no basta para que una receta coincida
    @Column(nullable = false)
    private Boolean generico = false;
}