package com.viru.trazabilidad.service;

import com.viru.trazabilidad.model.Bitacora;
import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.repository.BitacoraRepository;
import com.viru.trazabilidad.repository.UsuarioRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Servicio de la bitacora (RN06, RF-15): registra cada operacion importante
 * con el usuario, la fecha y hora y la IP de origen.
 */
@Service
public class BitacoraService {

    /** Dependencias: Spring las entrega por el constructor. */
    private final BitacoraRepository bitacoraRepository;
    private final UsuarioRepository usuarioRepository;

    /**
     * @param bitacoraRepository acceso a la tabla BITACORA
     * @param usuarioRepository para buscar al usuario en sesion
     */
    public BitacoraService(BitacoraRepository bitacoraRepository, UsuarioRepository usuarioRepository) {
        this.bitacoraRepository = bitacoraRepository;
        this.usuarioRepository = usuarioRepository;
    }

    /**
     * Registra una operacion a nombre del usuario que tiene la sesion iniciada.
     *
     * REQUIRES_NEW = el registro se guarda en SU PROPIA transaccion y se
     * confirma de inmediato. Asi queda escrito aunque la operacion principal
     * falle y se deshaga (por ejemplo, una inconsistencia de inventario).
     * @param accion que se hizo (constante de AccionesBitacora)
     * @param entidad sobre que tabla se hizo (por ejemplo, "OrdenPacking")
     * @param idEntidad id del registro afectado (puede ser null)
     * @param detalle explicacion legible
     * @param resultado Bitacora.EXITO o Bitacora.FALLO
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(String accion, String entidad, Long idEntidad, String detalle, String resultado) {
        guardar(usuarioEnSesion(), accion, entidad, idEntidad, detalle, resultado);
    }

    /**
     * Igual que registrar(), pero indicando el usuario. Se usa cuando todavia
     * no hay sesion iniciada (por ejemplo, un intento de ingreso fallido).
     * @param usuario quien hizo la accion (se indica a mano cuando no hay sesion)
     * @param accion que se hizo
     * @param entidad sobre que tabla se hizo
     * @param idEntidad id del registro afectado (puede ser null)
     * @param detalle explicacion legible
     * @param resultado Bitacora.EXITO o Bitacora.FALLO
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarDeUsuario(Usuario usuario, String accion, String entidad, Long idEntidad,
                                   String detalle, String resultado) {
        guardar(usuario, accion, entidad, idEntidad, detalle, resultado);
    }

    /**
     * Consulta de la bitacora con filtros (pantalla del Administrador).
     * Las fechas las filtra Oracle; la accion y el usuario se filtran aqui.
     * @param desde fecha inicial (opcional)
     * @param hasta fecha final (opcional)
     * @param accion accion a filtrar (opcional)
     * @param username usuario a filtrar (opcional)
     * @return registros que cumplen los filtros, del mas reciente al mas antiguo
     */
    @Transactional(readOnly = true)
    public List<Bitacora> listar(LocalDate desde, LocalDate hasta, String accion, String username) {
        List<Bitacora> delRango = bitacoraRepository.findByFechaHoraBetweenOrderByFechaHoraDesc(
                desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay());

        List<Bitacora> resultado = new ArrayList<>();
        for (Bitacora registro : delRango) {
            if (accion != null && !accion.isBlank() && !registro.getAccion().equals(accion)) {
                continue;
            }
            if (username != null && !username.isBlank()) {
                String filtro = username.trim().toLowerCase();
                if (registro.getUsuario() == null || !registro.getUsuario().getUsername().contains(filtro)) {
                    continue;
                }
            }
            resultado.add(registro);
        }
        return resultado;
    }

    /** Ultimos movimientos de todo el sistema (panel del Administrador). */
    public List<Bitacora> ultimosDelSistema() {
        return bitacoraRepository.findTop8ByOrderByFechaHoraDesc();
    }

    /**
     * Ultimos movimientos de un usuario (actividad reciente de su panel).
     * @param usuario usuario del panel
     * @return sus ultimos registros
     */
    public List<Bitacora> ultimosDe(Usuario usuario) {
        return bitacoraRepository.findTop8ByUsuarioOrderByFechaHoraDesc(usuario);
    }

    /**
     * Ultimos movimientos de un usuario para una accion concreta.
     * @param usuario usuario del panel
     * @param accion accion a filtrar
     * @return sus ultimos registros de esa accion
     */
    public List<Bitacora> ultimosDe(Usuario usuario, String accion) {
        return bitacoraRepository.findTop8ByUsuarioAndAccionOrderByFechaHoraDesc(usuario, accion);
    }

    /**
     * Cuenta los registros desde una fecha (indicador del Administrador).
     * @param fecha fecha desde la que se cuenta
     * @return cantidad de registros
     */
    public long contarDesde(LocalDate fecha) {
        return bitacoraRepository.countByFechaHoraAfter(fecha.atStartOfDay());
    }

    // ---------------------------------------------------------------
    // Metodos privados de apoyo
    // ---------------------------------------------------------------

    /**
     * Arma el registro con la fecha, hora e IP actuales y lo inserta en BITACORA.
     * @param usuario quien hizo la accion
     * @param accion que se hizo
     * @param entidad sobre que tabla se hizo
     * @param idEntidad id del registro afectado
     * @param detalle explicacion legible
     * @param resultado Bitacora.EXITO o Bitacora.FALLO
     */
    private void guardar(Usuario usuario, String accion, String entidad, Long idEntidad,
                         String detalle, String resultado) {
        // La columna admite 1000 caracteres: se recorta por seguridad.
        if (detalle != null && detalle.length() > 1000) {
            detalle = detalle.substring(0, 1000);
        }
        Bitacora registro = new Bitacora(usuario, ipDeOrigen(), accion, entidad, idEntidad, detalle, resultado);
        // Aqui termina el paso "insertar(evento)" de todos los diagramas que escriben en la bitacora:
        // [SECUENCIA CU-01 · 1.6] insertar(evento) → INSERT en BITACORA
        // [SECUENCIA CU-02 · 4.6] insertar(evento) → INSERT en BITACORA
        // [SECUENCIA CU-03 · 4.7] insertar(evento) → INSERT en BITACORA
        // [SECUENCIA CU-04 · 2.11] insertar(evento) → INSERT en BITACORA
        // [SECUENCIA CU-05 · 3.6] insertar(evento) → INSERT en BITACORA
        // [SECUENCIA CU-06 · 4.6] insertar(evento) → INSERT en BITACORA
        // [SECUENCIA CU-07 · 2.10] insertar(evento) → INSERT en BITACORA
        // [SECUENCIA CU-09 · 3.9] insertar(evento) → INSERT en BITACORA
        // [SECUENCIA CU-10 · 2.11] insertar(evento) → INSERT en BITACORA
        // [SECUENCIA CU-11 · 2.8] insertar(evento) → INSERT en BITACORA
        // [SECUENCIA CU-12 · 2.13] insertar(evento) → INSERT en BITACORA
        // [SECUENCIA CU-13 · 3.9] insertar(evento) → INSERT en BITACORA
        bitacoraRepository.save(registro);
    }

    /** Busca al usuario que tiene la sesion iniciada (o null si no hay sesion). */
    private Usuario usuarioEnSesion() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion == null || !autenticacion.isAuthenticated()
                || autenticacion instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return usuarioRepository.findByUsername(autenticacion.getName()).orElse(null);
    }

    /** IP del equipo que hizo la peticion web. Fuera de una peticion devuelve "interno". */
    private String ipDeOrigen() {
        RequestAttributes atributos = RequestContextHolder.getRequestAttributes();
        if (atributos instanceof ServletRequestAttributes) {
            return ((ServletRequestAttributes) atributos).getRequest().getRemoteAddr();
        }
        return "interno";
    }
}
