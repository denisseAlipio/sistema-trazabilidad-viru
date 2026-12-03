package com.viru.trazabilidad.exception;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Manejador global: si un error de negocio no se captura en el controlador,
 * vuelve al panel y muestra el mensaje en lugar de un error tecnico.
 */
@ControllerAdvice
public class ManejadorDeErrores {

    /**
     * Recibe el error de negocio, guarda su mensaje y vuelve al panel.
     * @param error la excepcion lanzada por el servicio
     * @param mensajes permite enviar el mensaje a la pantalla siguiente
     * @return redireccion a /panel
     */
    @ExceptionHandler(ReglaNegocioException.class)
    public String manejarReglaDeNegocio(ReglaNegocioException error, RedirectAttributes mensajes) {
        mensajes.addFlashAttribute("error", error.getMessage());
        return "redirect:/panel";
    }
}
