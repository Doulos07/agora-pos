package com.doulos.agora_pos.auth.service;

import com.doulos.agora_pos.auth.dto.auth.AuthResponse;
import com.doulos.agora_pos.auth.dto.auth.LoginPinRequest;
import com.doulos.agora_pos.auth.dto.auth.LoginRequest;
import com.doulos.agora_pos.auth.dto.auth.OperadorPinResponse;
import com.doulos.agora_pos.auth.dto.auth.RefreshTokenRequest;
import com.doulos.agora_pos.auth.dto.auth.UsuarioActualResponse;
import com.doulos.agora_pos.auth.entity.Permiso;
import com.doulos.agora_pos.auth.entity.Rol;
import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.auth.entity.UsuarioSesion;
import com.doulos.agora_pos.auth.repository.UsuarioRepository;
import com.doulos.agora_pos.auth.repository.UsuarioSesionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Servicio encargado del ciclo de vida de autenticación y sesiones en Ágora POS.
 * <p>
 * Coordina la validación de credenciales, la emisión de Access Tokens JWT (stateless)
 * y la gestión persistente de Refresh Tokens hasheados con rotación de un solo uso
 * y expiración absoluta desde el login inicial.
 * </p>
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final int MAX_PIN_INTENTOS = 5;
    private static final long PIN_BLOQUEO_SEGUNDOS = 300;

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UsuarioSesionRepository usuarioSesionRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final ConcurrentHashMap<Long, PinAttemptState> pinAttempts = new ConcurrentHashMap<>();

    @Value("${app.jwt.refresh-expiration-days}")
    private long refreshExpirationDays;

    /**
     * Auténtica a un usuario mediante email y contraseña e inicia una nueva sesión persistente.
     *
     * @param request   credenciales de acceso enviadas por el cliente
     * @param userAgent cabecera HTTP User-Agent del navegador o terminal POS
     * @param ip        dirección IP del cliente para auditoría de sesión
     * @return respuesta con Access Token JWT, Refresh Token crudo y datos del usuario
     */
    @Transactional
    public AuthResponse authenticate(LoginRequest request, String userAgent, String ip) {
        // Válida credencial contra UsuarioDetailsService y BCryptPasswordEncoder
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        Usuario usuario = (Usuario) authentication.getPrincipal();
        // Fija el vencimiento absoluto a partir del inicio de sesión
        OffsetDateTime expiraEn = OffsetDateTime.now(ZoneOffset.UTC).plusDays(refreshExpirationDays);
        return emitirTokensYGuardarSesion(usuario, userAgent, ip, expiraEn);
    }

    @Transactional(readOnly = true)
    public List<OperadorPinResponse> listarOperadoresPin() {
        return usuarioRepository.findByActivoTrueAndPinHashIsNotNullOrderByNombreCompletoAsc().stream()
                .map(u -> new OperadorPinResponse(u.getId(), u.getNombreCompleto()))
                .toList();
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public AuthResponse autenticarConPin(LoginPinRequest request, String userAgent, String ip) {
        Instant ahora = Instant.now();
        PinAttemptState estado = pinAttempts.get(request.usuarioId());
        if (estado != null && estado.bloqueadoHasta() != null && estado.bloqueadoHasta().isAfter(ahora)) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiados intentos de PIN fallidos. Esperá unos minutos o ingresá con email y contraseña."
            );
        }

        Usuario objetivo = usuarioRepository.findWithRolesAndPermisosById(request.usuarioId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario o PIN inválido"));

        if (!objetivo.isEnabled() || !objetivo.tienePin()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "El usuario no tiene PIN habilitado o está inactivo");
        }

        if (!passwordEncoder.matches(request.pin(), objetivo.getPinHash())) {
            pinAttempts.compute(request.usuarioId(), (_id, prev) -> {
                int fallos = (prev == null || (prev.bloqueadoHasta() != null && prev.bloqueadoHasta().isBefore(ahora)))
                        ? 1
                        : prev.fallos() + 1;
                Instant bloqueo = fallos >= MAX_PIN_INTENTOS ? ahora.plusSeconds(PIN_BLOQUEO_SEGUNDOS) : null;
                return new PinAttemptState(fallos, bloqueo);
            });
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "PIN incorrecto");
        }

        pinAttempts.remove(request.usuarioId());

        // Revoca la sesión previa de la terminal compartida para no dejar refresh tokens sueltos
        if (request.refreshToken() != null && !request.refreshToken().isBlank()) {
            String prevHash = hashToken(request.refreshToken());
            usuarioSesionRepository.findByTokenHashAndRevocadoEnIsNull(prevHash)
                    .ifPresent(s -> {
                        s.revocar(OffsetDateTime.now(ZoneOffset.UTC));
                        usuarioSesionRepository.save(s);
                    });
        }

        OffsetDateTime expiraEn = OffsetDateTime.now(ZoneOffset.UTC).plusDays(refreshExpirationDays);
        return emitirTokensYGuardarSesion(objetivo, userAgent, ip, expiraEn);
    }

    private record PinAttemptState(int fallos, Instant bloqueadoHasta) {}

    /**
     * Renueva las credenciales aplicando rotación de Refresh Token (un solo uso).
     * <ul>
     *     <li>Verifica que el token exista en base de datos y no esté revocado ni expirado.</li>
     *     <li>Comprueba que la cuenta del usuario siga activa.</li>
     *     <li>Revoca el Refresh Token anterior y emite un nuevo par heredando la fecha límite original.</li>
     * </ul>
     *
     * @param request   solicitud con el Refresh Token crudo actual
     * @param userAgent cabecera HTTP User-Agent de la petición de renovación
     * @param ip        dirección IP actual del cliente
     * @return nuevo par de tokens y datos actualizados del usuario
     * @throws ResponseStatusException con estado {@code 401 UNAUTHORIZED} si el token es inválido, revocado, expirado o el usuario está inactivo
     */
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public AuthResponse refresh(RefreshTokenRequest request, String userAgent, String ip) {
        String tokenHash = hashToken(request.refreshToken());
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC);

        UsuarioSesion sesionActual = usuarioSesionRepository.findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token inválido"));

        // RN-SEG-06: reutilizar un token revocado compromete la cuenta y cierra todas las sesiones
        if (sesionActual.estaRevocada()) {
            usuarioSesionRepository.revocarTodasActivasPorUsuario(sesionActual.getUsuario().getId(), ahora);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token reutilizado; se cerraron todas las sesiones");
        }

        if (sesionActual.estaExpirada(ahora)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La sesión expiró");
        }

        Usuario usuario = sesionActual.getUsuario();
        if (!usuario.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario inactivo");
        }

        sesionActual.revocar(ahora);
        usuarioSesionRepository.save(sesionActual);

        return emitirTokensYGuardarSesion(usuario, userAgent, ip, sesionActual.getExpiraEn());
    }

    /**
     * Genera un par de tokens nuevos y persiste la sesión en PostgreSQL guardando solo el hash SHA-256.
     *
     * @param usuario   entidad del usuario autenticado
     * @param userAgent identificador del cliente o navegador
     * @param ip        dirección IP registrada en la sesión
     * @param expiraEn  fecha y hora límite absoluta en UTC de la sesión
     * @return DTO listo para devolver al cliente en login o refresh
     */
    private AuthResponse emitirTokensYGuardarSesion(
            Usuario usuario,
            String userAgent,
            String ip,
            OffsetDateTime expiraEn
    ) {
        String accessToken = jwtService.generateAccessToken(usuario);
        String rawRefreshToken = UUID.randomUUID().toString();

        // Persiste el hash SHA-256 en lugar del token crudo para proteger la base de datos
        UsuarioSesion nuevaSesion = UsuarioSesion.builder()
                .usuario(usuario)
                .tokenHash(hashToken(rawRefreshToken))
                .userAgent(userAgent)
                .ip(ip)
                .expiraEn(expiraEn)
                .build();

        usuarioSesionRepository.save(nuevaSesion);

        Set<String> roles = usuario.getRoles().stream()
                .map(Rol::getNombre)
                .collect(Collectors.toSet());

        return new AuthResponse(
                accessToken,
                rawRefreshToken,
                "Bearer",
                usuario.getId(),
                usuario.getNombreCompleto(),
                usuario.getEmail(),
                roles
        );
    }

    /**
     * Cierra la sesión asociada al Refresh Token registrando su fecha de revocación.
     * <p>
     * Es una operación idempotente: si el token ya estaba revocado o no existe, finaliza sin error.
     * </p>
     *
     * @param request solicitud con el Refresh Token crudo a invalidar
     */
    @Transactional
    public void logout(RefreshTokenRequest request) {
        String tokenHash = hashToken(request.refreshToken());

        // Revoca la sesión solo si continúa activa
        usuarioSesionRepository.findByTokenHashAndRevocadoEnIsNull(tokenHash)
                .ifPresent(sesion -> {
                    sesion.setRevocadoEn(OffsetDateTime.now(ZoneOffset.UTC));
                    usuarioSesionRepository.save(sesion);
                });
    }

    /**
     * Construye el perfil y los permisos efectivos del usuario autenticado.
     *
     * @param usuario entidad cargada en el contexto de seguridad actual
     * @return datos del usuario, roles y códigos de permisos vigentes
     */
    @Transactional(readOnly = true)
    public UsuarioActualResponse obtenerPerfilActual(Usuario usuario) {
        // Extrae los nombres de roles asignados al usuario
        Set<String> roles = usuario.getRoles().stream()
                .map(Rol::getNombre)
                .collect(Collectors.toSet());

        // Aplana todos los códigos de permisos heredados de sus roles
        Set<String> permisos = usuario.getRoles().stream()
                .flatMap(rol -> rol.getPermisos().stream())
                .map(Permiso::getCodigo)
                .collect(Collectors.toSet());

        return new UsuarioActualResponse(
                usuario.getId(),
                usuario.getNombreCompleto(),
                usuario.getEmail(),
                usuario.isEnabled(),
                roles,
                permisos
        );
    }

    /**
     * Calcula el resumen criptográfico SHA-256 en formato hexadecimal de 64 caracteres.
     *
     * @param rawToken Refresh Token original en texto plano
     * @return huella hexadecimal SHA-256 lista para almacenar o buscar por índice en SQL
     */
    private String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritmo SHA-256 no disponible", e);
        }
    }
}