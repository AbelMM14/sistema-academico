package com.academic.service.impl;

import com.academic.dto.EstudianteRiesgo;
import com.academic.model.Evaluacion;
import com.academic.repository.EvaluacionRepository;
import com.academic.service.EvaluacionService;
import com.academic.service.Validaciones;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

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
    public Evaluacion guardar(Evaluacion evaluacion) {
        String tipo = evaluacion.getTipoEvaluacion();
        Validaciones.exigir(!Validaciones.vacio(tipo) && tipo.length() <= 50,
                "Ingresa el tipo de evaluación (máximo 50 caracteres).");
        Validaciones.exigir(evaluacion.getNota() != null
                        && evaluacion.getNota() >= 0 && evaluacion.getNota() <= 20,
                "La nota debe estar entre 0 y 20");
        if (evaluacion.getComponente() != null && evaluacion.getComponente().getId() != null) {
            Long comp = evaluacion.getComponente().getId();
            Long mat = evaluacion.getMatricula().getId();
            boolean duplicado = repository.findByMatriculaId(mat).stream()
                .anyMatch(e -> e.getComponente() != null && comp.equals(e.getComponente().getId())
                    && (evaluacion.getId() == null || !evaluacion.getId().equals(e.getId())));
            Validaciones.exigir(!duplicado, "Ya existe una nota para esta evaluación y estudiante.");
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