package com.academic.service;

import com.academic.dto.EstudianteRiesgo;
import com.academic.model.Evaluacion;

import java.util.List;
import java.util.Optional;

public interface EvaluacionService {

    List<Evaluacion> listarTodos();

    Optional<Evaluacion> buscarPorId(Long id);

    Evaluacion guardar(Evaluacion evaluacion);

    List<Evaluacion> listarPorDocente(Long usuarioId);

    void eliminar(Long id);

    List<Evaluacion> buscarPorMatricula(Long matriculaId);

    List<EstudianteRiesgo> listarEstudiantesEnRiesgo();
}