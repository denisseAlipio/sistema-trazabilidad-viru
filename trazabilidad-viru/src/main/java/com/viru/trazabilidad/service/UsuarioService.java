package com.viru.trazabilidad.service;

import com.viru.trazabilidad.exception.ReglaNegocioException;
import com.viru.trazabilidad.model.Bitacora;
import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.model.enums.Rol;
import com.viru.trazabilidad.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Servicio de usuarios: alta y edicion de usuarios y roles (RF-14),
 * intentos de inicio de sesion (CU-01) y politica de contrasenas.
 */
@Service
public class UsuarioService {

    /** Dependencias: Spring las entrega por el constructor. */
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final BitacoraService bitacoraService;

    /**
     * @param usuarioRepository acceso a la tabla USUARIO
     * @param passwordEncoder BCrypt, para guardar solo el hash
     * @param bitacoraService para registrar cada operacion
     */
    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder,
                          BitacoraService bitacoraService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.bitacoraService = bitacoraService;
    }

    // ---------------------------------------------------------------
    // Consultas
    // ---------------------------------------------------------------

    /**
     * Todos los usuarios ordenados por nombre de usuario.
     * @return lista de usuarios
     */
    public List<Usuario> listar() {
        return usuarioRepository.findAllByOrderByUsernameAsc();
    }

    /**
     * Devuelve el usuario o null si no existe.
     * @param username nombre de usuario
     * @return el usuario o null
     */
    public Usuario buscarPorUsername(String username) {
        if (username == null) {
            return null;
        }
        return usuarioRepository.findByUsername(normalizar(username)).orElse(null);
    }

    /**
     * Busca un usuario por su id.
     * @param id identificador del usuario
     * @return el usuario
     * @throws ReglaNegocioException si no existe
     */
    public Usuario obtener(Long id) {
        Usuario usuario = usuarioRepository.findById(id).orElse(null);
        if (usuario == null) {
            throw new ReglaNegocioException("El usuario solicitado no existe.");
        }
        return usuario;
    }

    /**
     * Cantidad de usuarios activos (indicador del Administrador).
     * @return numero de usuarios activos
     */
    public long contarActivos() {
        return usuarioRepository.countByActivoTrue();
    }

    /**
     * Cantidad de cuentas bloqueadas en este momento.
     * @return numero de cuentas bloqueadas
     */
    public long contarBloqueados() {
        long bloqueados = 0;
        for (Usuario usuario : usuarioRepository.findAll()) {
            if (usuario.estaBloqueado()) {
                bloqueados++;
            }
        }
        return bloqueados;
    }

    // ---------------------------------------------------------------
    // Gestion de usuarios (RF-14)
    // ---------------------------------------------------------------

    /**
     * Crea un usuario con su rol; la contrasena se guarda como hash BCrypt (RF-14).
     * @param username nombre de usuario (unico)
     * @param email correo (unico)
     * @param nombres nombres
     * @param apellidos apellidos
     * @param rol rol asignado
     * @param contrasena contrasena inicial (debe cumplir la politica)
     * @return el usuario guardado
     */
    @Transactional
    public Usuario crearUsuario(String username, String email, String nombres, String apellidos,
                                Rol rol, String contrasena) {
        username = normalizar(username);
        email = normalizar(email);
        validarDatosPersonales(email, nombres, apellidos, rol);

        if (username.isEmpty()) {
            throw new ReglaNegocioException("El nombre de usuario es obligatorio.");
        }
        if (!username.matches("[a-z0-9._-]{3,50}")) {
            throw new ReglaNegocioException("El nombre de usuario debe tener entre 3 y 50 caracteres "
                    + "y solo puede contener letras, números, punto, guion y guion bajo.");
        }
        if (usuarioRepository.existsByUsername(username)) {
            throw new ReglaNegocioException("Ya existe un usuario con el nombre «" + username + "».");
        }
        if (usuarioRepository.existsByEmail(email)) {
            throw new ReglaNegocioException("Ya existe un usuario con el correo «" + email + "».");
        }
        exigirPolitica(contrasena);

        Usuario usuario = new Usuario();
        usuario.setUsername(username);
        usuario.setEmail(email);
        usuario.setNombres(nombres.trim());
        usuario.setApellidos(apellidos.trim());
        usuario.setRol(rol);
        // Nunca se guarda la contrasena: se guarda su hash BCrypt.
        usuario.setPasswordHash(passwordEncoder.encode(contrasena));
        usuarioRepository.save(usuario);

        bitacoraService.registrar(AccionesBitacora.USUARIO_CREADO, "Usuario", usuario.getId(),
                "Usuario " + username + " creado con el rol " + rol.getEtiqueta(), Bitacora.EXITO);
        return usuario;
    }

    /**
     * Actualiza los datos personales y el rol de un usuario.
     * @param id identificador del usuario
     * @param email correo
     * @param nombres nombres
     * @param apellidos apellidos
     * @param rol rol asignado
     * @return el usuario actualizado
     */
    @Transactional
    public Usuario actualizarUsuario(Long id, String email, String nombres, String apellidos, Rol rol) {
        Usuario usuario = obtener(id);
        email = normalizar(email);
        validarDatosPersonales(email, nombres, apellidos, rol);

        if (!usuario.getEmail().equals(email) && usuarioRepository.existsByEmail(email)) {
            throw new ReglaNegocioException("Ya existe un usuario con el correo «" + email + "».");
        }
        if (esElUsuarioEnSesion(usuario) && usuario.getRol() != rol) {
            throw new ReglaNegocioException("No puede cambiar su propio rol. Pídalo a otro Administrador.");
        }

        Rol rolAnterior = usuario.getRol();
        usuario.setEmail(email);
        usuario.setNombres(nombres.trim());
        usuario.setApellidos(apellidos.trim());
        usuario.setRol(rol);
        usuarioRepository.save(usuario);

        String detalle = "Datos del usuario " + usuario.getUsername() + " actualizados";
        if (rolAnterior != rol) {
            detalle += ". Rol: " + rolAnterior.getEtiqueta() + " -> " + rol.getEtiqueta();
        }
        bitacoraService.registrar(AccionesBitacora.USUARIO_ACTUALIZADO, "Usuario", usuario.getId(),
                detalle, Bitacora.EXITO);
        return usuario;
    }

    /**
     * Activa o desactiva una cuenta. Una cuenta desactivada no puede iniciar sesion.
     * @param id identificador del usuario
     * @param activo true para activar, false para desactivar
     */
    @Transactional
    public void cambiarEstado(Long id, boolean activo) {
        Usuario usuario = obtener(id);
        if (!activo && esElUsuarioEnSesion(usuario)) {
            throw new ReglaNegocioException("No puede desactivar su propia cuenta.");
        }
        usuario.setActivo(activo);
        usuarioRepository.save(usuario);
        bitacoraService.registrar(AccionesBitacora.USUARIO_ESTADO, "Usuario", usuario.getId(),
                "Usuario " + usuario.getUsername() + (activo ? " activado" : " desactivado"), Bitacora.EXITO);
    }

    /**
     * El Administrador asigna una nueva contrasena a un usuario.
     * @param id identificador del usuario
     * @param nuevaContrasena contrasena nueva (debe cumplir la politica)
     */
    @Transactional
    public void cambiarContrasena(Long id, String nuevaContrasena) {
        Usuario usuario = obtener(id);
        exigirPolitica(nuevaContrasena);
        usuario.cambiarClave(passwordEncoder.encode(nuevaContrasena));
        usuarioRepository.save(usuario);
        bitacoraService.registrar(AccionesBitacora.CONTRASENA_CAMBIADA, "Usuario", usuario.getId(),
                "Contraseña del usuario " + usuario.getUsername() + " restablecida por el Administrador",
                Bitacora.EXITO);
    }

    /**
     * CU-01, flujo 5.2: "...o contacte al Administrador". El Administrador quita el bloqueo.
     * @param id identificador del usuario
     */
    @Transactional
    public void desbloquear(Long id) {
        Usuario usuario = obtener(id);
        usuario.reiniciarIntentos();
        usuarioRepository.save(usuario);
        bitacoraService.registrar(AccionesBitacora.USUARIO_DESBLOQUEADO, "Usuario", usuario.getId(),
                "Cuenta " + usuario.getUsername() + " desbloqueada por el Administrador", Bitacora.EXITO);
    }

    // ---------------------------------------------------------------
    // Control de intentos de inicio de sesion (CU-01)
    // ---------------------------------------------------------------

    /**
     * Suma un intento fallido. Al llegar a 3, bloquea la cuenta 15 minutos.
     * Devuelve true si la cuenta quedo bloqueada con este intento.
     * @param username usuario que escribio mal la contrasena
     * @return true si con este intento la cuenta quedo bloqueada
     */
    @Transactional
    public boolean registrarIntentoFallido(String username) {
        Usuario usuario = buscarPorUsername(username);
        if (usuario == null) {
            return false;
        }
        usuario.registrarIntentoFallido();   // la regla de los 3 intentos esta en la entidad
        usuarioRepository.save(usuario);
        return usuario.estaBloqueado();
    }

    /**
     * Tras un ingreso correcto, el contador de intentos vuelve a cero.
     * @param username usuario que inicio sesion
     */
    @Transactional
    public void reiniciarIntentos(String username) {
        Usuario usuario = buscarPorUsername(username);
        if (usuario != null && (usuario.getIntentosFallidos() > 0 || usuario.getBloqueadoHasta() != null)) {
            usuario.reiniciarIntentos();
            usuarioRepository.save(usuario);
        }
    }

    // ---------------------------------------------------------------
    // Politica de contrasenas (la definida en CU-02, paso 9)
    // ---------------------------------------------------------------

    /**
     * true si la contrasena cumple TODOS los criterios de la politica.
     * @param contrasena contrasena escrita
     * @return true si cumple la politica
     */
    public boolean validarPolitica(String contrasena) {
        return criteriosIncumplidos(contrasena).isEmpty();
    }

    /**
     * Lista de criterios que la contrasena NO cumple (vacia si es valida).
     * @param contrasena contrasena escrita
     * @return criterios que faltan cumplir
     */
    public List<String> criteriosIncumplidos(String contrasena) {
        List<String> faltantes = new ArrayList<>();
        if (contrasena == null) {
            contrasena = "";
        }
        if (contrasena.length() < 8) {
            faltantes.add("mínimo 8 caracteres");
        }
        if (!contrasena.matches(".*[A-ZÁÉÍÓÚÑ].*")) {
            faltantes.add("al menos una mayúscula");
        }
        if (!contrasena.matches(".*[0-9].*")) {
            faltantes.add("al menos un número");
        }
        if (!contrasena.matches(".*[^A-Za-z0-9ÁÉÍÓÚÑáéíóúñ].*")) {
            faltantes.add("al menos un carácter especial");
        }
        return faltantes;
    }

    /**
     * Lanza un error con los criterios que faltan si la contrasena no cumple la politica.
     * @param contrasena contrasena escrita
     */
    private void exigirPolitica(String contrasena) {
        List<String> faltantes = criteriosIncumplidos(contrasena);
        if (!faltantes.isEmpty()) {
            throw new ReglaNegocioException("La contraseña no cumple la política de seguridad. Falta: "
                    + String.join(", ", faltantes) + ".");
        }
    }

    // ---------------------------------------------------------------
    // Metodos privados de apoyo
    // ---------------------------------------------------------------

    /**
     * Revisa que el correo, los nombres, los apellidos y el rol sean validos.
     * @param email correo
     * @param nombres nombres
     * @param apellidos apellidos
     * @param rol rol
     */
    private void validarDatosPersonales(String email, String nombres, String apellidos, Rol rol) {
        if (nombres == null || nombres.isBlank()) {
            throw new ReglaNegocioException("Los nombres son obligatorios.");
        }
        if (apellidos == null || apellidos.isBlank()) {
            throw new ReglaNegocioException("Los apellidos son obligatorios.");
        }
        if (email == null || !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new ReglaNegocioException("Ingrese un correo electrónico válido.");
        }
        if (rol == null) {
            throw new ReglaNegocioException("Debe asignar un rol al usuario.");
        }
    }

    /**
     * true si el usuario es el mismo que tiene la sesion iniciada
     * (sirve para que el Administrador no cambie su propio rol ni se desactive).
     * @param usuario usuario que se modifica
     * @return true si es el usuario en sesion
     */
    private boolean esElUsuarioEnSesion(Usuario usuario) {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        return autenticacion != null && usuario.getUsername().equals(autenticacion.getName());
    }

    /**
     * Quita espacios y pasa a minusculas (usuario y correo no distinguen mayusculas).
     * @param texto texto escrito
     * @return el texto normalizado
     */
    private String normalizar(String texto) {
        return texto == null ? "" : texto.trim().toLowerCase();
    }
}
