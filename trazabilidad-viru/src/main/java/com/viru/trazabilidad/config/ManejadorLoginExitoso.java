package com.viru.trazabilidad.config;

import com.viru.trazabilidad.model.Bitacora;
import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.service.AccionesBitacora;
import com.viru.trazabilidad.service.BitacoraService;
import com.viru.trazabilidad.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

/**
 * Se ejecuta cuando el inicio de sesion es CORRECTO (CU-01, pasos 6 a 8):
 * reinicia el contador de intentos, anota el ingreso en la bitacora y
 * lleva al usuario a su panel (el panel se elige segun su rol).
 */
@Component
public class ManejadorLoginExitoso implements AuthenticationSuccessHandler {

    /** Servicios que Spring entrega por el constructor. */
    private final UsuarioService usuarioService;
    private final BitacoraService bitacoraService;

    /**
     * Spring entrega los servicios (inyeccion por constructor).
     * @param usuarioService para reiniciar los intentos fallidos
     * @param bitacoraService para registrar el ingreso
     */
    public ManejadorLoginExitoso(UsuarioService usuarioService, BitacoraService bitacoraService) {
        this.usuarioService = usuarioService;
        this.bitacoraService = bitacoraService;
    }

    /**
     * Reinicia los intentos fallidos, registra el ingreso en la bitacora y redirige a /panel.
     * @param peticion peticion HTTP del login
     * @param respuesta respuesta HTTP (se usa para redirigir)
     * @param autenticacion datos del usuario que inicio sesion
     */
    @Override
    public void onAuthenticationSuccess(HttpServletRequest peticion, HttpServletResponse respuesta,
                                        Authentication autenticacion) throws IOException {
        // Si la clave es correcta, los intentos fallidos vuelven a cero (paso 1.4)
        usuarioService.reiniciarIntentos(autenticacion.getName());

        Usuario usuario = usuarioService.buscarPorUsername(autenticacion.getName());
        // [SECUENCIA CU-01 · 1.5] registrar(evento) → se avisa a la bitacora
        bitacoraService.registrarDeUsuario(usuario, AccionesBitacora.INICIO_SESION, "Usuario",
                usuario.getId(), "Inicio de sesión con el rol " + usuario.getRol().getEtiqueta(),
                Bitacora.EXITO);

        // [SECUENCIA CU-01 · 1.7] verificarRol(u) → se envia al usuario a /panel (PanelController)
        respuesta.sendRedirect(peticion.getContextPath() + "/panel");
    }
}
