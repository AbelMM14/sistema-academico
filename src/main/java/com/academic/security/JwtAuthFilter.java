package com.academic.security;

import com.academic.repository.UsuarioRepository;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Se ejecuta en CADA petición, antes de que Spring Security decida si deja pasar.
 *
 * 1. Busca el token: primero en la cabecera "Authorization: Bearer ..." (API / Postman)
 *    y si no está, en la cookie "JWT" (navegador).
 * 2. Si el token es válido, marca al usuario como autenticado para esta petición.
 * 3. Si es falso o venció, borra la cookie: Spring Security lo enviará al login.
 *
 * No es @Component a propósito: así solo se registra dentro de Spring Security (SecurityConfig)
 * y no se ejecuta dos veces.
 */
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final UsuarioRepository usuarioRepository;

    public JwtAuthFilter(JwtService jwtService, UserDetailsService userDetailsService,
                         UsuarioRepository usuarioRepository) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String token = extraerToken(request);

        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                String email = jwtService.validarYObtenerEmail(token);
                UserDetails detalles = userDetailsService.loadUserByUsername(email);

                UsernamePasswordAuthenticationToken autenticacion =
                        new UsernamePasswordAuthenticationToken(detalles, null, detalles.getAuthorities());
                autenticacion.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                SecurityContext contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(autenticacion);
                SecurityContextHolder.setContext(contexto);

                // Los controllers y el menú lateral leen el usuario desde la sesión:
                // lo dejamos cargado para no tener que modificarlos.
                if (!request.getRequestURI().startsWith("/api/")) {
                    HttpSession sesion = request.getSession();
                    if (sesion.getAttribute("usuario") == null) {
                        usuarioRepository.findByEmail(email)
                                .ifPresent(u -> sesion.setAttribute("usuario", u));
                    }
                }
            } catch (JwtException | IllegalArgumentException | UsernameNotFoundException e) {
                // Token inválido, modificado o vencido: se descarta.
                response.addHeader(HttpHeaders.SET_COOKIE, jwtService.borrarCookie().toString());
                HttpSession sesion = request.getSession(false);
                if (sesion != null) sesion.removeAttribute("usuario");
            }
        }

        chain.doFilter(request, response);
    }

    private String extraerToken(HttpServletRequest request) {
        String cabecera = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (cabecera != null && cabecera.startsWith("Bearer ")) {
            return cabecera.substring(7);
        }
        if (request.getCookies() != null) {
            for (Cookie c : request.getCookies()) {
                if (JwtService.COOKIE.equals(c.getName()) && !c.getValue().isBlank()) {
                    return c.getValue();
                }
            }
        }
        return null;
    }
}
