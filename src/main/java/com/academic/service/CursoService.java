package com.academic.service;

import com.academic.model.Curso;

import java.util.List;
import java.util.Optional;

public interface CursoService {

    List<Curso> listarTodos();

    List<Curso> buscar(String termino);

    Optional<Curso> buscarPorId(Long id);

    Curso guardar(Curso curso);

    boolean existeCodigo(String codigo, Long excludeId);

    void eliminar(Long id);

    long contarTotal();
}