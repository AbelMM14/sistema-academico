package com.academic.controller;

import com.academic.model.*;
import com.academic.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;

import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FiltroCalificacionesTest {
    @Mock private EvaluacionService evaluaciones;
    @Mock private ComponenteEvaluacionService componentes;
    @Mock private MatriculaService matriculas;
    @Mock private CursoPeriodoService secciones;
    @Mock private DocenteService docentes;
    @InjectMocks private EvaluacionController controlador;

    private CursoPeriodo seccion;
    private MockHttpSession sesion;

    @BeforeEach
    void preparar() {
        Usuario usuario = new Usuario();
        usuario.setId(10L);
        usuario.setRol("DOCENTE");
        sesion = new MockHttpSession();
        sesion.setAttribute("usuario", usuario);
        seccion = new CursoPeriodo();
        seccion.setId(1L);
        seccion.setPeriodo(new PeriodoAcademico());
    }

    private Evaluacion nota(String tipo, CursoPeriodo cp) {
        Matricula m = new Matricula();
        m.setCursoPeriodo(cp);
        Evaluacion e = new Evaluacion();
        e.setMatricula(m);
        e.setTipoEvaluacion(tipo);
        e.setNota(15.0);
        return e;
    }

    @Test
    void filtraElTipoSoloDentroDeLaSeccionYConservaLosTiposDisponibles() {
        CursoPeriodo otra = new CursoPeriodo(); otra.setId(2L);
        Evaluacion practica = nota("Práctica", seccion);
        Evaluacion examen = nota("Examen", seccion);
        when(secciones.buscarPorId(1L)).thenReturn(Optional.of(seccion));
        when(secciones.dictaSeccion(10L, seccion)).thenReturn(true);
        when(evaluaciones.listarPorDocente(10L)).thenReturn(List.of(practica, examen, nota("Práctica", otra)));
        Model model = new ExtendedModelMap();
        String vista = controlador.listar(1L, "Práctica", sesion, model);
        assertEquals("evaluaciones/docente-seccion", vista);
        assertEquals(List.of(practica), model.getAttribute("evaluaciones"));
        assertEquals(List.of("Examen", "Práctica"), model.getAttribute("tiposEvaluacion"));
    }

    @Test
    void docenteNoPuedeFiltrarUnaSeccionAjena() {
        when(secciones.buscarPorId(1L)).thenReturn(Optional.of(seccion));
        when(secciones.dictaSeccion(10L, seccion)).thenReturn(false);
        assertEquals("redirect:/evaluaciones", controlador.listar(1L, "Examen", sesion, new ExtendedModelMap()));
        verify(evaluaciones, never()).listarPorDocente(anyLong());
    }
}
