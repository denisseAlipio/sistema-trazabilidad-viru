package com.viru.trazabilidad.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entidad ManifiestoCarga (tabla MANIFIESTO_CARGA): documento que ampara
 * un contenedor Reefer y los lotes que transporta (CU-12, RF-09, RN-04).
 *
 * Relaciones:
 *   - Muchos manifiestos -> un Usuario (el Jefe de Despacho que lo emitio).
 *   - Uno a uno con ContenedorReefer: un contenedor, un solo manifiesto (RN-04).
 *   - Un manifiesto agrupa muchos LoteCosecha (la FK esta en LOTE_COSECHA).
 */
@Entity
@Table(name = "manifiesto_carga")
public class ManifiestoCarga {

    /** Clave primaria (id_manifiesto), generada por Oracle. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_manifiesto")
    private Long id;

    // Jefe de Despacho que emitio el manifiesto.
    @ManyToOne
    @JoinColumn(name = "id_jefe_despacho", nullable = false)
    private Usuario jefeDespacho;

    // RN-04: un contenedor tiene un unico manifiesto (unique = true).
    @OneToOne
    @JoinColumn(name = "id_contenedor", nullable = false, unique = true)
    private ContenedorReefer contenedor;

    // Identificador correlativo, por ejemplo MC-2026-00001.
    @Column(name = "codigo_manifiesto", nullable = false, unique = true, length = 20)
    private String codigoManifiesto;

    @Column(name = "fecha_emision", nullable = false)
    private LocalDateTime fechaEmision = LocalDateTime.now();

    /** Cantidad de lotes que van en el contenedor. */
    @Column(name = "total_lotes", nullable = false)
    private int totalLotes;

    /** Peso total certificado de esos lotes, en kilogramos. */
    @Column(name = "peso_total_kg", nullable = false, precision = 10, scale = 2)
    private BigDecimal pesoTotalKg;

    // true = el manifiesto ya no se puede modificar ni reutilizar (RN-04).
    @Column(name = "bloqueado", nullable = false)
    private boolean bloqueado = false;

    /** Constructor vacio que exige JPA. */
    public ManifiestoCarga() {
    }

    /** CU-12, paso 8: bloquea el manifiesto para que no se reutilice. */
    public void bloquear() {
        this.bloqueado = true;
    }

    // ---------------------------------------------------------------
    // Metodos get y set
    // ---------------------------------------------------------------

    public Long getId() {
        return id;
    }

    public Usuario getJefeDespacho() {
        return jefeDespacho;
    }

    public void setJefeDespacho(Usuario jefeDespacho) {
        this.jefeDespacho = jefeDespacho;
    }

    public ContenedorReefer getContenedor() {
        return contenedor;
    }

    public void setContenedor(ContenedorReefer contenedor) {
        this.contenedor = contenedor;
    }

    public String getCodigoManifiesto() {
        return codigoManifiesto;
    }

    public void setCodigoManifiesto(String codigoManifiesto) {
        this.codigoManifiesto = codigoManifiesto;
    }

    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    public int getTotalLotes() {
        return totalLotes;
    }

    public void setTotalLotes(int totalLotes) {
        this.totalLotes = totalLotes;
    }

    public BigDecimal getPesoTotalKg() {
        return pesoTotalKg;
    }

    public void setPesoTotalKg(BigDecimal pesoTotalKg) {
        this.pesoTotalKg = pesoTotalKg;
    }

    public boolean isBloqueado() {
        return bloqueado;
    }
}
