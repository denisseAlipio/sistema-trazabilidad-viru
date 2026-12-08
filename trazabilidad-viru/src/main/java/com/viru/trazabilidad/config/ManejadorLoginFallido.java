package com.viru.trazabilidad.config;

import com.viru.trazabilidad.model.Bitacora;
import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.service.AccionesBitacora;
import com.viru.trazabilidad.service.BitacoraService;
import com.viru.trazabilidad.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

/**
 * Se ejecuta cuando el inicio de sesion falla (CU-01, flujos 5.1 y 5.2):
 * suma un intento, bloquea al tercero y lo anota en la bitacora.
 */
@Component
public class ManejadorLoginFallido implements AuthenticationFailureHandler {

    /** Servicios que Spring entrega por el constructor. */
    private final UsuarioService usuarioService;
    private final BitacoraService bitacoraService;

    /**
     * Spring entrega los servicios (inyeccion por constructor).
     * @param usuarioService para contar intentos y bloquear
     * @param bitacoraService para registrar el intento fallido
     */
    public ManejadorLoginFallido(UsuarioService usuarioService, BitacoraService bitacoraService) {
        this.usuarioService = usuarioService;
        this.bitacoraService = bitacoraService;
    }

    /**
     * Suma un intento fallido (o informa el bloqueo), lo registra en la bitacora
     * y vuelve al login con el mensaje correspondiente.
     * @param peticion peticion HTTP del login (trae el usuario escrito)
     * @param respuesta respuesta HTTP (se usa para redirigir)
     * @param error motivo del fallo que entrega Spring Security
     */
    @Override
    public void onAuthenticationFailure(HttpServletRequest peticion, HttpServletResponse respuesta,
                                        AuthenticationException error) throws IOException {
        String username = peticion.getParameter("username");
        if (username == null) {
            username = "";
        }
        if (username.length() > 50) {
            username = username.substring(0, 50);
        }
        Usuario usuario = usuarioService.buscarPorUsername(username);
        Long idUsuario = (usuario == null) ? null : usuario.getId();
        String destino = "/login?error";

        if (error instanceof LockedException) {
            // Flujo 5.2: la cuenta ya estaba bloqueada.
            bitacoraService.registrarDeUsuario(usuario, AccionesBitacora.INICIO_SESION_FALLIDO, "Usuario",
                    idUsuario, "Intento de ingreso con la cuenta bloqueada: " + username, Bitacora.FALLO);
            destino = "/login?bloqueado";

        } else if (error instanceof BadCredentialsException) {
            // Flujo 5.1: usuario o contrasena incorrectos.
            // [SECUENCIA CU-01 · 1.4] actualizarIntentos() → si la clave es incorrecta, suma un intento (al 3.º se bloquea)
            boolean quedoBloqueado = usuarioService.registrarIntentoFallido(username);
            bitacoraService.registrarDeUsuario(usuario, AccionesBitacora.INICIO_SESION_FALLIDO, "Usuario",
                    idUsuario, "Credenciales inválidas para el usuario: " + username, Bitacora.FALLO);
            if (quedoBloqueado) {
                bitacoraService.registrarDeUsuario(usuario, AccionesBitacora.CUENTA_BLOQUEADA, "Usuario",
                        idUsuario, "Cuenta " + username + " bloqueada por " + Usuario.MINUTOS_BLOQUEO
                                + " minutos tras " + Usuario.MAX_INTENTOS + " intentos fallidos",
                        Bitacora.FALLO);
                destino = "/login?bloqueado";
            }

        } else {
            // Otros casos (por ejemplo, cuenta desactivada por el Administrador).
            bitacoraService.registrarDeUsuario(usuario, AccionesBitacora.INICIO_SESION_FALLIDO, "Usuario",
                    idUsuario, "Ingreso rechazado para el usuario: " + username, Bitacora.FALLO);
        }

        respuesta.sendRedirect(peticion.getContextPath() + destino);
    }
}
