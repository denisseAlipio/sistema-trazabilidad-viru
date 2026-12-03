package com.viru.trazabilidad.model;

import com.viru.trazabilidad.model.enums.ResultadoValidacion;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
 * Entidad CertificadoTrazabilidad: lo emite el Tecnico de Calidad cuando
 * SENASA responde "Conforme" (CU-09, paso 8).
 *
 * Relaciones:
 *   - Uno a uno con LoteCosecha: un lote recibe un solo certificado.
 *   - Muchos certificados -> un Usuario (el Tecnico de Calidad que lo emitio).
 *   - Un certificado ampara muchas Cajas (la FK esta en la tabla CAJA).
 */
@Entity
@Table(name = "certificado_trazabilidad")
public class CertificadoTrazabilidad {

    /** Clave primaria (id_certificado), generada por Oracle. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_certificado")
    private Long id;

    /**
     * @OneToOne + unique = true: un lote puede tener COMO MAXIMO un certificado.
     * Si por error se intentara emitir dos, Oracle rechazaria el segundo.
     */
    @OneToOne
    @JoinColumn(name = "id_lote", nullable = false, unique = true)
    private LoteCosecha lote;

    /** Tecnico de Calidad que emitio el certificado. */
    @ManyToOne
    @JoinColumn(name = "id_tecnico", nullable = false)
    private Usuario tecnico;

    /** Identificador unico, por ejemplo CT-2026-00001. */
    @Column(name = "codigo_certificado", nullable = false, unique = true, length = 20)
    private String codigoCertificado;

    @Column(name = "fecha_emision", nullable = false)
    private LocalDateTime fechaEmision = LocalDateTime.now();

    /** Respuesta de SENASA con la que se emitio (siempre "Conforme"). */
    @Enumerated(EnumType.STRING)
    @Column(name = "resultado_senasa", nullable = false, length = 20)
    private ResultadoValidacion resultadoSenasa;

    /** Cantidad de cajas que ampara el certificado. */
    @Column(name = "total_cajas", nullable = false)
    private int totalCajas;

    /** Suma del peso neto de esas cajas, en kilogramos. */
    @Column(name = "peso_total_kg", nullable = false, precision = 10, scale = 2)
    private BigDecimal pesoTotalKg;

    /** Constructor vacio que exige JPA. */
    public CertificadoTrazabilidad() {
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

    public Usuario getTecnico() {
        return tecnico;
    }

    public void setTecnico(Usuario tecnico) {
        this.tecnico = tecnico;
    }

    public String getCodigoCertificado() {
        return codigoCertificado;
    }

    public void setCodigoCertificado(String codigoCertificado) {
        this.codigoCertificado = codigoCertificado;
    }

    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    public ResultadoValidacion getResultadoSenasa() {
        return resultadoSenasa;
    }

    public void setResultadoSenasa(ResultadoValidacion resultadoSenasa) {
        this.resultadoSenasa = resultadoSenasa;
    }

    public int getTotalCajas() {
        return totalCajas;
    }

    public void setTotalCajas(int totalCajas) {
        this.totalCajas = totalCajas;
    }

    public BigDecimal getPesoTotalKg() {
        return pesoTotalKg;
    }

    public void setPesoTotalKg(BigDecimal pesoTotalKg) {
        this.pesoTotalKg = pesoTotalKg;
    }
}
