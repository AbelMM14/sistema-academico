package com.academic.service;

import com.academic.model.PeriodoAcademico;

import java.util.List;
import java.util.Optional;

public interface PeriodoAcademicoService {

    List<PeriodoAcademico> listarTodos();

    Optional<PeriodoAcademico> buscarPorId(Long id);

    Optional<PeriodoAcademico> periodoActivo();

    Optional<PeriodoAcademico> periodoConMatriculaAbierta();

    PeriodoAcademico guardar(PeriodoAcademico datos);

    PeriodoAcademico activar(Long id);

    int cerrar(Long id);

    PeriodoAcademico abrirMatricula(Long id);

    PeriodoAcademico cerrarMatricula(Long id);

    void eliminar(Long id);

    long contarTotal();
}