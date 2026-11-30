package com.academic.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    @GetMapping("/")
    public String root() {
        return "redirect:/dashboard";
    }

    @GetMapping("/login")
    public String mostrarLogin(@RequestParam(required = false) String error,
                               @RequestParam(required = false) String logout,
                               @RequestParam(required = false) String expirada,
                               HttpSession session, Model model) {
        // Si ya está autenticado en sesión, redirigir directo al panel
        if (session != null && session.getAttribute("usuario") != null) {
            return "redirect:/dashboard";
        }

        if (error != null) {
            model.addAttribute("error", "Correo o contraseña incorrectos.");
        }
        if (logout != null) {
            model.addAttribute("mensaje", "Has cerrado sesión correctamente.");
        }
        if (expirada != null) {
            model.addAttribute("error", "Tu sesión expiró. Ingresa nuevamente.");
        }

        return "login";
    }
}