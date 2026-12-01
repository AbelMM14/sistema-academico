package com.academic.config;

import com.academic.model.Usuario;
import com.academic.repository.UsuarioRepository;
import com.academic.security.JwtAuthFilter;
import com.academic.security.JwtService;
import com.academic.service.UserDetailsServiceImpl;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private UserDetailsServiceImpl userDetailsService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private JwtService jwtService;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    /**
     * Login correcto en la web: se genera el JWT y se guarda en una cookie HttpOnly.
     * Desde ese momento, el navegador envía la cookie en cada petición y JwtAuthFilter la valida.
     */
    @Bean
    public AuthenticationSuccessHandler customSuccessHandler() {
        return (request, response, authentication) -> {
            String email = authentication.getName();
            Usuario usuario = usuarioRepository.findByEmail(email).orElse(null);
            if (usuario != null) {
                String token = jwtService.generarToken(usuario);
                response.addHeader(HttpHeaders.SET_COOKIE,
                        jwtService.crearCookie(token, request.isSecure()).toString());

                // Los controllers siguen leyendo el usuario desde la sesión
                HttpSession session = request.getSession();
                session.setAttribute("usuario", usuario);
            }
            response.sendRedirect("/dashboard");
        };
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // Recursos estáticos y rutas públicas
                .requestMatchers("/css/**", "/js/**", "/img/**", "/login", "/error").permitAll()

                // API: el login es público (ahí se obtiene el token)
                .requestMatchers("/api/auth/login").permitAll()

                // Módulos de administración exclusiva
                .requestMatchers("/usuarios/**", "/docentes/**", "/estudiantes/**").hasRole("ADMIN")

                // Gestión de matrículas (Admin gestiona todas; Estudiante consulta y se inscribe)
                .requestMatchers("/matriculas/nueva", "/matriculas/eliminar/**").hasRole("ADMIN")
                .requestMatchers("/matriculas/**").hasAnyRole("ADMIN", "ESTUDIANTE")

                // Cursos, Periodos, Calificaciones y Asistencias accesibles por Admin y Docente
                .requestMatchers("/cursos/**", "/periodos/**", "/asignaciones/**", "/evaluaciones/**", "/asistencias/**", "/sesiones/**", "/contenido-curso/**").hasAnyRole("ADMIN", "DOCENTE")

                // Módulo exclusivo de estudiante
                .requestMatchers("/mis-cursos/**").hasRole("ESTUDIANTE")

                // Vistas comunes autenticadas
                .requestMatchers("/dashboard/**", "/historial/**").authenticated()

                .anyRequest().authenticated()
            )
            // JWT: la autenticación ya NO se guarda en la sesión. En cada petición
            // el usuario se reconoce solo si trae un token válido.
            .securityContext(ctx -> ctx
                .securityContextRepository(new RequestAttributeSecurityContextRepository())
            )
            // El filtro JWT se ejecuta antes del filtro de login de Spring Security
            .addFilterBefore(new JwtAuthFilter(jwtService, userDetailsService, usuarioRepository),
                    UsernamePasswordAuthenticationFilter.class)
            // La API usa el token en la cabecera, no formularios: no necesita CSRF
            .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
            .formLogin(login -> login
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .successHandler(customSuccessHandler())
                .failureUrl("/login?error=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID", JwtService.COOKIE)
                .permitAll()
            )
            .exceptionHandling(ex -> ex
                // En la API, sin token válido se responde 401 en vez de redirigir al login
                .defaultAuthenticationEntryPointFor(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                        new AntPathRequestMatcher("/api/**"))
                .accessDeniedPage("/acceso-denegado")
            );

        return http.build();
    }
}
