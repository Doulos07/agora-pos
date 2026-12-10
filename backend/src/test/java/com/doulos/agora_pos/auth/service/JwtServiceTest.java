package com.doulos.agora_pos.auth.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas unitarias para {@link JwtService} (emisión HS512, extracción de subject y expiración).
 */
class JwtServiceTest {

    private String claveBase64;
    private JwtService jwtService;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        // Clave >= 64 bytes (512 bits) en Base64 para HS512
        claveBase64 = Base64.getEncoder().encodeToString(
                "claveSecretaSuperSeguraParaAgoraPosSupermarketConAlMenos64Bytes1234"
                        .getBytes(StandardCharsets.UTF_8)
        );
        jwtService = new JwtService(claveBase64, 900_000L);

        usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNombreCompleto("Administrador Ágora");
        usuario.setEmail("admin@agora.local");
        usuario.setActivo(true);
        usuario.setRoles(Set.of());
    }

    /** Verifica que un token válido contenga el email como subject y pase la validación. */
    @Test
    @DisplayName("Debe generar un JWT válido y extraer correctamente el email")
    void generateAccessToken_usuarioValido_tokenValidoYExtraeUsername() {
        String token = jwtService.generateAccessToken(usuario);

        assertNotNull(token);
        assertEquals("admin@agora.local", jwtService.extractUsername(token));
        assertTrue(jwtService.isTokenValid(token, usuario));
    }

    /** Verifica que isTokenValid devuelva false si el token pertenece a otro usuario. */
    @Test
    @DisplayName("Debe rechazar un JWT válido si pertenece a otro usuario")
    void isTokenValid_otroUsuario_devuelveFalse() {
        String token = jwtService.generateAccessToken(usuario);

        Usuario otroUsuario = new Usuario();
        otroUsuario.setEmail("cajero@agora.local");

        assertFalse(jwtService.isTokenValid(token, otroUsuario));
    }

    /** Verifica que alterar la firma dispare JwtException. */
    @Test
    @DisplayName("Debe lanzar JwtException cuando la firma del token fue alterada")
    void extractUsername_tokenAlterado_lanzaJwtException() {
        String token = jwtService.generateAccessToken(usuario);
        String tokenAlterado = token.substring(0, token.length() - 2) + "xx";

        assertThrows(JwtException.class, () -> jwtService.extractUsername(tokenAlterado));
    }

    /** Verifica que un token emitido con expiración negativa sea rechazado por expiración. */
    @Test
    @DisplayName("Debe lanzar JwtException cuando el JWT está expirado")
    void isTokenValid_tokenExpirado_lanzaJwtException() {
        JwtService jwtServiceExpirado = new JwtService(claveBase64, -1_000L);
        String tokenExpirado = jwtServiceExpirado.generateAccessToken(usuario);

        assertThrows(JwtException.class, () -> jwtServiceExpirado.isTokenValid(tokenExpirado, usuario));
    }
}