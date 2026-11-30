package com.academic.service;

import com.academic.model.ComponenteEvaluacion;

import java.util.List;

public interface ComponenteEvaluacionService {

    List<ComponenteEvaluacion> todos();

    List<ComponenteEvaluacion> listar(Long seccionId);

    ComponenteEvaluacion buscar(Long id);

    ComponenteEvaluacion crear(Long seccionId, String nombre, Double peso);
}