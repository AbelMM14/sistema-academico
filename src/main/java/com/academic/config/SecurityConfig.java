package com.academic.config;

import com.academic.model.Usuario;
import com.academic.repository.UsuarioRepository;
import com.academic.service.UserDetailsServiceImpl;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private UserDetailsServiceImpl userDetailsService;

    @Autowired
    private UsuarioRepository usuarioRepository;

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

    @Bean
    public AuthenticationSuccessHandler customSuccessHandler() {
        return (request, response, authentication) -> {
            String email = authentication.getName();
            Usuario usuario = usuarioRepository.findByEmail(email).orElse(null);
            if (usuario != null) {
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
                .deleteCookies("JSESSIONID")
                .permitAll()
            )
            .exceptionHandling(ex -> ex
                .accessDeniedPage("/acceso-denegado")
            );

        return http.build();
    }
}