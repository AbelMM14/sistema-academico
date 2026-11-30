package com.academic.service;

import com.academic.model.Asistencia;
import com.academic.model.Matricula;
import com.academic.model.Sesion;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public interface AsistenciaService {

    Set<String> ESTADOS = Set.of("PRESENTE", "AUSENTE", "TARDANZA");

    List<Asistencia> listar();

    List<Asistencia> listarPorSesion(Long sesionId);

    Map<Long, Long> contarPorSesion();

    Optional<Asistencia> buscarPorId(Long id);

    Asistencia guardar(Asistencia asistencia);

    void eliminar(Long id);

    void registrarMasivo(Sesion sesion, List<Matricula> matriculas, Map<Long, String> estados);
}