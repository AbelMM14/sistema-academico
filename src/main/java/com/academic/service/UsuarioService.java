package com.academic.service;

import com.academic.model.Usuario;

import java.util.List;
import java.util.Optional;

public interface UsuarioService {

    Optional<Usuario> login(String email, String password);

    List<Usuario> listarTodos();

    Optional<Usuario> buscarPorId(Long id);

    Optional<Usuario> buscarPorEmail(String email);

    boolean existeEmail(String email);

    String codificarPassword(String password);

    Usuario registrar(Usuario datos);

    Usuario actualizar(Usuario datos);

    Usuario guardar(Usuario usuario);

    void eliminar(Long id);

    long contarTotal();
}