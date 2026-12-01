package com.academic.security;

import com.academic.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.util.Date;

/**
 * Crea y valida los tokens JWT.
 *
 * Un JWT tiene 3 partes separadas por puntos: cabecera.contenido.firma
 *  - contenido (claims): a quién pertenece (subject = email), su rol y cuándo vence.
 *  - firma: se calcula con la clave secreta (HMAC-SHA256). Si alguien modifica el
 *    contenido, la firma deja de coincidir y el token se rechaza.
 */
@Service
public class JwtService {

    /** Nombre de la cookie donde el navegador guarda el token. */
    public static final String COOKIE = "JWT";

    private final SecretKey clave;
    private final long expiracionMs;

    public JwtService(@Value("${jwt.secret}") String secretoBase64,
                      @Value("${jwt.expiracion-ms}") long expiracionMs) {
        this.clave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretoBase64));
        this.expiracionMs = expiracionMs;
    }

    /** Genera un token firmado para el usuario que acaba de iniciar sesión. */
    public String generarToken(Usuario usuario) {
        Date ahora = new Date();
        return Jwts.builder()
                .subject(usuario.getEmail())
                .claim("rol", usuario.getRol())
                .claim("nombre", usuario.getNombre() + " " + usuario.getApellido())
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + expiracionMs))
                .signWith(clave)
                .compact();
    }

    /**
     * Comprueba la firma y la fecha de vencimiento y devuelve el email del dueño.
     * Lanza JwtException si el token es falso, fue modificado o ya venció.
     */
    public String validarYObtenerEmail(String token) throws JwtException {
        Claims claims = Jwts.parser()
                .verifyWith(clave)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return claims.getSubject();
    }

    public long getExpiracionMs() {
        return expiracionMs;
    }

    /** Cookie HttpOnly: JavaScript no puede leerla, así un script malicioso no roba el token. */
    public ResponseCookie crearCookie(String token, boolean segura) {
        return ResponseCookie.from(COOKIE, token)
                .httpOnly(true)
                .secure(segura)
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ofMillis(expiracionMs))
                .build();
    }

    /** Cookie vacía que el navegador interpreta como "borra el token". */
    public ResponseCookie borrarCookie() {
        return ResponseCookie.from(COOKIE, "")
                .httpOnly(true)
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build();
    }
}
