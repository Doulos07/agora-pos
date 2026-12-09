package com.doulos.agora_pos.auth.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.function.Function;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long accessExpirationMs;

    public JwtService(
            @Value("${app.jwt.secret}") String jwtSecret,
            @Value("${app.jwt.access-expiration-ms}") long accessExpirationMs
    ) {
        // Decodifica la clave Base64 una sola vez al iniciar Spring
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
        this.accessExpirationMs = accessExpirationMs;
    }

    /**
     * Genera un Access Token JWT con los datos del usuario autenticado y la configuración de entorno.
     * <ul>
     *     <li><b>subject:</b> a quién le pertenece el JWT (email/username)</li>
     *     <li><b>issuedAt:</b> fecha de creación en UTC</li>
     *     <li><b>expiration:</b> fecha actual más los milisegundos configurados en .env</li>
     *     <li><b>signWith:</b> firma criptográfica HMAC para evitar alteraciones</li>
     * </ul>
     *
     * @param userDetails usuario autenticado desde Spring Security
     * @return token JWT compacto firmado
     */
    public String generateAccessToken(UserDetails userDetails) {
        Instant hoy = Instant.now();
        Instant expiracion = hoy.plusMillis(accessExpirationMs);

        return Jwts.builder()
                .subject(userDetails.getUsername())
                .issuedAt(Date.from(hoy))
                .expiration(Date.from(expiracion))
                .signWith(signingKey)
                .compact();
    }

    /**
     * Extrae el identificador del usuario (claim estándar {@code sub}) desde el token.
     */
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    /**
     * Verifica que el token pertenezca al usuario esperado y que no haya expirado.
     */
    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return username.equals(userDetails.getUsername()) && !isTokenExpired(token);
    }

    /**
     * Comprueba si la fecha de expiración ({@code exp}) es anterior al instante actual.
     */
    private boolean isTokenExpired(String token) {
        return extractClaim(token, Claims::getExpiration).before(new Date());
    }

    /**
     * Extrae un dato puntual del payload aplicando una función sobre los {@link Claims}.
     *
     * @param token          JWT recibido en la cabecera Authorization
     * @param claimsResolver función que selecciona el campo deseado (ej. {@code Claims::getSubject})
     * @param <T>            tipo de dato esperado sin necesidad de hacer cast manual
     * @return valor del claim solicitado
     */
    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    /**
     * Abre el JWT, valida su firma y fecha de expiración, y devuelve el mapa completo de claims (payload).
     * Lanza {@code JwtException} si el token fue manipulado o ya venció.
     */
    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                // Verifica que la firma coincida con nuestra clave secreta
                .verifyWith(signingKey)
                .build()
                // Parsea el payload y valida automáticamente el claim exp
                .parseSignedClaims(token)
                .getPayload();
    }
}