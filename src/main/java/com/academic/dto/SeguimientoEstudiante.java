package com.academic.dto;

import com.academic.model.Estudiante;
import lombok.Getter;
import java.util.ArrayList;
import java.util.List;

@Getter
public class SeguimientoEstudiante {
    private final Estudiante estudiante;
    private final List<SeguimientoCurso> cursos = new ArrayList<>();

    public SeguimientoEstudiante(Estudiante estudiante) {
        this.estudiante = estudiante;
    }
}
