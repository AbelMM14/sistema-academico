package com.academic.controller.api;

import com.academic.model.Usuario;
import com.academic.repository.UsuarioRepository;
import com.academic.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Endpoints JSON para probar el JWT sin navegador (Postman, Thunder Client, etc.).
 *
 *  POST /api/auth/login  {"email": "...", "password": "..."}  -> devuelve el token
 *  GET  /api/auth/me     cabecera  Authorization: Bearer <token> -> datos del usuario
 */
@RestController
@RequestMapping("/api/auth")
public class AuthApiController {

    public record LoginRequest(String email, String password) {
    }

    private final AuthenticationManager authenticationManager;
    private final UsuarioRepository usuarioRepository;
    private final JwtService jwtService;

    public AuthApiController(AuthenticationManager authenticationManager,
                             UsuarioRepository usuarioRepository, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.usuarioRepository = usuarioRepository;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody LoginRequest datos) {
        try {
            // Verifica email y contraseña con BCrypt, igual que el login de la web
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(datos.email(), datos.password()));
            Usuario usuario = usuarioRepository.findByEmail(auth.getName()).orElseThrow();
            return ResponseEntity.ok(Map.of(
                    "token", jwtService.generarToken(usuario),
                    "tipo", "Bearer",
                    "rol", usuario.getRol(),
                    "expiraEnSegundos", jwtService.getExpiracionMs() / 1000));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Correo o contraseña incorrectos."));
        }
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me(Authentication auth) {
        return usuarioRepository.findByEmail(auth.getName())
                .<ResponseEntity<Map<String, Object>>>map(u -> ResponseEntity.ok(Map.of(
                        "email", u.getEmail(),
                        "nombre", u.getNombre() + " " + u.getApellido(),
                        "rol", u.getRol())))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }
}
