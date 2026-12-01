package com.academic.controller;

import com.academic.model.ComponenteEvaluacion;
import com.academic.model.CursoPeriodo;
import com.academic.model.Evaluacion;
import com.academic.model.Matricula;
import com.academic.model.Usuario;
import com.academic.service.*;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/evaluaciones")
public class EvaluacionController {

    private static final String SIN_PERMISO = "Solo puedes gestionar calificaciones de tus propios cursos.";
    private static final String SOLO_ACTIVAS =
            "Solo se pueden registrar o cambiar notas de matrículas activas. Pide al administrador cualquier corrección.";

    @Autowired
    private EvaluacionService evaluacionService;

    @Autowired
    private ComponenteEvaluacionService componentes;

    @Autowired
    private MatriculaService matriculaService;

    @Autowired
    private CursoPeriodoService cursoPeriodoService;

    @Autowired
    private DocenteService docenteService;

    @GetMapping
    public String listar(@RequestParam(name = "seccionId", required = false) Long seccionId,
                         HttpSession session, Model model) {
        Usuario usuario = (Usuario) session.getAttribute("usuario");
        if (usuario == null) {
            return "redirect:/login";
        }
        if (esDocente(usuario)) {
            return seccionId == null
                    ? vistaCursosDocente(usuario, model)
                    : vistaSeccionDocente(usuario, seccionId, model);
        }
        return vistaLista(usuario, model, null, seccionId);
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute Evaluacion evaluacion, BindingResult result,
                          @RequestParam(name = "seccionFiltroId", required = false) Long seccionFiltroId,
                          HttpSession session, Model model, RedirectAttributes ra) {
        Long matriculaId = evaluacion.getMatricula() != null ? evaluacion.getMatricula().getId() : null;
        if (matriculaId == null) {
            result.rejectValue("matricula.id", "NotNull", "Selecciona una matrícula");
        }
        if (result.hasErrors()) {
            return vistaLista((Usuario) session.getAttribute("usuario"), model, "modalNuevo", seccionFiltroId);
        }

        Matricula matricula = matriculaService.buscarPorId(matriculaId).orElse(null);
        if (matricula == null) {
            result.rejectValue("matricula.id", "NoExiste", "La matrícula seleccionada no existe.");
            return vistaLista((Usuario) session.getAttribute("usuario"), model, "modalNuevo", seccionFiltroId);
        }
        if (!puedeGestionar(session, matricula)) {
            ra.addFlashAttribute("error", SIN_PERMISO);
            return "redirect:/evaluaciones";
        }
        if (!puedeCalificar(session, matricula)) {
            result.rejectValue("matricula.id", "NoActiva", SOLO_ACTIVAS);
            return vistaLista((Usuario) session.getAttribute("usuario"), model, "modalNuevo", seccionFiltroId);
        }
        try {
            evaluacion.setId(null);
            evaluacion.setMatricula(matricula);

            if (evaluacion.getComponente() != null && evaluacion.getComponente().getId() != null) {
                var componente = componentes.buscar(evaluacion.getComponente().getId());
                if (!componente.getCursoPeriodo().getId().equals(matricula.getCursoPeriodo().getId())) {
                    result.rejectValue("componente.id", "NoCorresponde", "La evaluación no pertenece a esta sección.");
                    return vistaLista((Usuario) session.getAttribute("usuario"), model, "modalNuevo", seccionFiltroId);
                }
                evaluacion.setComponente(componente);
                evaluacion.setTipoEvaluacion(componente.getNombre());
            }

            // Corrección del profesor: la fecha siempre la captura el sistema en el instante del registro
            evaluacion.setFecha(LocalDate.now());

            evaluacionService.guardar(evaluacion);
            ra.addFlashAttribute("mensaje", "Calificación registrada correctamente.");
            return seccionFiltroId != null ? "redirect:/evaluaciones?seccionId=" + seccionFiltroId : "redirect:/evaluaciones";
        } catch (IllegalArgumentException e) {
            Formularios.rechazar(result, e);
            return vistaLista((Usuario) session.getAttribute("usuario"), model, "modalNuevo", seccionFiltroId);
        }
    }

    /**
     * Guarda las notas de todos los alumnos de una sección para una evaluación (componente).
     * Si el alumno ya tenía nota en esa evaluación, se actualiza en vez de duplicarse.
     */
    @PostMapping("/guardar-lote")
    public String guardarLote(@RequestParam("seccionId") Long seccionId,
                              @RequestParam("componenteId") Long componenteId,
                              @RequestParam Map<String, String> todosLosParametros,
                              HttpSession session, RedirectAttributes ra) {
        Usuario usuario = (Usuario) session.getAttribute("usuario");
        if (usuario == null) return "redirect:/login";
        String volver = "redirect:/evaluaciones?seccionId=" + seccionId;

        CursoPeriodo seccion = cursoPeriodoService.buscarPorId(seccionId).orElse(null);
        if (seccion == null || (esDocente(usuario) && !cursoPeriodoService.dictaSeccion(usuario.getId(), seccion))) {
            ra.addFlashAttribute("error", SIN_PERMISO);
            return "redirect:/evaluaciones";
        }

        ComponenteEvaluacion componente;
        try {
            componente = componentes.buscar(componenteId);
        } catch (RuntimeException e) {
            componente = null;
        }
        if (componente == null || componente.getCursoPeriodo() == null
                || !seccionId.equals(componente.getCursoPeriodo().getId())) {
            ra.addFlashAttribute("error", "La evaluación elegida no pertenece a esta sección.");
            return volver;
        }

        int nuevas = 0, actualizadas = 0, invalidas = 0;
        for (Map.Entry<String, String> entry : todosLosParametros.entrySet()) {
            if (!entry.getKey().startsWith("nota_") || entry.getValue().isBlank()) continue;
            try {
                Long matriculaId = Long.parseLong(entry.getKey().substring(5));
                Double nota = Double.parseDouble(entry.getValue().trim().replace(',', '.'));
                Matricula mat = matriculaService.buscarPorId(matriculaId).orElse(null);
                if (nota < 0 || nota > 20 || mat == null
                        || !seccionId.equals(mat.getCursoPeriodo().getId())
                        || !puedeGestionar(session, mat) || !puedeCalificar(session, mat)) {
                    invalidas++;
                    continue;
                }
                final Long compId = componente.getId();
                Evaluacion eval = evaluacionService.buscarPorMatricula(matriculaId).stream()
                        .filter(e -> e.getComponente() != null && compId.equals(e.getComponente().getId()))
                        .findFirst().orElse(null);
                if (eval == null) {
                    eval = new Evaluacion();
                    eval.setMatricula(mat);
                    eval.setComponente(componente);
                    nuevas++;
                } else {
                    actualizadas++;
                }
                eval.setTipoEvaluacion(componente.getNombre());
                eval.setNota(nota);
                eval.setFecha(LocalDate.now()); // la fecha siempre la pone el sistema
                evaluacionService.guardar(eval);
            } catch (NumberFormatException e) {
                invalidas++;
            }
        }

        int total = nuevas + actualizadas;
        if (total == 0) {
            ra.addFlashAttribute("error", "No se guardó ninguna nota. Escribe al menos una nota entre 0 y 20.");
        } else {
            String msg = "Notas de «" + componente.getNombre() + "» guardadas: " + total
                    + " (" + nuevas + " nuevas, " + actualizadas + " actualizadas).";
            if (invalidas > 0) msg += " Se ignoraron " + invalidas + " valores no válidos.";
            ra.addFlashAttribute("mensaje", msg);
        }
        return volver;
    }

    @GetMapping("/editar/{id}")
    @ResponseBody
    public Evaluacion obtenerParaEditar(@PathVariable Long id, HttpSession session) {
        return evaluacionService.buscarPorId(id)
                .filter(e -> puedeGestionar(session, e.getMatricula()))
                .orElse(null);
    }

    @PostMapping("/actualizar")
    public String actualizar(@Valid @ModelAttribute("evaluacionEditar") Evaluacion form, BindingResult result,
                             @RequestParam(name = "seccionId", required = false) Long seccionId,
                             HttpSession session, Model model, RedirectAttributes ra) {
        if (result.hasErrors()) {
            if (seccionId != null) {
                ra.addFlashAttribute("error", "La nota debe estar entre 0 y 20.");
                return volverA(seccionId);
            }
            return vistaLista((Usuario) session.getAttribute("usuario"), model, "modalEditar", null);
        }
        try {
            Evaluacion evaluacion = evaluacionService.buscarPorId(form.getId()).orElseThrow();
            if (!puedeGestionar(session, evaluacion.getMatricula())) {
                ra.addFlashAttribute("error", SIN_PERMISO);
                return volverA(seccionId);
            }
            if (!puedeCalificar(session, evaluacion.getMatricula())) {
                ra.addFlashAttribute("error", SOLO_ACTIVAS);
                return volverA(seccionId);
            }
            evaluacion.setTipoEvaluacion(evaluacion.getComponente() != null ? evaluacion.getComponente().getNombre() : form.getTipoEvaluacion());
            evaluacion.setNota(form.getNota());
            evaluacion.setFecha(LocalDate.now()); // Actualiza con la fecha del cambio
            evaluacionService.guardar(evaluacion);
            ra.addFlashAttribute("mensaje", "Calificación actualizada correctamente.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return volverA(seccionId);
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id,
                           @RequestParam(name = "seccionId", required = false) Long seccionId,
                           HttpSession session, RedirectAttributes ra) {
        Evaluacion evaluacion = evaluacionService.buscarPorId(id).orElse(null);
        if (evaluacion != null && !puedeGestionar(session, evaluacion.getMatricula())) {
            ra.addFlashAttribute("error", SIN_PERMISO);
            return volverA(seccionId);
        }
        if (evaluacion != null && !puedeCalificar(session, evaluacion.getMatricula())) {
            ra.addFlashAttribute("error", SOLO_ACTIVAS);
            return volverA(seccionId);
        }
        evaluacionService.eliminar(id);
        ra.addFlashAttribute("mensaje", "Calificación eliminada correctamente.");
        return volverA(seccionId);
    }

    private String volverA(Long seccionId) {
        return seccionId != null ? "redirect:/evaluaciones?seccionId=" + seccionId : "redirect:/evaluaciones";
    }

    /** Pantalla 1 del docente: un recuadro por cada curso-sección que dicta (cada sección es independiente). */
    private String vistaCursosDocente(Usuario usuario, Model model) {
        List<CursoPeriodo> secciones = cursoPeriodoService.listarDeDocente(usuario.getId());
        Map<Long, Integer> alumnos = new java.util.HashMap<>();
        for (CursoPeriodo cp : secciones) {
            alumnos.put(cp.getId(), matriculaService.listarActivasPorCursoPeriodo(cp.getId()).size());
        }
        if (docenteService.buscarPorUsuario(usuario.getId()).isEmpty()) {
            model.addAttribute("aviso", "Tu usuario no está vinculado a ningún docente. "
                    + "Pide al administrador que registre un docente con tu mismo correo.");
        }
        model.addAttribute("secciones", secciones);
        model.addAttribute("alumnosPorSeccion", alumnos);
        model.addAttribute("paginaActual", "evaluaciones");
        return "evaluaciones/docente-cursos";
    }

    /** Pantalla 2 del docente: calificaciones de UNA sección, con el botón "Registrar notas". */
    private String vistaSeccionDocente(Usuario usuario, Long seccionId, Model model) {
        CursoPeriodo seccion = cursoPeriodoService.buscarPorId(seccionId).orElse(null);
        if (seccion == null || !cursoPeriodoService.dictaSeccion(usuario.getId(), seccion)) {
            return "redirect:/evaluaciones";
        }
        List<Matricula> alumnos = matriculaService.listarActivasPorCursoPeriodo(seccionId);
        List<Evaluacion> evaluaciones = evaluacionService.listarPorDocente(usuario.getId()).stream()
                .filter(e -> e.getMatricula() != null && e.getMatricula().getCursoPeriodo() != null
                        && seccionId.equals(e.getMatricula().getCursoPeriodo().getId()))
                .toList();

        // notas ya registradas: "componenteId-matriculaId" -> nota (para precargarlas en el modal)
        Map<String, Double> notasPrevias = new java.util.HashMap<>();
        for (Evaluacion e : evaluaciones) {
            if (e.getComponente() != null && e.getMatricula() != null && e.getNota() != null) {
                notasPrevias.put(e.getComponente().getId() + "-" + e.getMatricula().getId(), e.getNota());
            }
        }

        model.addAttribute("seccion", seccion);
        model.addAttribute("alumnos", alumnos);
        model.addAttribute("evaluaciones", evaluaciones);
        model.addAttribute("componentes", componentes.listar(seccionId));
        model.addAttribute("notasPrevias", notasPrevias);
        model.addAttribute("periodoCerrado", seccion.getPeriodo() != null && seccion.getPeriodo().isCerrado());
        model.addAttribute("evaluacionEditar", new Evaluacion());
        model.addAttribute("paginaActual", "evaluaciones");
        return "evaluaciones/docente-seccion";
    }

    private String vistaLista(Usuario usuario, Model model, String abrirModal, Long seccionId) {
        List<CursoPeriodo> secciones = esDocente(usuario)
                ? cursoPeriodoService.listarDeDocente(usuario.getId())
                : cursoPeriodoService.listarTodos();
        model.addAttribute("seccionesDisponibles", secciones);
        model.addAttribute("seccionSeleccionada", seccionId);

        List<Evaluacion> evaluaciones;
        List<Matricula> matriculas;
        List<ComponenteEvaluacion> componentesDisponibles;

        if (esDocente(usuario)) {
            evaluaciones = evaluacionService.listarPorDocente(usuario.getId());
            matriculas = matriculaService.listarPorDocente(usuario.getId()).stream()
                    .filter(m -> "ACTIVO".equals(m.getEstado())).toList();
            if (docenteService.buscarPorUsuario(usuario.getId()).isEmpty()) {
                model.addAttribute("aviso", "Tu usuario no está vinculado a ningún docente. "
                        + "Pide al administrador que registre un docente con tu mismo correo.");
            }
        } else {
            evaluaciones = evaluacionService.listarTodos();
            matriculas = matriculaService.listarTodos().stream()
                    .filter(m -> "ACTIVO".equals(m.getEstado())).toList();
        }

        componentesDisponibles = componentes.todos();

        // Filtro estricto por sección solicitada por el docente
        if (seccionId != null) {
            evaluaciones = evaluaciones.stream()
                    .filter(e -> e.getMatricula() != null && e.getMatricula().getCursoPeriodo() != null
                            && seccionId.equals(e.getMatricula().getCursoPeriodo().getId()))
                    .toList();
            matriculas = matriculas.stream()
                    .filter(m -> m.getCursoPeriodo() != null && seccionId.equals(m.getCursoPeriodo().getId()))
                    .toList();
            componentesDisponibles = componentesDisponibles.stream()
                    .filter(c -> c.getCursoPeriodo() != null && seccionId.equals(c.getCursoPeriodo().getId()))
                    .toList();
        }

        model.addAttribute("evaluaciones", evaluaciones);
        model.addAttribute("matriculas", matriculas);
        model.addAttribute("componentesDisponibles", componentesDisponibles);

        if (!model.containsAttribute("evaluacion")) {
            Evaluacion nueva = new Evaluacion();
            nueva.setMatricula(new Matricula());
            nueva.setComponente(new ComponenteEvaluacion());
            model.addAttribute("evaluacion", nueva);
        }
        if (!model.containsAttribute("evaluacionEditar")) {
            model.addAttribute("evaluacionEditar", new Evaluacion());
        }
        model.addAttribute("abrirModal", abrirModal);
        model.addAttribute("paginaActual", "evaluaciones");
        return "evaluaciones/lista";
    }

    private boolean esDocente(Usuario usuario) {
        return "DOCENTE".equalsIgnoreCase(usuario.getRol());
    }

    private boolean puedeCalificar(HttpSession session, Matricula matricula) {
        Usuario usuario = (Usuario) session.getAttribute("usuario");
        if (usuario == null) return false;
        return !esDocente(usuario) || ("ACTIVO".equals(matricula.getEstado()) && !matricula.getCursoPeriodo().getPeriodo().isCerrado());
    }

    private boolean puedeGestionar(HttpSession session, Matricula matricula) {
        Usuario usuario = (Usuario) session.getAttribute("usuario");
        if (usuario == null) return false;
        if (!esDocente(usuario)) return true;
        return cursoPeriodoService.dictaSeccion(usuario.getId(), matricula.getCursoPeriodo());
    }
}