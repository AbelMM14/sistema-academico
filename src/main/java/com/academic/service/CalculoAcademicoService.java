package com.academic.service;

public interface CalculoAcademicoService {

    /**
     * Calcula el promedio ponderado de una matrícula en una sección específica.
     * Retorna null si aún no existe ninguna calificación durante el periodo activo,
     * o 0.0 si es el cierre definitivo del periodo y no tiene notas.
     */
    Double promedio(Long matriculaId, Long seccionId, boolean cierre);
}