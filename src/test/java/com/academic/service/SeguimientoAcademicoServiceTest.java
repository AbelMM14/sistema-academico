package com.academic.service;

import com.academic.dto.SeguimientoCurso;
import com.academic.dto.HistorialCurso;
import com.academic.model.*;
import com.academic.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SeguimientoAcademicoServiceTest {
    @Mock MatriculaRepository matriculas;
    @Mock ComponenteEvaluacionRepository componentes;
    @Mock EvaluacionRepository evaluaciones;
    @InjectMocks SeguimientoAcademicoService service;
    Matricula matricula;
    List<ComponenteEvaluacion> lista;

    @BeforeEach void preparar() {
        PeriodoAcademico periodo = new PeriodoAcademico(); periodo.setEstado("ACTIVO");
        CursoPeriodo seccion = new CursoPeriodo(); seccion.setId(3L); seccion.setPeriodo(periodo);
        matricula = new Matricula(); matricula.setId(5L); matricula.setEstado("ACTIVO"); matricula.setCursoPeriodo(seccion);
        lista = new ArrayList<>();
        for (long i = 1; i <= 5; i++) {
            ComponenteEvaluacion c = new ComponenteEvaluacion(); c.setId(i); c.setPeso(20.0); lista.add(c);
        }
    }

    private Evaluacion nota(int posicion, double valor) {
        Evaluacion e = new Evaluacion(); e.setComponente(lista.get(posicion)); e.setNota(valor); return e;
    }

    @Test void unaNotaBajaEsAlertaTemprana() {
        when(componentes.findByCursoPeriodoIdOrderByNombreAsc(3L)).thenReturn(lista);
        when(evaluaciones.findByMatriculaId(5L)).thenReturn(List.of(nota(0, 8)));
        SeguimientoCurso s = service.calcular(matricula);
        assertEquals("Alerta temprana", s.getSituacion()); assertEquals(20.0, s.getPorcentajeEvaluado()); assertEquals(8.0, s.getPromedio());
    }

    @Test void dosNotasBajasDanRiesgoDesdeElCuarentaPorCiento() {
        when(componentes.findByCursoPeriodoIdOrderByNombreAsc(3L)).thenReturn(lista);
        when(evaluaciones.findByMatriculaId(5L)).thenReturn(List.of(nota(0, 8), nota(1, 10)));
        SeguimientoCurso s = service.calcular(matricula);
        assertEquals("Riesgo académico", s.getSituacion()); assertEquals(40.0, s.getPorcentajeEvaluado()); assertEquals(9.0, s.getPromedio());
    }

    @Test void ceroEsNotaRegistradaYLasPendientesNoCuentan() {
        when(componentes.findByCursoPeriodoIdOrderByNombreAsc(3L)).thenReturn(lista);
        when(evaluaciones.findByMatriculaId(5L)).thenReturn(List.of(nota(0, 0)));
        SeguimientoCurso s = service.calcular(matricula);
        assertEquals(0.0, s.getPromedio()); assertEquals(20.0, s.getPorcentajeEvaluado()); assertEquals("Alerta temprana", s.getSituacion());
    }

    @Test void pesosDiferentesYPromedioSuficiente() {
        lista.get(0).setPeso(10.0); lista.get(1).setPeso(30.0); lista.get(2).setPeso(20.0);
        when(componentes.findByCursoPeriodoIdOrderByNombreAsc(3L)).thenReturn(lista);
        when(evaluaciones.findByMatriculaId(5L)).thenReturn(List.of(nota(0, 8), nota(1, 16)));
        SeguimientoCurso s = service.calcular(matricula);
        assertEquals(14.0, s.getPromedio()); assertEquals(40.0, s.getPorcentajeEvaluado()); assertEquals("Sin alerta por notas", s.getSituacion());
    }

    @Test void sinNotasYConfiguracionIncompletaNoGeneranRiesgo() {
        when(componentes.findByCursoPeriodoIdOrderByNombreAsc(3L)).thenReturn(lista);
        when(evaluaciones.findByMatriculaId(5L)).thenReturn(List.of());
        assertEquals("Sin información suficiente", service.calcular(matricula).getSituacion());
        lista.remove(4);
        assertEquals("Evaluaciones pendientes de configurar", service.calcular(matricula).getSituacion());
    }

    @Test void unPeriodoCerradoNoGeneraAlertaProvisional() {
        matricula.getCursoPeriodo().getPeriodo().setEstado("CERRADO");
        assertEquals("No corresponde", service.calcular(matricula).getSituacion());
        verifyNoInteractions(componentes, evaluaciones);
    }

    @Test void resultadoFinalSoloParaMatriculaCulminadaConNotaFinal() {
        HistorialCurso h = new HistorialCurso(1L, "C1", "Curso", 3, "2026-II", "Docente", "ACTIVO", null, 8.0, 1L);
        assertEquals("EN CURSO", h.getEstadoAcademico());
        HistorialCurso finalizado = new HistorialCurso(2L, "C1", "Curso", 3, "2026-I", "Docente", "CULMINADO", 14.0, 14.0, 5L);
        assertEquals("APROBADO", finalizado.getEstadoAcademico());
        HistorialCurso sinFinal = new HistorialCurso(3L, "C1", "Curso", 3, "2026-I", "Docente", "CULMINADO", null, 8.0, 1L);
        assertEquals("SIN NOTA FINAL", sinFinal.getEstadoAcademico());
    }
}
