package cl.duoc.oursour.auth_service.service;

import cl.duoc.oursour.auth_service.dto.AuthResponse;
import cl.duoc.oursour.auth_service.dto.LoginRequest;
import cl.duoc.oursour.auth_service.dto.RegistroRequest;
import cl.duoc.oursour.auth_service.entity.Rol;
import cl.duoc.oursour.auth_service.entity.Usuario;
import cl.duoc.oursour.auth_service.error.ApiException;
import cl.duoc.oursour.auth_service.repository.RolRepository;
import cl.duoc.oursour.auth_service.repository.UsuarioRepository;
import cl.duoc.oursour.auth_service.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Registro y login con BCrypt y JwtService reales; solo los repositorios son mocks
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    static final String SECRET = "clave-de-prueba-de-al-menos-32-bytes-para-hmac";

    @Mock UsuarioRepository usuarioRepository;
    @Mock RolRepository rolRepository;

    PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    JwtService jwtService = new JwtService(SECRET, 86400000L, "oursour-auth");
    AuthService service;
    Rol rolUser;

    @BeforeEach
    void setUp() {
        service = new AuthService(usuarioRepository, rolRepository, passwordEncoder, jwtService);
        rolUser = new Rol((byte) 2, "ROLE_USER");
        when(rolRepository.findByNombre("ROLE_USER")).thenReturn(Optional.of(rolUser));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });
    }

    Usuario usuarioGuardado(String email, String password, boolean activo) {
        Usuario u = new Usuario();
        u.setId(2L);
        u.setEmail(email);
        u.setNombre("Valentina");
        u.setPasswordHash(passwordEncoder.encode(password));
        u.setActivo(activo);
        u.setRoles(Set.of(rolUser));
        return u;
    }

    Claims claimsDe(String token) {
        return Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    @Test
    void registroCreaUnConsumidorConLaPasswordHasheada() {
        when(usuarioRepository.existsByEmail("ana@correo.cl")).thenReturn(false);

        AuthResponse resp = service.registrar(new RegistroRequest("ana@correo.cl", "Secreta123", "Ana"));

        assertThat(resp.roles()).containsExactly("ROLE_USER");
        assertThat(resp.email()).isEqualTo("ana@correo.cl");
        org.mockito.ArgumentCaptor<Usuario> captor = org.mockito.ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        String hash = captor.getValue().getPasswordHash();
        assertThat(hash).isNotEqualTo("Secreta123");
        assertThat(passwordEncoder.matches("Secreta123", hash)).isTrue();
    }

    @Test
    void registroConCorreoExistenteDa409() {
        when(usuarioRepository.existsByEmail("ana@correo.cl")).thenReturn(true);

        assertThatThrownBy(() -> service.registrar(new RegistroRequest("ana@correo.cl", "Secreta123", "Ana")))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCodigo()).isEqualTo("EMAIL_YA_REGISTRADO"));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void loginCorrectoEntregaUnTokenConUidEmailYRoles() {
        when(usuarioRepository.findByEmail("valentina@demo.cl"))
                .thenReturn(Optional.of(usuarioGuardado("valentina@demo.cl", "Demo123!", true)));

        AuthResponse resp = service.login(new LoginRequest("valentina@demo.cl", "Demo123!"));

        Claims claims = claimsDe(resp.token());
        assertThat(claims.getSubject()).isEqualTo("valentina@demo.cl");
        assertThat(claims.get("uid", Long.class)).isEqualTo(2L);
        assertThat(claims.get("email", String.class)).isEqualTo("valentina@demo.cl");
        assertThat(claims.get("roles", java.util.List.class)).containsExactly("ROLE_USER");
    }

    @Test
    void loginConPasswordIncorrectaDa401() {
        when(usuarioRepository.findByEmail("valentina@demo.cl"))
                .thenReturn(Optional.of(usuarioGuardado("valentina@demo.cl", "Demo123!", true)));

        assertThatThrownBy(() -> service.login(new LoginRequest("valentina@demo.cl", "otra-clave")))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCodigo()).isEqualTo("CREDENCIALES_INVALIDAS"));
    }

    @Test
    void loginDeUnCorreoQueNoExisteDaElMismoErrorQuePasswordIncorrecta() {
        when(usuarioRepository.findByEmail("nadie@demo.cl")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest("nadie@demo.cl", "Demo123!")))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getCodigo()).isEqualTo("CREDENCIALES_INVALIDAS");
                    assertThat(e.getMessage()).isEqualTo("Credenciales invalidas.");
                });
    }

    @Test
    void loginDeUnUsuarioDadoDeBajaDa401() {
        when(usuarioRepository.findByEmail("valentina@demo.cl"))
                .thenReturn(Optional.of(usuarioGuardado("valentina@demo.cl", "Demo123!", false)));

        assertThatThrownBy(() -> service.login(new LoginRequest("valentina@demo.cl", "Demo123!")))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCodigo()).isEqualTo("CREDENCIALES_INVALIDAS"));
    }
}
