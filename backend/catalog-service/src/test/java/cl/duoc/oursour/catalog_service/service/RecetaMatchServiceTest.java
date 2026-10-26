package cl.duoc.oursour.catalog_service.service;

import cl.duoc.oursour.catalog_service.dto.MatchRequest;
import cl.duoc.oursour.catalog_service.dto.MatchResponse;
import cl.duoc.oursour.catalog_service.dto.RecetaMatchResponse;
import cl.duoc.oursour.catalog_service.entity.Consulta;
import cl.duoc.oursour.catalog_service.entity.ConsultaIngrediente;
import cl.duoc.oursour.catalog_service.entity.Ingrediente;
import cl.duoc.oursour.catalog_service.entity.Producto;
import cl.duoc.oursour.catalog_service.entity.Receta;
import cl.duoc.oursour.catalog_service.entity.RecetaIngrediente;
import cl.duoc.oursour.catalog_service.entity.RecetaIngredienteId;
import cl.duoc.oursour.catalog_service.model.CategoriaIngrediente;
import cl.duoc.oursour.catalog_service.model.UnidadMedida;
import cl.duoc.oursour.catalog_service.repository.ConsultaIngredienteRepository;
import cl.duoc.oursour.catalog_service.repository.ConsultaRepository;
import cl.duoc.oursour.catalog_service.repository.IngredienteRepository;
import cl.duoc.oursour.catalog_service.repository.RecetaIngredienteRepository;
import cl.duoc.oursour.catalog_service.security.UsuarioAutenticado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas del match con un catalogo en memoria que imita al seed:
 * Mojito Tradicional y Mojito sin Alcohol difieren solo en el ron blanco.
 * El hielo es generico: compartirlo no basta para que una receta coincida.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RecetaMatchServiceTest {

    @Mock IngredienteRepository ingredienteRepository;
    @Mock RecetaIngredienteRepository recetaIngredienteRepository;
    @Mock ConsultaRepository consultaRepository;
    @Mock ConsultaIngredienteRepository consultaIngredienteRepository;
    @Mock ProductoService productoService;

    @InjectMocks RecetaMatchService service;

    static final int RON_BLANCO = 2, LIMA = 14, AZUCAR = 25, AGUA_GAS = 27, HIELO = 29, MENTA = 30,
            PISCO = 1, LIMON = 13, GOMA = 26, CLARA = 32;

    final Map<Integer, Ingrediente> ingredientes = Map.of(
            RON_BLANCO, ing(RON_BLANCO, "Ron blanco"),
            LIMA, ing(LIMA, "Jugo de lima"),
            AZUCAR, ing(AZUCAR, "Azucar granulada"),
            AGUA_GAS, ing(AGUA_GAS, "Agua mineral con gas"),
            HIELO, new Ingrediente(HIELO, "Hielo", CategoriaIngrediente.OTRO, true, true),
            MENTA, ing(MENTA, "Menta fresca"),
            PISCO, ing(PISCO, "Pisco"),
            LIMON, ing(LIMON, "Jugo de limon"),
            GOMA, ing(GOMA, "Jarabe de goma"),
            CLARA, ing(CLARA, "Clara de huevo"));

    final List<RecetaIngrediente> catalogo = new ArrayList<>();
    Receta mojito;
    Receta mojitoSinAlcohol;
    Receta piscoSour;

    @BeforeEach
    void setUp() {
        mojito = receta(2, "Mojito Tradicional");
        mojitoSinAlcohol = receta(10, "Mojito sin Alcohol");
        piscoSour = receta(1, "Pisco Sour Clasico");
        usa(mojito, false, RON_BLANCO, LIMA, MENTA, AZUCAR, AGUA_GAS, HIELO);
        usa(mojitoSinAlcohol, false, LIMA, MENTA, AZUCAR, AGUA_GAS, HIELO);
        usa(piscoSour, false, PISCO, LIMON, GOMA, HIELO);
        usa(piscoSour, true, CLARA);

        when(ingredienteRepository.findByGenericoTrueAndActivoTrue()).thenReturn(List.of(ingredientes.get(HIELO)));
        when(ingredienteRepository.findByIdInAndActivoTrue(anyCollection())).thenAnswer(inv -> {
            Collection<Integer> ids = inv.getArgument(0);
            return ids.stream().map(ingredientes::get).filter(java.util.Objects::nonNull).toList();
        });
        when(recetaIngredienteRepository.findRecetasCandidatas(anyCollection())).thenAnswer(inv -> {
            Collection<Integer> ids = inv.getArgument(0);
            return catalogo.stream()
                    .filter(ri -> !ri.getOpcional() && ids.contains(ri.getIngrediente().getId()))
                    .map(ri -> ri.getReceta().getId()).distinct().toList();
        });
        when(recetaIngredienteRepository.findDeRecetas(anyCollection())).thenAnswer(inv -> {
            Collection<Integer> ids = inv.getArgument(0);
            return catalogo.stream().filter(ri -> ids.contains(ri.getReceta().getId())).toList();
        });
        when(recetaIngredienteRepository.findDeRecetasActivas()).thenReturn(catalogo);
        when(consultaRepository.save(any(Consulta.class))).thenAnswer(inv -> {
            Consulta c = inv.getArgument(0);
            c.setId(99L);
            return c;
        });
        Producto rones = producto(20, "Ron Our Sour", ingredientes.get(RON_BLANCO));
        when(productoService.mapaPorIngrediente(anyCollection())).thenAnswer(inv -> {
            Collection<Integer> ids = inv.getArgument(0);
            return ids.contains(RON_BLANCO) ? Map.of(RON_BLANCO, rones) : Map.of();
        });
    }

    @Test
    void despensaDeMojitoSinAlcoholEsPreparableYElTradicionalCasiPreparable() {
        MatchResponse r = service.match(pedir(List.of(LIMA, MENTA, AZUCAR, AGUA_GAS, HIELO), null, null), usuario());

        assertThat(r.preparables()).extracting(m -> m.receta().titulo()).containsExactly("Mojito sin Alcohol");
        assertThat(r.preparables().get(0).cobertura()).isEqualTo(1.0);
        assertThat(r.preparables().get(0).faltantes()).isEmpty();

        assertThat(r.casiPreparables()).hasSize(1);
        RecetaMatchResponse casi = r.casiPreparables().get(0);
        assertThat(casi.receta().titulo()).isEqualTo("Mojito Tradicional");
        assertThat(casi.cobertura()).isEqualTo(0.83);
        assertThat(casi.faltantes()).extracting(f -> f.ingredienteId()).containsExactly(RON_BLANCO);
        assertThat(casi.faltantes().get(0).producto().id()).isEqualTo(20);
        assertThat(r.sugerenciasDeInicio()).isFalse();
    }

    @Test
    void losOpcionalesNoCuentanParaSerPreparable() {
        MatchResponse r = service.match(pedir(List.of(PISCO, LIMON, GOMA, HIELO), false, null), usuario());

        assertThat(r.preparables()).extracting(m -> m.receta().titulo()).containsExactly("Pisco Sour Clasico");
        assertThat(r.casiPreparables()).isEmpty();
    }

    @Test
    void faltanteSinProductoQuedaConProductoNulo() {
        MatchResponse r = service.match(pedir(List.of(PISCO, LIMON, HIELO), true, 1), usuario());

        RecetaMatchResponse casi = r.casiPreparables().get(0);
        assertThat(casi.faltantes()).extracting(f -> f.nombre()).containsExactly("Jarabe de goma");
        assertThat(casi.faltantes().get(0).producto()).isNull();
        assertThat(casi.cobertura()).isEqualTo(0.75);
    }

    @Test
    void sinHieloEnLaDespensaElHieloFalta() {
        MatchResponse r = service.match(pedir(List.of(PISCO, LIMON, GOMA), true, null), usuario());

        assertThat(r.preparables()).isEmpty();
        assertThat(r.casiPreparables()).extracting(m -> m.receta().titulo()).containsExactly("Pisco Sour Clasico");
        assertThat(r.casiPreparables().get(0).faltantes()).extracting(f -> f.nombre()).containsExactly("Hielo");
    }

    @Test
    void elHieloSoloNoHaceCoincidirRecetas() {
        // pisco + hielo: los mojitos solo comparten el hielo, no deben aparecer
        MatchResponse r = service.match(pedir(List.of(PISCO, HIELO), true, 3), usuario());

        List<String> todas = new ArrayList<>();
        r.preparables().forEach(m -> todas.add(m.receta().titulo()));
        r.casiPreparables().forEach(m -> todas.add(m.receta().titulo()));
        r.otrasConTusIngredientes().forEach(m -> todas.add(m.receta().titulo()));
        assertThat(todas).containsExactly("Pisco Sour Clasico");
    }

    @Test
    void despensaSoloConHieloEsComoDespensaVacia() {
        MatchResponse r = service.match(pedir(List.of(HIELO), true, null), usuario());

        assertThat(r.sugerenciasDeInicio()).isTrue();
    }

    @Test
    void lasQueUsanTusIngredientesPeroLesFaltaMasVanEnOtras() {
        // solo ron blanco: al mojito tradicional le faltan 5 (agua con gas, azucar, hielo, lima y menta)
        MatchResponse r = service.match(pedir(List.of(RON_BLANCO), true, 2), usuario());

        assertThat(r.preparables()).isEmpty();
        assertThat(r.casiPreparables()).isEmpty();
        assertThat(r.otrasConTusIngredientes()).extracting(m -> m.receta().titulo())
                .containsExactly("Mojito Tradicional");
        assertThat(r.otrasConTusIngredientes().get(0).faltantes()).hasSize(5);
        assertThat(r.sugerenciasDeInicio()).isFalse();
    }

    @Test
    void sinIncluirCasiPreparablesLaListaVaVacia() {
        MatchResponse r = service.match(pedir(List.of(LIMA, MENTA, AZUCAR, AGUA_GAS, HIELO), false, null), usuario());

        assertThat(r.preparables()).hasSize(1);
        assertThat(r.casiPreparables()).isEmpty();
    }

    @Test
    void maxFaltantesFiltraYSeTopaEnTres() {
        // menta y hielo: al mojito sin alcohol le faltan 3 (agua, azucar, lima), al tradicional 4
        MatchResponse conDos = service.match(pedir(List.of(MENTA, HIELO), true, 2), usuario());
        assertThat(conDos.casiPreparables()).isEmpty();
        assertThat(conDos.otrasConTusIngredientes()).hasSize(2);

        MatchResponse conDiez = service.match(pedir(List.of(MENTA, HIELO), true, 10), usuario());
        assertThat(conDiez.casiPreparables()).extracting(m -> m.receta().titulo())
                .containsExactly("Mojito sin Alcohol");
        assertThat(conDiez.otrasConTusIngredientes()).extracting(m -> m.receta().titulo())
                .containsExactly("Mojito Tradicional");
    }

    @Test
    void idsInexistentesYDuplicadosSeIgnoranSinFallar() {
        MatchResponse r = service.match(pedir(List.of(PISCO, 999, PISCO, LIMON, GOMA, HIELO, 1000), null, null),
                usuario());

        assertThat(r.ingredientesIgnorados()).containsExactly(999, 1000);
        assertThat(r.preparables()).extracting(m -> m.receta().titulo()).containsExactly("Pisco Sour Clasico");
    }

    @Test
    void despensaVaciaDevuelveSugerenciasDeInicioOrdenadasPorMenosObligatorios() {
        MatchResponse r = service.match(pedir(List.of(), null, null), usuario());

        assertThat(r.sugerenciasDeInicio()).isTrue();
        assertThat(r.preparables()).extracting(m -> m.receta().titulo())
                .containsExactly("Pisco Sour Clasico", "Mojito sin Alcohol", "Mojito Tradicional");
        assertThat(r.preparables().get(0).faltantes()).extracting(f -> f.nombre())
                .containsExactly("Hielo", "Jarabe de goma", "Jugo de limon", "Pisco");
        assertThat(r.casiPreparables()).isEmpty();
    }

    @Test
    void ordenaPorCoberturaDescendenteYLuegoPorTitulo() {
        MatchResponse r = service.match(pedir(List.of(LIMA, MENTA, AZUCAR, HIELO, PISCO, LIMON), true, 3), usuario());

        List<Double> coberturas = r.casiPreparables().stream().map(RecetaMatchResponse::cobertura).toList();
        assertThat(coberturas).isSortedAccordingTo((a, b) -> Double.compare(b, a));
    }

    @Test
    @SuppressWarnings("unchecked")
    void registraLaConsultaConLosIngredientesValidosYElUid() {
        service.match(pedir(List.of(PISCO, 999, LIMON), null, null), usuario());

        ArgumentCaptor<Consulta> consulta = ArgumentCaptor.forClass(Consulta.class);
        verify(consultaRepository).save(consulta.capture());
        assertThat(consulta.getValue().getUsuarioId()).isEqualTo(7L);

        ArgumentCaptor<List<ConsultaIngrediente>> filas = ArgumentCaptor.forClass(List.class);
        verify(consultaIngredienteRepository).saveAll(filas.capture());
        Set<Integer> registrados = filas.getValue().stream()
                .map(ci -> ci.getId().getIngredienteId()).collect(Collectors.toSet());
        assertThat(registrados).containsExactlyInAnyOrder(PISCO, LIMON);
    }

    @Test
    void coberturaRedondeaADosDecimales() {
        assertThat(RecetaMatchService.cobertura(2, 3)).isEqualTo(0.67);
        assertThat(RecetaMatchService.cobertura(1, 3)).isEqualTo(0.33);
        assertThat(RecetaMatchService.cobertura(4, 4)).isEqualTo(1.0);
    }

    // ---------- fixtures ----------

    private MatchRequest pedir(List<Integer> ids, Boolean casi, Integer max) {
        return new MatchRequest(new ArrayList<>(ids), casi, max);
    }

    private UsuarioAutenticado usuario() {
        return new UsuarioAutenticado(7L, "valentina@demo.cl", List.of("ROLE_USER"));
    }

    private static Ingrediente ing(int id, String nombre) {
        return new Ingrediente(id, nombre, CategoriaIngrediente.OTRO, true, false);
    }

    private static Receta receta(int id, String titulo) {
        Receta r = new Receta();
        r.setId(id);
        r.setTitulo(titulo);
        r.setPreparacion("...");
        r.setConAlcohol(true);
        r.setActivo(true);
        return r;
    }

    private static Producto producto(int id, String nombre, Ingrediente cubre) {
        return new Producto(id, "SKU-" + id, nombre, null, BigDecimal.TEN, 10, cubre, true);
    }

    private void usa(Receta r, boolean opcional, int... ids) {
        Map<Integer, Ingrediente> mapa = ingredientes.values().stream()
                .collect(Collectors.toMap(Ingrediente::getId, Function.identity()));
        for (int id : ids) {
            catalogo.add(new RecetaIngrediente(new RecetaIngredienteId(r.getId(), id), r, mapa.get(id),
                    BigDecimal.ONE, UnidadMedida.ML, opcional));
        }
    }
}
