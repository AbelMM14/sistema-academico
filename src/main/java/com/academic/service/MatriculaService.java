package com.academic.service;

import com.academic.dto.DetalleMatricula;
import com.academic.dto.HistorialCurso;
import com.academic.dto.MatriculaForm;
import com.academic.model.CursoPeriodo;
import com.academic.model.Matricula;
import com.academic.model.PeriodoAcademico;

import java.util.List;
import java.util.Optional;

public interface MatriculaService {

    String ACTIVO = "ACTIVO";
    String RETIRADO = "RETIRADO";
    String CULMINADO = "CULMINADO";
    List<String> ESTADOS = List.of(ACTIVO, RETIRADO, CULMINADO);

    Optional<PeriodoAcademico> periodoAbierto();

    String getPeriodoMatricula();

    List<CursoPeriodo> cursosDisponibles();

    List<CursoPeriodo> seccionesParaMatricular();

    void matricularCursos(Long usuarioId, List<Long> cursosIds);

    Matricula registrarPorAdmin(MatriculaForm form);

    void darDeBaja(Long id);

    void reactivar(Long id);

    List<Matricula> filtrar(String texto, Long periodoId, Long cursoId, Long seccionId, String estado);

    DetalleMatricula detalle(Long id);

    List<Matricula> listarTodos();

    Optional<Matricula> buscarPorId(Long id);

    boolean existeMatricula(Long estudianteId, Long cursoPeriodoId);

    List<Matricula> listarPorDocente(Long usuarioId);

    List<Matricula> buscarPorEstudiante(Long estudianteId);

    long contarTotal();

    long contarActivas();

    List<Matricula> listarActivasPorCursoPeriodo(Long cursoPeriodoId);

    List<HistorialCurso> historialPorEstudiante(Long estudianteId);
}