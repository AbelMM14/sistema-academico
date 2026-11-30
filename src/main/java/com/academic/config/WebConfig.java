package com.academic.config;

import jakarta.servlet.SessionTrackingMode;
import org.springframework.boot.web.servlet.ServletContextInitializer;
import org.springframework.boot.web.servlet.server.CookieSameSiteSupplier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.EnumSet;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Se desactivan los interceptores manuales previos para delegar 
        // la autenticación, roles y CSRF a Spring Security (SecurityFilterChain)
        /*
        registry.addInterceptor(csrfInterceptor).addPathPatterns("/**").order(0);
        registry.addInterceptor(authInterceptor).addPathPatterns("/**").order(1);
        */
    }

    /**
     * La sesión viaja solo en la cookie, nunca expuesta en la URL (";jsessionid=...").
     */
    @Bean
    public ServletContextInitializer sesionSoloPorCookie() {
        return servletContext -> servletContext.setSessionTrackingModes(EnumSet.of(SessionTrackingMode.COOKIE));
    }

    /**
     * La cookie de sesión no se envía en peticiones POST de sitios externos.
     */
    @Bean
    public CookieSameSiteSupplier cookieSesionSameSite() {
        return CookieSameSiteSupplier.ofLax().whenHasName("JSESSIONID");
    }
}