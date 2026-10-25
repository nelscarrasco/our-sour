package cl.duoc.oursour.catalog_service.service;

import cl.duoc.oursour.catalog_service.entity.Producto;
import cl.duoc.oursour.catalog_service.error.ApiException;
import cl.duoc.oursour.catalog_service.repository.ProductoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// endpoint interno (docs/internal-contract.md, seccion 1)
@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    @Mock ProductoRepository productoRepository;
    @Mock IngredienteService ingredienteService;

    @InjectMocks ProductoService service;

    @Test
    void loteVacioEsError400() {
        assertThatThrownBy(() -> service.snapshots(List.of()))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCodigo()).isEqualTo("VALIDACION"));
        assertThatThrownBy(() -> service.snapshots(null)).isInstanceOf(ApiException.class);
    }

    @Test
    void loteDe51EsError400() {
        List<Integer> ids = IntStream.rangeClosed(1, 51).boxed().toList();
        assertThatThrownBy(() -> service.snapshots(ids))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus().value()).isEqualTo(400));
    }

    @Test
    void duplicadosSeConsultanUnaVezYLosInactivosSiAparecen() {
        Producto inactivo = new Producto(3, "OS-X", "Inactivo", null, BigDecimal.ONE, 5, null, false);
        when(productoRepository.findByIdIn(List.of(3, 7))).thenReturn(List.of(inactivo));

        List<Producto> r = service.snapshots(List.of(3, 3, 7));

        verify(productoRepository).findByIdIn(List.of(3, 7));
        assertThat(r).extracting(Producto::getActivo).containsExactly(false);
    }

    @Test
    void cincuentaIdsDistintosSiSeAceptan() {
        List<Integer> ids = IntStream.rangeClosed(1, 50).boxed().toList();
        when(productoRepository.findByIdIn(ids)).thenReturn(List.of());
        assertThat(service.snapshots(ids)).isEmpty();
    }
}
