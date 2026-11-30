package com.academic.service;

import com.academic.dto.SeccionForm;
import com.academic.model.AsignacionDocente;
import com.academic.model.CursoPeriodo;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface CursoPeriodoService {

    List<CursoPeriodo> listarTodos();

    List<CursoPeriodo> listar(Long periodoId);

    List<CursoPeriodo> listarDeDocente(Long usuarioId);

    Optional<CursoPeriodo> buscarPorId(Long id);

    boolean dictaSeccion(Long usuarioId, CursoPeriodo seccion);

    Map<Long, List<AsignacionDocente>> docentesPorSeccion(List<CursoPeriodo> secciones);

    Map<Long, Long> matriculadosPorSeccion();

    CursoPeriodo crear(SeccionForm form);

    CursoPeriodo actualizar(SeccionForm form);

    void agregarDocente(Long seccionId, Long docenteId, String rol);

    void quitarDocente(Long seccionId, Long asignacionId);

    void eliminar(Long id);

    String siguienteLetra(Long cursoId, Long periodoId);
}