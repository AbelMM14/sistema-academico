package com.academic.service;

import com.academic.dto.SeguimientoCurso;
import com.academic.dto.SeguimientoEstudiante;
import com.academic.model.*;
import com.academic.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class SeguimientoAcademicoService {
    private final MatriculaRepository matriculas;
    private final ComponenteEvaluacionRepository componentes;
    private final EvaluacionRepository evaluaciones;

    public SeguimientoAcademicoService(MatriculaRepository matriculas,
            ComponenteEvaluacionRepository componentes, EvaluacionRepository evaluaciones) {
        this.matriculas = matriculas;
        this.componentes = componentes;
        this.evaluaciones = evaluaciones;
    }

    /** Solo calcula alertas de matrículas activas del periodo activo. */
    @Transactional(readOnly = true)
    public List<SeguimientoEstudiante> alertasDelPeriodo(Long periodoId) {
        List<Matricula> lista = matriculas.findByCursoPeriodoPeriodoIdAndEstado(periodoId, "ACTIVO");
        Map<Long, SeguimientoEstudiante> grupos = new LinkedHashMap<>();
        for (Matricula m : lista) {
            SeguimientoCurso seguimiento = calcular(m);
            if (!"Alerta temprana".equals(seguimiento.getSituacion())
                    && !"Riesgo académico".equals(seguimiento.getSituacion())) continue;
            Estudiante estudiante = m.getEstudiante();
            grupos.computeIfAbsent(estudiante.getId(), k -> new SeguimientoEstudiante(estudiante))
                    .getCursos().add(seguimiento);
        }
        return new ArrayList<>(grupos.values());
    }

    @Transactional(readOnly = true)
    public SeguimientoCurso calcular(Matricula matricula) {
        if (!"ACTIVO".equals(matricula.getEstado()) || matricula.getCursoPeriodo().getPeriodo() == null
                || !PeriodoAcademico.ESTADO_ACTIVO.equals(matricula.getCursoPeriodo().getPeriodo().getEstado())) {
            return new SeguimientoCurso(matricula, null, 0, "No corresponde");
        }
        List<ComponenteEvaluacion> lista = componentes.findByCursoPeriodoIdOrderByNombreAsc(matricula.getCursoPeriodo().getId());
        double totalPesos = lista.stream().filter(c -> c.getPeso() != null).mapToDouble(ComponenteEvaluacion::getPeso).sum();
        if (lista.isEmpty() || Math.abs(totalPesos - 100.0) > 0.001) {
            return new SeguimientoCurso(matricula, null, 0, "Evaluaciones pendientes de configurar");
        }
        Map<Long, Double> notas = new HashMap<>();
        for (Evaluacion e : evaluaciones.findByMatriculaId(matricula.getId())) {
            if (e.getComponente() != null && e.getNota() != null && e.getComponente().getId() != null) {
                notas.putIfAbsent(e.getComponente().getId(), e.getNota());
            }
        }
        double suma = 0, avance = 0;
        for (ComponenteEvaluacion c : lista) {
            Double nota = notas.get(c.getId());
            if (nota != null && c.getPeso() != null) {
                suma += nota * c.getPeso();
                avance += c.getPeso();
            }
        }
        if (avance == 0) return new SeguimientoCurso(matricula, null, 0, "Sin información suficiente");
        double promedioReal = suma / avance;
        double promedio = BigDecimal.valueOf(promedioReal).setScale(2, RoundingMode.HALF_UP).doubleValue();
        double avanceVisible = BigDecimal.valueOf(avance).setScale(2, RoundingMode.HALF_UP).doubleValue();
        String situacion = "Sin alerta por notas";
        if (promedio < 11.0) {
            situacion = avanceVisible < 40.0 ? "Alerta temprana" : "Riesgo académico";
        }
        return new SeguimientoCurso(matricula, promedio, avanceVisible, situacion);
    }
}
