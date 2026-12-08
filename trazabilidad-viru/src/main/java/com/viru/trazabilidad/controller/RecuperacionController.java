package com.viru.trazabilidad.controller;

import com.viru.trazabilidad.exception.ReglaNegocioException;
import com.viru.trazabilidad.service.RecuperacionService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Controlador de CU-02 Recuperar Contrasena (sin sesion iniciada).
 * Pantallas: i_recuperarContrasena (recuperar.html) e i_nuevaContrasena (nueva-contrasena.html).
 */
@Controller
@RequestMapping("/recuperar")
public class RecuperacionController {

    /** Dependencia: Spring la entrega por el constructor. */
    private final RecuperacionService recuperacionService;

    /** @param recuperacionService reglas de CU-02 */
    public RecuperacionController(RecuperacionService recuperacionService) {
        this.recuperacionService = recuperacionService;
    }

    /** 1.1 abrir: formulario que pide el correo registrado (CU-02, paso 2). */
    @GetMapping
    public String abrir() {
        // [SECUENCIA CU-01 · 2.1] abrir() → pantalla para recuperar la contraseña
        // [SECUENCIA CU-02 · 1.1] abrir() → pantalla que pide el correo
        return "recuperar";
    }

    /**
     * 2.0 enviar(correo): CU-02, pasos 3 a 5.
     * @param correo correo escrito por el usuario
     * @param model datos que se envian a la pantalla
     * @return la pantalla recuperar, con el aviso de envio o el error
     */
    @PostMapping
    public String enviar(@RequestParam(required = false) String correo, Model model) {
        try {
            // Direccion base del sitio (http://localhost:8080 o la URL del tunel) para armar el enlace.
            String urlBase = ServletUriComponentsBuilder.fromCurrentContextPath().toUriString();
            recuperacionService.validarCorreo(correo, urlBase);
            model.addAttribute("exito", "Le enviamos un enlace de recuperación a su correo. Vence en "
                    + RecuperacionService.MINUTOS_VIGENCIA + " minutos y solo puede usarse una vez.");
        } catch (ReglaNegocioException error) {
            model.addAttribute("error", error.getMessage());
            model.addAttribute("correo", correo);
        }
        return "recuperar";
    }

    /**
     * 3.0 abrirEnlace(token): CU-02, pasos 6 y 7.
     * @param token texto del enlace recibido por correo
     * @param model datos que se envian a la pantalla
     * @return el formulario de nueva contrasena, o recuperar con el error
     */
    @GetMapping("/nueva")
    public String abrirEnlace(@RequestParam(required = false) String token, Model model) {
        // [SECUENCIA CU-02 · 3.0] abrirEnlace(token) → el usuario abre el enlace que recibio por correo
        try {
            recuperacionService.validarToken(token);
            model.addAttribute("token", token);
            // [SECUENCIA CU-02 · 3.3] mostrarFormulario() → pantalla para escribir la nueva clave
            return "nueva-contrasena";
        } catch (ReglaNegocioException error) {
            model.addAttribute("error", error.getMessage());   // flujo 6.1
            return "recuperar";
        }
    }

    /**
     * 4.0 guardar(clave, confirmacion): CU-02, pasos 8 a 10.
     * @param token texto del enlace
     * @param clave nueva contrasena
     * @param confirmacion la misma contrasena repetida
     * @param model datos que se envian a la pantalla
     * @return redireccion al login, o el formulario con el error
     */
    @PostMapping("/nueva")
    public String guardar(@RequestParam(required = false) String token,
                          @RequestParam(required = false) String clave,
                          @RequestParam(required = false) String confirmacion,
                          Model model) {
        try {
            recuperacionService.validarToken(token);
        } catch (ReglaNegocioException error) {
            model.addAttribute("error", error.getMessage());   // el enlace vencio mientras escribia
            return "recuperar";
        }
        try {
            recuperacionService.actualizarContrasena(token, clave, confirmacion);
            // [SECUENCIA CU-02 · 4.7] mostrar(mensaje) → vuelve al login con «contraseña actualizada»
            return "redirect:/login?recuperada";
        } catch (ReglaNegocioException error) {
            model.addAttribute("error", error.getMessage());   // flujo 9.1
            model.addAttribute("token", token);
            return "nueva-contrasena";
        }
    }
}
