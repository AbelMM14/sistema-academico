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

            evaluacion.setFecha(LocalDate.now());

            evaluacionService.guardar(evaluacion);
            ra.addFlashAttribute("mensaje", "Calificación registrada correctamente.");
            return seccionFiltroId != null ? "redirect:/evaluaciones?seccionId=" + seccionFiltroId : "redirect:/evaluaciones";
        } catch (IllegalArgumentException e) {
            Formularios.rechazar(result, e);
            return vistaLista((Usuario) session.getAttribute("usuario"), model, "modalNuevo", seccionFiltroId);
        }
    }

    @PostMapping("/guardar-lote")
    public String guardarLote(@RequestParam("seccionId") Long seccionId,
                              @RequestParam("componenteId") Long componenteId,
                              @RequestParam Map<String, String> todosLosParametros,
                              HttpSession session, RedirectAttributes ra) {
        Usuario usuario = (Usuario) session.getAttribute("usuario");
        if (usuario == null) return "redirect:/login";

        var componente = componentes.buscar(componenteId);
        if (componente == null) {
            ra.addFlashAttribute("error", "Componente de evaluación no válido.");
            return "redirect:/evaluaciones?seccionId=" + seccionId;
        }

        int guardados = 0;
        int errores = 0;

        for (Map.Entry<String, String> entry : todosLosParametros.entrySet()) {
            if (entry.getKey().startsWith("nota_") && !entry.getValue().isBlank()) {
                try {
                    Long matriculaId = Long.parseLong(entry.getKey().substring(5));
                    Double nota = Double.parseDouble(entry.getValue());

                    if (nota >= 0 && nota <= 20) {
                        Matricula mat = matriculaService.buscarPorId(matriculaId).orElse(null);
                        if (mat != null && puedeGestionar(session, mat) && puedeCalificar(session, mat)) {
                            Evaluacion eval = new Evaluacion();
                            eval.setMatricula(mat);
                            eval.setComponente(componente);
                            eval.setTipoEvaluacion(componente.getNombre());
                            eval.setNota(nota);
                            eval.setFecha(LocalDate.now());

                            evaluacionService.guardar(eval);
                            guardados++;
                        }
                    } else {
                        errores++;
                    }
                } catch (IllegalArgumentException e) {
                    errores++;
                }
            }
        }

        if (guardados > 0) {
            ra.addFlashAttribute("mensaje", "Se registraron y actualizaron " + guardados + " calificaciones correctamente.");
        }
        if (errores > 0) {
            ra.addFlashAttribute("error", "No se pudieron procesar " + errores + " notas por formato o límites no válidos.");
        }
        if (guardados == 0 && errores == 0) {
            ra.addFlashAttribute("aviso", "No se ingresó ninguna calificación para procesar.");
        }

        return "redirect:/evaluaciones?seccionId=" + seccionId;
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
                             HttpSession session, Model model, RedirectAttributes ra) {
        if (result.hasErrors()) {
            return vistaLista((Usuario) session.getAttribute("usuario"), model, "modalEditar", null);
        }
        try {
            Evaluacion evaluacion = evaluacionService.buscarPorId(form.getId()).orElseThrow();
            if (!puedeGestionar(session, evaluacion.getMatricula())) {
                ra.addFlashAttribute("error", SIN_PERMISO);
                return "redirect:/evaluaciones";
            }
            if (!puedeCalificar(session, evaluacion.getMatricula())) {
                ra.addFlashAttribute("error", SOLO_ACTIVAS);
                return "redirect:/evaluaciones";
            }
            evaluacion.setTipoEvaluacion(evaluacion.getComponente() != null ? evaluacion.getComponente().getNombre() : form.getTipoEvaluacion());
            evaluacion.setNota(form.getNota());
            evaluacion.setFecha(LocalDate.now());
            evaluacionService.guardar(evaluacion);
            ra.addFlashAttribute("mensaje", "Calificación actualizada correctamente.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/evaluaciones";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        Evaluacion evaluacion = evaluacionService.buscarPorId(id).orElse(null);
        if (evaluacion != null && !puedeGestionar(session, evaluacion.getMatricula())) {
            ra.addFlashAttribute("error", SIN_PERMISO);
            return "redirect:/evaluaciones";
        }
        if (evaluacion != null && !puedeCalificar(session, evaluacion.getMatricula())) {
            ra.addFlashAttribute("error", SOLO_ACTIVAS);
            return "redirect:/evaluaciones";
        }
        evaluacionService.eliminar(id);
        ra.addFlashAttribute("mensaje", "Calificación eliminada correctamente.");
        return "redirect:/evaluaciones";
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