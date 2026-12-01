package com.academic.service.impl;

import com.academic.dto.EstudianteRiesgo;
import com.academic.model.Evaluacion;
import com.academic.repository.EvaluacionRepository;
import com.academic.service.EvaluacionService;
import com.academic.service.Validaciones;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class EvaluacionServiceImpl implements EvaluacionService {

    @Autowired
    private EvaluacionRepository repository;

    @Override
    public List<Evaluacion> listarTodos() {
        return repository.findAll();
    }

    @Override
    public Optional<Evaluacion> buscarPorId(Long id) {
        return repository.findById(id);
    }

    @Override
    @Transactional
    public Evaluacion guardar(Evaluacion evaluacion) {
        String tipo = evaluacion.getTipoEvaluacion();
        Validaciones.exigir(!Validaciones.vacio(tipo) && tipo.length() <= 50,
                "Ingresa el tipo de evaluación (máximo 50 caracteres).");
        Validaciones.exigir(evaluacion.getNota() != null
                        && evaluacion.getNota() >= 0 && evaluacion.getNota() <= 20,
                "La nota debe estar entre 0 y 20.");

        // Si viene con componente y matrícula, verificamos si ya existe registro previo
        if (evaluacion.getComponente() != null && evaluacion.getComponente().getId() != null
                && evaluacion.getMatricula() != null && evaluacion.getMatricula().getId() != null) {
            
            Long compId = evaluacion.getComponente().getId();
            Long matId = evaluacion.getMatricula().getId();

            Optional<Evaluacion> existente = repository.findByMatriculaId(matId).stream()
                    .filter(e -> e.getComponente() != null && compId.equals(e.getComponente().getId()))
                    .findFirst();

            if (existente.isPresent()) {
                Evaluacion actual = existente.get();
                // Si el ID es nulo o coincide con el registro existente, actualizamos los valores
                if (evaluacion.getId() == null || evaluacion.getId().equals(actual.getId())) {
                    actual.setNota(evaluacion.getNota());
                    actual.setTipoEvaluacion(evaluacion.getTipoEvaluacion());
                    if (actual.getFecha() == null) {
                        actual.setFecha(LocalDate.now());
                    }
                    return repository.save(actual);
                } else {
                    // Si el ID enviado era distinto del ya existente, hay conflicto real
                    Validaciones.exigir(false, "Ya existe una nota para esta evaluación y estudiante.");
                }
            }
        }

        if (evaluacion.getFecha() == null) {
            evaluacion.setFecha(LocalDate.now());
        }

        return repository.save(evaluacion);
    }

    @Override
    public List<Evaluacion> listarPorDocente(Long usuarioId) {
        return repository.findByDocenteUsuarioId(usuarioId);
    }

    @Override
    public void eliminar(Long id) {
        repository.deleteById(id);
    }

    @Override
    public List<Evaluacion> buscarPorMatricula(Long matriculaId) {
        return repository.findByMatriculaId(matriculaId);
    }

    @Override
    public List<EstudianteRiesgo> listarEstudiantesEnRiesgo() {
        return repository.findEstudiantesEnRiesgo();
    }
}