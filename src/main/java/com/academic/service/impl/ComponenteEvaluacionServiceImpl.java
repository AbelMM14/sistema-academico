package com.academic.service.impl;

import com.academic.model.ComponenteEvaluacion;
import com.academic.model.CursoPeriodo;
import com.academic.repository.ComponenteEvaluacionRepository;
import com.academic.repository.CursoPeriodoRepository;
import com.academic.service.ComponenteEvaluacionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ComponenteEvaluacionServiceImpl implements ComponenteEvaluacionService {

    @Autowired
    private ComponenteEvaluacionRepository repository;

    @Autowired
    private CursoPeriodoRepository secciones;

    @Override
    public List<ComponenteEvaluacion> todos() {
        return repository.findAll();
    }

    @Override
    public List<ComponenteEvaluacion> listar(Long seccionId) {
        return repository.findByCursoPeriodoIdOrderByNombreAsc(seccionId);
    }

    @Override
    public ComponenteEvaluacion buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Componente no encontrado."));
    }

    @Override
    @Transactional
    public ComponenteEvaluacion crear(Long seccionId, String nombre, Double peso) {
        CursoPeriodo cp = secciones.findById(seccionId)
                .orElseThrow(() -> new IllegalArgumentException("Sección inexistente."));
        if (cp.getPeriodo().isCerrado()) {
            throw new IllegalArgumentException("No se puede modificar un periodo cerrado.");
        }
        if (nombre == null || nombre.isBlank() || nombre.trim().length() > 50) {
            throw new IllegalArgumentException("Nombre de evaluación inválido.");
        }
        if (peso == null || !Double.isFinite(peso) || peso <= 0 || peso > 100) {
            throw new IllegalArgumentException("Peso inválido (0-100).");
        }
        if (repository.existsByCursoPeriodoIdAndNombreIgnoreCase(seccionId, nombre.trim())) {
            throw new IllegalArgumentException("Esta evaluación ya existe en la sección.");
        }
        double suma = repository.findByCursoPeriodoIdOrderByNombreAsc(seccionId).stream()
                .mapToDouble(ComponenteEvaluacion::getPeso)
                .sum();
        if (suma + peso > 100.00001) {
            throw new IllegalArgumentException("Los pesos superan el 100 %.");
        }
        ComponenteEvaluacion c = new ComponenteEvaluacion();
        c.setCursoPeriodo(cp);
        c.setNombre(nombre.trim());
        c.setPeso(peso);
        return repository.save(c);
    }
}