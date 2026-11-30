package com.academic.service;

import com.academic.model.Sesion;

import java.util.List;
import java.util.Optional;

public interface SesionService {

    List<Sesion> listarTodos();

    List<Sesion> listarPorDocente(Long usuarioId);

    Optional<Sesion> buscarPorId(Long id);

    Sesion guardar(Sesion sesion);

    void eliminar(Long id);
}