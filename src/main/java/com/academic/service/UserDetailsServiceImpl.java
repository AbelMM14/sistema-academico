package com.academic.service;

import com.academic.model.Usuario;
import com.academic.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado con email: " + email));

        String rolLimpio = usuario.getRol().toUpperCase().replace("ROLE_", "");
        SimpleGrantedAuthority autoridad = new SimpleGrantedAuthority("ROLE_" + rolLimpio);

        return new User(
                usuario.getEmail(),
                usuario.getPassword(),
                Collections.singletonList(autoridad)
        );
    }
}