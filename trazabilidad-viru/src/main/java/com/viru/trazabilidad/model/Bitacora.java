package com.viru.trazabilidad.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.Immutable;

/**
 * Entidad Bitacora (tabla BITACORA, RN06 / RF-15): quien hizo que, cuando y
 * desde que IP. Es inalterable: sin setters, @Immutable y trigger en Oracle.
 *
 * Relaciones:
 *   - Muchos registros -> un Usuario (quien hizo la accion). Puede ser NULL
 *     si la accion ocurrio sin sesion (por ejemplo, un login fallido).
 */
@Entity
@Immutable
@Table(name = "bitacora")
public class Bitacora {

    /** Valor de "resultado" cuando la operacion termino bien. */
    public static final String EXITO = "EXITO";
    /** Valor de "resultado" cuando la operacion fallo o fue rechazada. */
    public static final String FALLO = "FALLO";

    /** Clave primaria (id_bitacora), generada por Oracle. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_bitacora")
    private Long id;

    /** Puede ser nulo: por ejemplo, un intento de ingreso con un usuario que no existe. */
    @ManyToOne
    @JoinColumn(name = "id_usuario")
    private Usuario usuario;

    /** Momento exacto en que ocurrio la accion (fecha y hora del servidor). */
    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    /** IP del navegador que hizo la peticion (RN06: "desde que IP"). */
    @Column(name = "ip_origen", nullable = false, length = 45)
    private String ipOrigen;

    /** Que se hizo. Los valores posibles estan en service/AccionesBitacora. */
    @Column(name = "accion", nullable = false, length = 60)
    private String accion;

    /** Sobre que tipo de dato se actuo (Orden, Caja, Lote...). */
    @Column(name = "entidad", length = 60)
    private String entidad;

    /** Id del registro afectado. */
    @Column(name = "id_entidad")
    private Long idEntidad;

    /** Explicacion legible de lo que paso (por ejemplo, "Orden OP-2026-00001 generada"). */
    @Column(name = "detalle", length = 1000)
    private String detalle;

    /** EXITO o FALLO. */
    @Column(name = "resultado", nullable = false, length = 20)
    private String resultado;

    /** Constructor vacio exigido por JPA (protegido: el resto del codigo no lo usa). */
    protected Bitacora() {
    }

    /**
     * Unica forma de crear un registro: con todos sus datos de una vez.
     * @param usuario quien hizo la accion (puede ser null)
     * @param ipOrigen IP del navegador
     * @param accion que se hizo
     * @param entidad sobre que tabla se hizo
     * @param idEntidad id del registro afectado (puede ser null)
     * @param detalle explicacion legible
     * @param resultado EXITO o FALLO
     */
    public Bitacora(Usuario usuario, String ipOrigen, String accion, String entidad,
                    Long idEntidad, String detalle, String resultado) {
        this.usuario = usuario;
        this.fechaHora = LocalDateTime.now();
        this.ipOrigen = ipOrigen;
        this.accion = accion;
        this.entidad = entidad;
        this.idEntidad = idEntidad;
        this.detalle = detalle;
        this.resultado = resultado;
    }

    // Solo metodos get: la bitacora no se modifica.

    public Long getId() {
        return id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public String getIpOrigen() {
        return ipOrigen;
    }

    public String getAccion() {
        return accion;
    }

    public String getEntidad() {
        return entidad;
    }

    public Long getIdEntidad() {
        return idEntidad;
    }

    public String getDetalle() {
        return detalle;
    }

    public String getResultado() {
        return resultado;
    }

    public boolean isExitoso() {
        return EXITO.equals(resultado);
    }
}
