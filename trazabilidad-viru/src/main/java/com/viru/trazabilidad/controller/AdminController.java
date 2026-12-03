package com.viru.trazabilidad.controller;

import com.viru.trazabilidad.exception.ReglaNegocioException;
import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.model.enums.Rol;
import com.viru.trazabilidad.service.BitacoraService;
import com.viru.trazabilidad.service.UsuarioService;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controlador del Administrador: gestionar usuarios y roles (RF-14) y
 * consultar la bitacora (RF-15). URL /admin.
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    /** Dependencias: Spring las entrega por el constructor. */
    private final UsuarioService usuarioService;
    private final BitacoraService bitacoraService;

    /**
     * @param usuarioService reglas de usuarios y roles
     * @param bitacoraService consulta de la bitacora
     */
    public AdminController(UsuarioService usuarioService, BitacoraService bitacoraService) {
        this.usuarioService = usuarioService;
        this.bitacoraService = bitacoraService;
    }

    // ---------------------------------------------------------------
    // Usuarios y roles (RF-14)
    // ---------------------------------------------------------------

    /**
     * GET /admin/usuarios: lista de usuarios (RF-14).
     * @param model datos que se envian a la pantalla
     * @return la pantalla admin/usuarios
     */
    @GetMapping("/usuarios")
    public String usuarios(Model model) {
        model.addAttribute("usuarios", usuarioService.listar());
        return "admin/usuarios";
    }

    /**
     * GET /admin/usuarios/nuevo: formulario para crear un usuario.
     * @param model datos que se envian a la pantalla (lista de roles)
     * @return la pantalla admin/usuario-nuevo
     */
    @GetMapping("/usuarios/nuevo")
    public String nuevoUsuario(Model model) {
        model.addAttribute("roles", Rol.values());
        return "admin/usuario-nuevo";
    }

    /**
     * POST /admin/usuarios: crea el usuario con su rol y contrasena inicial.
     * @param username nombre de usuario
     * @param email correo
     * @param nombres nombres
     * @param apellidos apellidos
     * @param rol rol asignado
     * @param contrasena contrasena inicial (debe cumplir la politica)
     * @param model datos para volver a mostrar el formulario si hay error
     * @param mensajes mensaje de confirmacion para la siguiente pantalla
     * @return redireccion a la lista, o el mismo formulario con el error
     */
    @PostMapping("/usuarios")
    public String crearUsuario(@RequestParam(required = false) String username,
                               @RequestParam(required = false) String email,
                               @RequestParam(required = false) String nombres,
                               @RequestParam(required = false) String apellidos,
                               @RequestParam(required = false) Rol rol,
                               @RequestParam(required = false) String contrasena,
                               Model model, RedirectAttributes mensajes) {
        try {
            Usuario usuario = usuarioService.crearUsuario(username, email, nombres, apellidos, rol, contrasena);
            mensajes.addFlashAttribute("exito", "Usuario " + usuario.getUsername() + " creado con el rol "
                    + usuario.getRol().getEtiqueta() + ".");
            return "redirect:/admin/usuarios";
        } catch (ReglaNegocioException error) {
            model.addAttribute("error", error.getMessage());
            model.addAttribute("roles", Rol.values());
            return "admin/usuario-nuevo";
        }
    }

    /**
     * GET /admin/usuarios/{id}/editar: formulario de edicion.
     * @param id identificador del usuario
     * @param model datos que se envian a la pantalla
     * @return la pantalla admin/usuario-editar
     */
    @GetMapping("/usuarios/{id}/editar")
    public String editarUsuario(@PathVariable Long id, Model model) {
        model.addAttribute("usuario", usuarioService.obtener(id));
        model.addAttribute("roles", Rol.values());
        return "admin/usuario-editar";
    }

    /**
     * POST /admin/usuarios/{id}: guarda los cambios del usuario.
     * @param id identificador del usuario
     * @param email correo
     * @param nombres nombres
     * @param apellidos apellidos
     * @param rol rol asignado
     * @param mensajes mensaje de confirmacion o error
     * @return redireccion a la lista, o de vuelta al formulario si hay error
     */
    @PostMapping("/usuarios/{id}")
    public String actualizarUsuario(@PathVariable Long id,
                                    @RequestParam(required = false) String email,
                                    @RequestParam(required = false) String nombres,
                                    @RequestParam(required = false) String apellidos,
                                    @RequestParam(required = false) Rol rol,
                                    RedirectAttributes mensajes) {
        try {
            Usuario usuario = usuarioService.actualizarUsuario(id, email, nombres, apellidos, rol);
            mensajes.addFlashAttribute("exito", "Datos de " + usuario.getUsername() + " actualizados.");
            return "redirect:/admin/usuarios";
        } catch (ReglaNegocioException error) {
            mensajes.addFlashAttribute("error", error.getMessage());
            return "redirect:/admin/usuarios/" + id + "/editar";
        }
    }

    /**
     * Activa o desactiva una cuenta.
     * @param id identificador del usuario
     * @param activo true para activar, false para desactivar
     * @param mensajes mensaje de confirmacion o error
     * @return redireccion a la lista de usuarios
     */
    @PostMapping("/usuarios/{id}/estado")
    public String cambiarEstado(@PathVariable Long id, @RequestParam boolean activo, RedirectAttributes mensajes) {
        try {
            usuarioService.cambiarEstado(id, activo);
            mensajes.addFlashAttribute("exito", activo ? "Cuenta activada." : "Cuenta desactivada.");
        } catch (ReglaNegocioException error) {
            mensajes.addFlashAttribute("error", error.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    /**
     * Quita el bloqueo por intentos fallidos (CU-01, flujo 5.2).
     * @param id identificador del usuario
     * @param mensajes mensaje de confirmacion o error
     * @return redireccion a la lista de usuarios
     */
    @PostMapping("/usuarios/{id}/desbloquear")
    public String desbloquear(@PathVariable Long id, RedirectAttributes mensajes) {
        usuarioService.desbloquear(id);
        mensajes.addFlashAttribute("exito", "Cuenta desbloqueada.");
        return "redirect:/admin/usuarios";
    }

    /**
     * El Administrador asigna una nueva contrasena.
     * @param id identificador del usuario
     * @param contrasena nueva contrasena (debe cumplir la politica)
     * @param mensajes mensaje de confirmacion o error
     * @return redireccion a la lista o al formulario de edicion
     */
    @PostMapping("/usuarios/{id}/contrasena")
    public String cambiarContrasena(@PathVariable Long id,
                                    @RequestParam(required = false) String contrasena,
                                    RedirectAttributes mensajes) {
        try {
            usuarioService.cambiarContrasena(id, contrasena);
            mensajes.addFlashAttribute("exito", "Contraseña restablecida.");
            return "redirect:/admin/usuarios";
        } catch (ReglaNegocioException error) {
            mensajes.addFlashAttribute("error", error.getMessage());
            return "redirect:/admin/usuarios/" + id + "/editar";
        }
    }

    // ---------------------------------------------------------------
    // Bitacora (RF-15) - solo lectura
    // ---------------------------------------------------------------

    /**
     * GET /admin/bitacora: consulta de la bitacora con filtros (RF-15).
     * @param desde fecha inicial (opcional)
     * @param hasta fecha final (opcional)
     * @param accion accion a filtrar (opcional)
     * @param usuario nombre de usuario a filtrar (opcional)
     * @param model datos que se envian a la pantalla
     * @return la pantalla admin/bitacora
     */
    @GetMapping("/bitacora")
    public String bitacora(@RequestParam(required = false)
                           @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                           @RequestParam(required = false)
                           @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                           @RequestParam(required = false) String accion,
                           @RequestParam(required = false) String usuario,
                           Model model) {
        // Si no se indican fechas, se muestran los ultimos 7 dias.
        if (hasta == null) {
            hasta = LocalDate.now();
        }
        if (desde == null) {
            desde = hasta.minusDays(6);
        }
        model.addAttribute("registros", bitacoraService.listar(desde, hasta, accion, usuario));
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("accion", accion);
        model.addAttribute("usuarioFiltro", usuario);
        return "admin/bitacora";
    }
}
