package com.viru.trazabilidad.model;

import com.viru.trazabilidad.model.enums.EstadoCertificadoFito;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

/**
 * Entidad CertificadoFitosanitario: documento de SENASA sobre el estado
 * sanitario del lote (vigente, expirado o revocado). Datos ficticios (simulado).
 *
 * Relaciones:
 *   - Uno a uno con LoteCosecha: cada lote tiene como maximo un certificado
 *     fitosanitario (columna id_lote con UNIQUE).
 */
@Entity
@Table(name = "certificado_fitosanitario")
public class CertificadoFitosanitario {

    /** Clave primaria (id_cert_fito), generada por Oracle. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cert_fito")
    private Long id;

    /** RELACION (uno a uno): el lote al que corresponde este certificado. */
    @OneToOne
    @JoinColumn(name = "id_lote", nullable = false, unique = true)
    private LoteCosecha lote;

    /** Numero del certificado que entrega SENASA (simulado). */
    @Column(name = "numero_certificado", nullable = false, unique = true, length = 30)
    private String numeroCertificado;

    /** Fecha en que SENASA emitio el certificado. */
    @Column(name = "fecha_emision", nullable = false)
    private LocalDate fechaEmision;

    /** Fecha hasta la que el certificado es valido; se revisa en el despacho (RN-05). */
    @Column(name = "fecha_vencimiento", nullable = false)
    private LocalDate fechaVencimiento;

    /** Estado del certificado: Vigente, Expirado o Revocado (enum EstadoCertificadoFito). */
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 10)
    private EstadoCertificadoFito estado = EstadoCertificadoFito.VIGENTE;

    /** Codigo para consultar el certificado en SENASA de forma remota. */
    @Column(name = "codigo_consulta_remota", length = 40)
    private String codigoConsultaRemota;

    /** Constructor vacio que exige JPA. */
    public CertificadoFitosanitario() {
    }

    /**
     * Vigente = estado VIGENTE y todavia no pasa la fecha de vencimiento.
     * @param hoy fecha con la que se compara
     * @return true si esta vigente
     */
    public boolean estaVigente(LocalDate hoy) {
        return estado == EstadoCertificadoFito.VIGENTE && !hoy.isAfter(fechaVencimiento);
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

    public String getNumeroCertificado() {
        return numeroCertificado;
    }

    public void setNumeroCertificado(String numeroCertificado) {
        this.numeroCertificado = numeroCertificado;
    }

    public LocalDate getFechaEmision() {
        return fechaEmision;
    }

    public void setFechaEmision(LocalDate fechaEmision) {
        this.fechaEmision = fechaEmision;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(LocalDate fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }

    public EstadoCertificadoFito getEstado() {
        return estado;
    }

    public void setEstado(EstadoCertificadoFito estado) {
        this.estado = estado;
    }

    public String getCodigoConsultaRemota() {
        return codigoConsultaRemota;
    }

    public void setCodigoConsultaRemota(String codigoConsultaRemota) {
        this.codigoConsultaRemota = codigoConsultaRemota;
    }
}
