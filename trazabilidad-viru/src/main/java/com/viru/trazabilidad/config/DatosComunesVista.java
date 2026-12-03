package com.viru.trazabilidad.config;

import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.service.MenuService;
import com.viru.trazabilidad.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Datos que necesitan todas las pantallas (usuario actual, menu segun el
 * rol y URL actual). Se agregan al modelo antes de cada controlador.
 */
@ControllerAdvice
public class DatosComunesVista {

    /** Servicios que Spring entrega por el constructor. */
    private final UsuarioService usuarioService;
    private final MenuService menuService;

    /**
     * Spring entrega los servicios (inyeccion por constructor).
     * @param usuarioService para buscar al usuario en sesion
     * @param menuService para armar el menu segun el rol
     */
    public DatosComunesVista(UsuarioService usuarioService, MenuService menuService) {
        this.usuarioService = usuarioService;
        this.menuService = menuService;
    }

    /**
     * Se ejecuta antes de cada controlador y agrega al modelo el usuario, el menu y la URL actual.
     * @param model datos que recibe la plantilla Thymeleaf
     * @param principal usuario con sesion iniciada (null si no hay sesion)
     * @param peticion peticion HTTP, de donde se lee la URL
     */
    @ModelAttribute
    public void agregarDatosComunes(Model model, Principal principal, HttpServletRequest peticion) {
        model.addAttribute("rutaActual", peticion.getRequestURI());

        // principal es null cuando nadie ha iniciado sesion (pantalla de login).
        if (principal != null) {
            Usuario usuario = usuarioService.buscarPorUsername(principal.getName());
            if (usuario != null) {
                model.addAttribute("usuarioActual", usuario);
                model.addAttribute("menu", menuService.opcionesPara(usuario.getRol()));
            }
        }
    }
}
