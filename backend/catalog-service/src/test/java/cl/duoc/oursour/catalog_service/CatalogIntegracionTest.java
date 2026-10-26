package cl.duoc.oursour.catalog_service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integracion de catalog-service contra MySQL 8 real (#64): el schema.sql y el data.sql del
 * servicio se cargan en un contenedor y Hibernate valida las entidades contra ese esquema.
 * Sin Docker la clase se salta, asi que ./mvnw test sigue funcionando en cualquier maquina.
 * Cada prueba usa datos distintos del seed para no depender del orden de ejecucion.
 */
@SpringBootTest(properties = "oursour.jwt.secret=" + CatalogIntegracionTest.SECRETO)
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class CatalogIntegracionTest {

    static final String SECRETO = "clave-de-integracion-de-al-menos-32-bytes-hs256";

    @Container
    @ServiceConnection
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("oursour_catalog")
            .withUsername("catalog_user")
            .withPassword("catalog_pass");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    // ---------- endpoint interno (docs/internal-contract.md, seccion 5) ----------

    @Test
    void internoDevuelveValidosEIgnoraInexistentesYDuplicados() throws Exception {
        mvc.perform(get("/api/v1/internal/productos").param("ids", "3,3,4,9999").header("Authorization", usuario()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].id", containsInAnyOrder(3, 4)))
                .andExpect(jsonPath("$[0].precioUnitario").isNumber());
    }

    @Test
    void internoIncluyeProductosDadosDeBaja() throws Exception {
        mvc.perform(delete("/api/v1/productos/10").header("Authorization", admin()))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/productos/10").header("Authorization", usuario()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/internal/productos").param("ids", "10").header("Authorization", usuario()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].activo").value(false));
    }

    @Test
    void internoRechazaLoteDe51() throws Exception {
        String ids = IntStream.rangeClosed(1, 51).mapToObj(String::valueOf).collect(Collectors.joining(","));
        mvc.perform(get("/api/v1/internal/productos").param("ids", ids).header("Authorization", usuario()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION"));
    }

    // ---------- match y metricas contra el seed ----------

    @Test
    void matchConElSeedYRegistroDeLaConsulta() throws Exception {
        Integer antes = jdbc.queryForObject("select count(*) from consulta", Integer.class);

        mvc.perform(post("/api/v1/recetas/match").header("Authorization", usuario())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ingredienteIds\":[14,30,25,27,29],\"incluirCasiPreparables\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preparables[*].receta.titulo", hasItem("Mojito sin Alcohol")))
                .andExpect(jsonPath("$.casiPreparables[?(@.receta.titulo == 'Mojito Tradicional')].faltantes[*].nombre",
                        hasItem("Ron blanco")));

        assertThat(jdbc.queryForObject("select count(*) from consulta", Integer.class)).isEqualTo(antes + 1);
        Long uid = jdbc.queryForObject("select usuario_id from consulta order by id desc limit 1", Long.class);
        assertThat(uid).isEqualTo(7L);
    }

    @Test
    void elHieloEsGenericoEnElSeed() throws Exception {
        mvc.perform(get("/api/v1/ingredientes").param("q", "Hielo").header("Authorization", usuario()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].generico").value(true));

        // sin hielo, al pisco sour le falta el hielo
        mvc.perform(post("/api/v1/recetas/match").header("Authorization", usuario())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ingredienteIds\":[1,13,26]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.casiPreparables[?(@.receta.titulo == 'Pisco Sour Clásico')].faltantes[*].nombre",
                        hasItem("Hielo")));

        // pisco y hielo: el gin tonic y la margarita no aparecen solo por compartir el hielo
        mvc.perform(post("/api/v1/recetas/match").header("Authorization", usuario())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ingredienteIds\":[1,29],\"maxFaltantes\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.casiPreparables[*].receta.titulo",
                        containsInAnyOrder("Pisco Sour Clásico", "Maracuyá Sour")));
    }

    @Test
    void soloRonBlancoDevuelveOtrasRecetasConEseIngrediente() throws Exception {
        mvc.perform(post("/api/v1/recetas/match").header("Authorization", usuario())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ingredienteIds\":[2]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.casiPreparables", hasSize(0)))
                .andExpect(jsonPath("$.otrasConTusIngredientes[*].receta.titulo",
                        hasItem("Mojito Tradicional")))
                .andExpect(jsonPath("$.sugerenciasDeInicio").value(false));
    }

    @Test
    void abrirElDetalleSumaUnaVisitaEnLasMetricas() throws Exception {
        Integer antes = jdbc.queryForObject("select count(*) from visita_receta where receta_id = 15", Integer.class);

        mvc.perform(get("/api/v1/recetas/15").header("Authorization", usuario()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Pomelo Fizz"))
                .andExpect(jsonPath("$.productoDestacado.id").value(8));

        assertThat(jdbc.queryForObject("select count(*) from visita_receta where receta_id = 15", Integer.class))
                .isEqualTo(antes + 1);
        mvc.perform(get("/api/v1/admin/metricas/recetas-top").param("limite", "50").header("Authorization", admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].titulo", hasItem("Pomelo Fizz")));
    }

    // ---------- mantenedor de recetas (CU-15) ----------

    @Test
    void crearYActualizarRecetaReemplazaSusIngredientes() throws Exception {
        String creada = mvc.perform(post("/api/v1/recetas").header("Authorization", admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"Integracion Sour","preparacion":"Mezclar.","conAlcohol":true,"productoId":1,
                                 "ingredientes":[{"ingredienteId":1,"cantidad":60,"unidad":"ML","opcional":false},
                                                 {"ingredienteId":13,"cantidad":30,"unidad":"ML","opcional":false}]}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ingredientes", hasSize(2)))
                .andReturn().getResponse().getContentAsString();
        Integer id = com.jayway.jsonpath.JsonPath.read(creada, "$.id");

        mvc.perform(put("/api/v1/recetas/" + id).header("Authorization", admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"Integracion Sour","preparacion":"Agitar.","conAlcohol":true,"productoId":null,
                                 "ingredientes":[{"ingredienteId":5,"cantidad":50,"unidad":"ML","opcional":false},
                                                 {"ingredienteId":29,"cantidad":1,"unidad":"AL_GUSTO","opcional":false},
                                                 {"ingredienteId":24,"cantidad":2,"unidad":"UNIDAD","opcional":true}]}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preparacion").value("Agitar."))
                .andExpect(jsonPath("$.productoDestacado").doesNotExist())
                .andExpect(jsonPath("$.ingredientes[*].ingredienteId", containsInAnyOrder(5, 29, 24)));

        List<Integer> enBase = jdbc.queryForList(
                "select ingrediente_id from receta_ingrediente where receta_id = ?", Integer.class, id);
        assertThat(enBase).containsExactlyInAnyOrder(5, 29, 24);
    }

    @Test
    void tituloRepetidoEs409() throws Exception {
        mvc.perform(post("/api/v1/recetas").header("Authorization", admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"Pisco Sour Clásico","preparacion":"x","conAlcohol":true,
                                 "ingredientes":[{"ingredienteId":1,"cantidad":60,"unidad":"ML","opcional":false}]}"""))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("NOMBRE_DUPLICADO"));
    }

    // ---------- productos e ingredientes ----------

    @Test
    void crearProductoConIngredienteYBuscarloPorIngrediente() throws Exception {
        mvc.perform(post("/api/v1/productos").header("Authorization", admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"OS-INT-001","nombre":"Pisco de integracion","precioUnitario":9990.00,
                                 "stockSimulado":5,"ingredienteId":1}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ingredienteId").value(1));

        mvc.perform(get("/api/v1/productos/por-ingrediente").param("ids", "1").header("Authorization", usuario()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].sku", hasItem("OS-INT-001")));

        mvc.perform(post("/api/v1/productos").header("Authorization", admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"os-int-001","nombre":"Otro","precioUnitario":1,"stockSimulado":1}"""))
                .andExpect(status().isConflict());
    }

    @Test
    void ingredienteDadoDeBajaDesapareceDelListado() throws Exception {
        mvc.perform(delete("/api/v1/ingredientes/22").header("Authorization", admin()))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/ingredientes").param("categoria", "FRUTA").header("Authorization", usuario()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == 22)]").isEmpty());
        assertThat(jdbc.queryForObject("select activo from ingrediente where id = 22", Boolean.class)).isFalse();
    }

    // ---------- tokens ----------

    private static String usuario() {
        return bearer("ROLE_USER");
    }

    private static String admin() {
        return bearer("ROLE_ADMIN");
    }

    private static String bearer(String rol) {
        long ahora = System.currentTimeMillis();
        return "Bearer " + Jwts.builder()
                .subject("integracion@demo.cl")
                .claim("uid", 7)
                .claim("email", "integracion@demo.cl")
                .claim("roles", List.of(rol))
                .issuedAt(new Date(ahora))
                .expiration(new Date(ahora + 600_000))
                .signWith(Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }
}
