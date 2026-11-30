package com.academic.service;

import com.academic.model.Docente;

import java.util.List;
import java.util.Optional;

public interface DocenteService {

    List<Docente> listarTodos();

    List<Docente> buscar(String termino);

    Optional<Docente> buscarPorId(Long id);

    Optional<Docente> buscarPorUsuario(Long usuarioId);

    Docente registrar(Docente datos);

    Docente actualizar(Docente datos);

    Docente guardar(Docente docente);

    void eliminar(Long id);

    long contarTotal();

    boolean existeDni(String dni, Long excludeId);

    boolean existeEmail(String email, Long excludeId);

    boolean existeTelefono(String telefono, Long excludeId);
}