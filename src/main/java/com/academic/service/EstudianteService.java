package com.academic.service;

import com.academic.model.Estudiante;

import java.util.List;
import java.util.Optional;

public interface EstudianteService {

    List<Estudiante> listarTodos();

    List<Estudiante> listarOrdenados();

    List<Estudiante> buscar(String termino);

    Optional<Estudiante> buscarPorId(Long id);

    Optional<Estudiante> buscarPorUsuario(Long usuarioId);

    Estudiante registrar(Estudiante datos);

    Estudiante actualizar(Estudiante datos);

    Estudiante guardar(Estudiante estudiante);

    void eliminar(Long id);

    long contarTotal();

    boolean existeDni(String dni, Long excludeId);

    boolean existeEmail(String email, Long excludeId);

    boolean existeTelefono(String telefono, Long excludeId);
}