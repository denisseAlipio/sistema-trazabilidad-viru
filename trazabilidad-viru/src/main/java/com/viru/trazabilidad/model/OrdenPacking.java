package com.viru.trazabilidad.model;

import com.viru.trazabilidad.model.enums.EstadoOrden;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entidad OrdenPacking (tabla ORDEN_PACKING): instruccion de empaque de un
 * lote (CU-05), con cantidad, presentacion, estado y supervisor.
 *
 * Relaciones:
 *   - Muchas ordenes -> un LoteCosecha (el lote que se empaca).
 *   - Muchas ordenes -> un Usuario (el Supervisor de Packing responsable).
 *   - Una orden tiene muchas Cajas (la FK esta en la tabla CAJA).
 */
@Entity
@Table(name = "orden_packing")
public class OrdenPacking {

    /** Clave primaria (id_orden), generada por Oracle. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_orden")
    private Long id;

    /** Lote de cosecha del que sale la materia prima (RN01). */
    @ManyToOne
    @JoinColumn(name = "id_lote", nullable = false)
    private LoteCosecha lote;

    /** Supervisor de Packing que genero la orden. */
    @ManyToOne
    @JoinColumn(name = "id_supervisor", nullable = false)
    private Usuario supervisor;

    /** Codigo correlativo, por ejemplo OP-2026-00001. */
    @Column(name = "codigo_orden", nullable = false, unique = true, length = 20)
    private String codigoOrden;

    /** Cantidad requerida en kg. Mientras la orden esta activa, queda "comprometida". */
    @Column(name = "cantidad_kg", nullable = false, precision = 10, scale = 2)
    private BigDecimal cantidadKg;

    /** Presentacion pedida (por ejemplo, "Caja de 5 kg"). */
    @Column(name = "presentacion", nullable = false, length = 60)
    private String presentacion;

    /** Indicaciones opcionales del supervisor. */
    @Column(name = "observaciones", length = 300)
    private String observaciones;

    /** Estado actual: Pendiente, En Proceso o Completado (enum EstadoOrden). */
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 15)
    private EstadoOrden estado = EstadoOrden.PENDIENTE;

    /** true cuando el lote fue inmovilizado: no admite nuevas cajas (CU-11, paso 3). */
    @Column(name = "bloqueada", nullable = false)
    private boolean bloqueada = false;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    /** Momento en que se completo la orden (CU-06). NULL mientras no se complete. */
    @Column(name = "fecha_completado")
    private LocalDateTime fechaCompletado;

    /** Constructor vacio que exige JPA. */
    public OrdenPacking() {
    }

    // ---------------------------------------------------------------
    // Metodos de negocio
    // ---------------------------------------------------------------

    /** Una orden esta "activa" mientras este Pendiente o En Proceso. */
    public boolean estaActiva() {
        return estado == EstadoOrden.PENDIENTE || estado == EstadoOrden.EN_PROCESO;
    }

    /**
     * Cambia el estado de la orden (por ejemplo, de Pendiente a En Proceso).
     * @param nuevoEstado el estado al que pasa la orden
     */
    public void cambiarEstado(EstadoOrden nuevoEstado) {
        this.estado = nuevoEstado;
        if (nuevoEstado == EstadoOrden.COMPLETADO) {
            this.fechaCompletado = LocalDateTime.now();
        }
    }

    /** Bloquea la orden porque su lote fue inmovilizado (CU-11, paso 3). */
    public void bloquear() {
        this.bloqueada = true;
    }

    /** Quita el bloqueo cuando el lote vuelve a estar habilitado. */
    public void desbloquear() {
        this.bloqueada = false;
    }

    // ---------------------------------------------------------------
    // Metodos get y set
    // ---------------------------------------------------------------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LoteCosecha getLote() {
        return lote;
    }

    public void setLote(LoteCosecha lote) {
        this.lote = lote;
    }

    public Usuario getSupervisor() {
        return supervisor;
    }

    public void setSupervisor(Usuario supervisor) {
        this.supervisor = supervisor;
    }

    public String getCodigoOrden() {
        return codigoOrden;
    }

    public void setCodigoOrden(String codigoOrden) {
        this.codigoOrden = codigoOrden;
    }

    public BigDecimal getCantidadKg() {
        return cantidadKg;
    }

    public void setCantidadKg(BigDecimal cantidadKg) {
        this.cantidadKg = cantidadKg;
    }

    public String getPresentacion() {
        return presentacion;
    }

    public void setPresentacion(String presentacion) {
        this.presentacion = presentacion;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public EstadoOrden getEstado() {
        return estado;
    }

    public boolean isBloqueada() {
        return bloqueada;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public LocalDateTime getFechaCompletado() {
        return fechaCompletado;
    }
}
