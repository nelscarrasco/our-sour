package cl.duoc.oursour.catalog_service.controller;

import cl.duoc.oursour.catalog_service.dto.MatchResponse;
import cl.duoc.oursour.catalog_service.security.ApiAccessDeniedHandler;
import cl.duoc.oursour.catalog_service.security.AuthEntryPointJwt;
import cl.duoc.oursour.catalog_service.security.JwtAuthenticationFilter;
import cl.duoc.oursour.catalog_service.security.JwtService;
import cl.duoc.oursour.catalog_service.security.SecurityConfig;
import cl.duoc.oursour.catalog_service.service.IngredienteService;
import cl.duoc.oursour.catalog_service.service.MetricaService;
import cl.duoc.oursour.catalog_service.service.ProductoService;
import cl.duoc.oursour.catalog_service.service.RecetaMatchService;
import cl.duoc.oursour.catalog_service.service.RecetaService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * El servicio no confia en el gateway: revalida el JWT y aplica las reglas por rol
 * aunque lo llamen directo al 8082.
 */
@WebMvcTest(properties = "oursour.jwt.secret=" + SeguridadCatalogoTest.SECRETO)
@Import({SecurityConfig.class, JwtService.class, JwtAuthenticationFilter.class,
        AuthEntryPointJwt.class, ApiAccessDeniedHandler.class})
class SeguridadCatalogoTest {

    static final String SECRETO = "clave-de-pruebas-de-al-menos-32-bytes-para-hs256";

    @Autowired MockMvc mvc;

    @MockBean IngredienteService ingredienteService;
    @MockBean ProductoService productoService;
    @MockBean RecetaService recetaService;
    @MockBean RecetaMatchService recetaMatchService;
    @MockBean MetricaService metricaService;

    @Test
    void sinTokenResponde401ConApiError() throws Exception {
        mvc.perform(get("/api/v1/ingredientes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTENTICADO"))
                .andExpect(jsonPath("$.errores").isArray());
    }

    @Test
    void endpointInternoSinTokenResponde401() throws Exception {
        mvc.perform(get("/api/v1/internal/productos").param("ids", "1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenFirmadoConOtraClaveResponde401() throws Exception {
        String falso = token(List.of("ROLE_ADMIN"), "otra-clave-cualquiera-de-al-menos-32-bytes!!", 60_000);
        mvc.perform(get("/api/v1/ingredientes").header("Authorization", "Bearer " + falso))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenExpiradoResponde401() throws Exception {
        String viejo = token(List.of("ROLE_USER"), SECRETO, -60_000);
        mvc.perform(get("/api/v1/ingredientes").header("Authorization", "Bearer " + viejo))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void usuarioPuedeLeerElCatalogo() throws Exception {
        when(ingredienteService.listar(any(), any())).thenReturn(List.of());
        mvc.perform(get("/api/v1/ingredientes").header("Authorization", bearer("ROLE_USER")))
                .andExpect(status().isOk());
    }

    @Test
    void usuarioPuedeHacerMatchAunqueSeaPostSobreRecetas() throws Exception {
        when(recetaMatchService.match(any(), any()))
                .thenReturn(new MatchResponse(List.of(), List.of(), List.of(), List.of(), false));
        mvc.perform(post("/api/v1/recetas/match").header("Authorization", bearer("ROLE_USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ingredienteIds\":[1,13]}"))
                .andExpect(status().isOk());
    }

    @Test
    void matchSinIngredienteIdsEs400() throws Exception {
        mvc.perform(post("/api/v1/recetas/match").header("Authorization", bearer("ROLE_USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maxFaltantes\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION"));
    }

    @Test
    void usuarioNoPuedeCrearNiBorrar() throws Exception {
        mvc.perform(post("/api/v1/ingredientes").header("Authorization", bearer("ROLE_USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Maracuya\",\"categoria\":\"FRUTA\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
        mvc.perform(delete("/api/v1/productos/3").header("Authorization", bearer("ROLE_USER")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/recetas").header("Authorization", bearer("ROLE_USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void usuarioNoVeMetricas() throws Exception {
        mvc.perform(get("/api/v1/admin/metricas/ingredientes-top").header("Authorization", bearer("ROLE_USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminVeMetricas() throws Exception {
        when(metricaService.ingredientesTop(any(), any(), any())).thenReturn(List.of());
        mvc.perform(get("/api/v1/admin/metricas/ingredientes-top").header("Authorization", bearer("ROLE_ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void porIngredienteSinIdsEs400() throws Exception {
        mvc.perform(get("/api/v1/productos/por-ingrediente").header("Authorization", bearer("ROLE_USER")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION"));
    }

    // ---------- tokens ----------

    private String bearer(String rol) {
        return "Bearer " + token(List.of(rol), SECRETO, 60_000);
    }

    private static String token(List<String> roles, String secreto, long msHastaExpirar) {
        long ahora = System.currentTimeMillis();
        return Jwts.builder()
                .subject("prueba@demo.cl")
                .claim("uid", 7)
                .claim("email", "prueba@demo.cl")
                .claim("roles", roles)
                .issuedAt(new Date(ahora - 120_000))
                .expiration(new Date(ahora + msHastaExpirar))
                .signWith(Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }
}
