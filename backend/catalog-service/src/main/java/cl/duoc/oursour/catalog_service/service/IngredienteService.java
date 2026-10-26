package cl.duoc.oursour.catalog_service.service;

import cl.duoc.oursour.catalog_service.dto.IngredienteRequest;
import cl.duoc.oursour.catalog_service.entity.Ingrediente;
import cl.duoc.oursour.catalog_service.error.ApiException;
import cl.duoc.oursour.catalog_service.model.CategoriaIngrediente;
import cl.duoc.oursour.catalog_service.repository.IngredienteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class IngredienteService {

    private final IngredienteRepository ingredienteRepository;

    public IngredienteService(IngredienteRepository ingredienteRepository) {
        this.ingredienteRepository = ingredienteRepository;
    }

    @Transactional(readOnly = true)
    public List<Ingrediente> listar(CategoriaIngrediente categoria, String q) {
        String filtro = (q == null || q.isBlank()) ? null : q.trim();
        return ingredienteRepository.buscarActivos(categoria, filtro);
    }

    @Transactional
    public Ingrediente crear(IngredienteRequest req) {
        String nombre = req.nombre().trim();
        if (ingredienteRepository.existsByNombreIgnoreCase(nombre)) {
            throw ApiException.nombreDuplicado("Ya existe un ingrediente llamado " + nombre + ".");
        }
        Ingrediente i = new Ingrediente();
        i.setNombre(nombre);
        i.setCategoria(req.categoria());
        i.setActivo(true);
        i.setGenerico(false);
        return ingredienteRepository.save(i);
    }

    @Transactional
    public Ingrediente actualizar(Integer id, IngredienteRequest req) {
        Ingrediente i = obtenerActivo(id);
        String nombre = req.nombre().trim();
        if (ingredienteRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw ApiException.nombreDuplicado("Ya existe un ingrediente llamado " + nombre + ".");
        }
        i.setNombre(nombre);
        i.setCategoria(req.categoria());
        return ingredienteRepository.save(i);
    }

    // baja logica: las recetas que lo usan siguen intactas
    @Transactional
    public void eliminar(Integer id) {
        Ingrediente i = obtenerActivo(id);
        i.setActivo(false);
        ingredienteRepository.save(i);
    }

    @Transactional(readOnly = true)
    public Ingrediente obtenerActivo(Integer id) {
        return ingredienteRepository.findByIdAndActivoTrue(id)
                .orElseThrow(() -> ApiException.noEncontrado("El ingrediente " + id + " no existe."));
    }
}
