package com.academic.controller;

import com.academic.model.*;
import com.academic.service.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.*;

@Controller
public class DashboardController {
    @Autowired private EstudianteService estudiantes;
    @Autowired private DocenteService docentes;
    @Autowired private CursoService cursos;
    @Autowired private UsuarioService usuarios;
    @Autowired private MatriculaService matriculas;
    @Autowired private SeguimientoAcademicoService seguimiento;
    @Autowired private CursoPeriodoService secciones;
    @Autowired private SesionService sesiones;
    @Autowired private PeriodoAcademicoService periodos;

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        Usuario usuario = (Usuario) session.getAttribute("usuario");
        if (usuario == null) return "redirect:/login";
        model.addAttribute("paginaActual", "dashboard");
        if ("ADMIN".equals(usuario.getRol())) {
            model.addAttribute("totalEstudiantes", estudiantes.contarTotal());
            model.addAttribute("totalDocentes", docentes.contarTotal());
            model.addAttribute("totalCursos", cursos.contarTotal());
            model.addAttribute("totalUsuarios", usuarios.contarTotal());
            model.addAttribute("matriculasActivas", matriculas.contarActivas());
            var periodo = periodos.periodoActivo().orElse(null);
            model.addAttribute("periodoSeguimiento", periodo);
            model.addAttribute("alertas", periodo == null ? List.of() : seguimiento.alertasDelPeriodo(periodo.getId()));
            return "dashboard";
        }
        if ("DOCENTE".equals(usuario.getRol())) {
            List<CursoPeriodo> propias = secciones.listarDeDocente(usuario.getId());
            model.addAttribute("misSecciones", propias);
            model.addAttribute("totalSecciones", propias.size());
            model.addAttribute("totalMatriculas", matriculas.listarPorDocente(usuario.getId()).stream()
                .filter(m -> "ACTIVO".equals(m.getEstado())).count());
            model.addAttribute("periodoActual", periodos.periodoActivo().map(PeriodoAcademico::getNombre).orElse("Sin periodo activo"));
            model.addAttribute("sesionesHoy", sesiones.listarPorDocente(usuario.getId()).stream()
                    .filter(s -> java.time.LocalDate.now(java.time.ZoneId.of("America/Lima")).equals(s.getFechaSesion())).toList());
            return "dashboard-docente";
        }
        model.addAttribute("cursos", java.util.Collections.emptyList());
        Estudiante estudiante = estudiantes.buscarPorUsuario(usuario.getId()).orElse(null);
        model.addAttribute("estudiante", estudiante);
        if (estudiante != null) {
            List<Matricula> m = matriculas.buscarPorEstudiante(estudiante.getId());
            var actual = periodos.periodoActivo().orElse(null);
            model.addAttribute("periodoActual", actual == null ? "Sin periodo activo" : actual.getNombre());
            model.addAttribute("cursos", m.stream().filter(x -> !"RETIRADO".equals(x.getEstado()))
                    .sorted(java.util.Comparator.comparing((Matricula x) -> x.getCursoPeriodo().getPeriodo().getFechaInicio(), java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder()))
                    .thenComparing(x -> x.getCursoPeriodo().getCurso().getNombre())).toList());
            model.addAttribute("totalCursos", m.stream().filter(x -> "ACTIVO".equals(x.getEstado()) && actual != null && actual.getId().equals(x.getCursoPeriodo().getPeriodo().getId())).count());
            List<com.academic.dto.HistorialCurso> historia = matriculas.historialPorEstudiante(estudiante.getId());
            double suma=0; int creditos=0;
            for(var h: historia) {
                if (actual != null && actual.getNombre().equals(h.getPeriodo()) && !"RETIRADO".equals(h.getEstadoMatricula()) && h.getPromedio()!=null && h.getCreditos()!=null && h.getCreditos()>0) {
                    suma += h.getPromedio()*h.getCreditos(); creditos += h.getCreditos();
                }
            }
            model.addAttribute("promedio", creditos==0?null:suma/creditos);
        }
        return "dashboard-estudiante";
    }
}
