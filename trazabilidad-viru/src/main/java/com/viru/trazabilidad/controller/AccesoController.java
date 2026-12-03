package com.viru.trazabilidad.controller;

import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controlador de la pantalla de inicio de sesion (CU-01, paso 1). El usuario
 * y la contrasena los valida Spring Security (ver SeguridadConfig).
 */
@Controller
public class AccesoController {

    /** La raiz del sitio lleva al panel (y si no hay sesion, Spring manda al login). */
    @GetMapping("/")
    public String inicio() {
        return "redirect:/panel";
    }

    /**
     * GET /login: muestra la pantalla de inicio de sesion (CU-01, paso 1).
     * Si ya hay una sesion iniciada, lleva directo al panel.
     * @param principal usuario con sesion iniciada (null si no hay sesion)
     * @return la pantalla login, o redireccion a /panel
     */
    @GetMapping("/login")
    public String mostrarLogin(Principal principal) {
        // Si ya hay sesion iniciada, no tiene sentido volver a mostrar el login.
        if (principal != null) {
            return "redirect:/panel";
        }
        return "login";
    }

    /** Pagina que se muestra cuando un rol intenta entrar a un modulo que no le corresponde. */
    @GetMapping("/acceso-denegado")
    public String accesoDenegado() {
        return "acceso-denegado";
    }
}
