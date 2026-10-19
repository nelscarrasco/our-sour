package cl.duoc.oursour.auth_service.service;

import cl.duoc.oursour.auth_service.dto.*;
import cl.duoc.oursour.auth_service.entity.Rol;
import cl.duoc.oursour.auth_service.entity.Usuario;
import cl.duoc.oursour.auth_service.error.ApiException;
import cl.duoc.oursour.auth_service.repository.RolRepository;
import cl.duoc.oursour.auth_service.repository.UsuarioRepository;
import cl.duoc.oursour.auth_service.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class AuthService {

    private static final String ROL_USER = "ROLE_USER";

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository usuarioRepository, RolRepository rolRepository,
                       PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse registrar(RegistroRequest req) {
        if (usuarioRepository.existsByEmail(req.email())) {
            throw ApiException.emailYaRegistrado();
        }
        Rol rolUser = rolRepository.findByNombre(ROL_USER)
                .orElseThrow(() -> ApiException.noEncontrado("El rol " + ROL_USER + " no existe en el seed."));

        Usuario usuario = new Usuario();
        usuario.setEmail(req.email());
        usuario.setPasswordHash(passwordEncoder.encode(req.password()));
        usuario.setNombre(req.nombre());
        usuario.setActivo(true);
        usuario.setRoles(Set.of(rolUser));
        // El registro SIEMPRE crea ROLE_USER (las cuentas admin solo salen del seed).

        Usuario guardado = usuarioRepository.save(usuario);
        return toAuthResponse(guardado);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        Usuario usuario = usuarioRepository.findByEmail(req.email())
                .orElseThrow(ApiException::credencialesInvalidas);
        if (Boolean.FALSE.equals(usuario.getActivo())
                || !passwordEncoder.matches(req.password(), usuario.getPasswordHash())) {
            // Mismo error exista o no el correo (no se revela si el email existe).
            throw ApiException.credencialesInvalidas();
        }
        return toAuthResponse(usuario);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse perfil(String email) {
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> ApiException.noEncontrado("Usuario no encontrado."));
        return new UsuarioResponse(usuario.getId(), usuario.getEmail(), usuario.getNombre(),
                roles(usuario));
    }

    private AuthResponse toAuthResponse(Usuario usuario) {
        List<String> roles = roles(usuario);
        String token = jwtService.generarToken(usuario, roles);
        return new AuthResponse(token, usuario.getEmail(), usuario.getNombre(), roles);
    }

    private List<String> roles(Usuario usuario) {
        return usuario.getRoles().stream().map(Rol::getNombre).sorted().toList();
    }
}
