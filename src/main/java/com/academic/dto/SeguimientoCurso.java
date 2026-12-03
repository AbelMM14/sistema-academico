package com.academic.dto;

import com.academic.model.Matricula;
import lombok.Getter;

/** Situación provisional de una matrícula; no representa el resultado final. */
@Getter
public class SeguimientoCurso {
    private final Matricula matricula;
    private final Double promedio;
    private final double porcentajeEvaluado;
    private final String situacion;

    public SeguimientoCurso(Matricula matricula, Double promedio, double porcentajeEvaluado, String situacion) {
        this.matricula = matricula;
        this.promedio = promedio;
        this.porcentajeEvaluado = porcentajeEvaluado;
        this.situacion = situacion;
    }
}
