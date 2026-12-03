package com.viru.trazabilidad.model;

import com.viru.trazabilidad.model.enums.TipoUnidad;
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
 * Entidad Caja (tabla CAJA): caja o pallet con su codigo unico (CU-03/CU-04).
 * RN01: pertenece a una orden, y por ella a un lote (caja -> orden -> lote).
 *
 * Relaciones:
 *   - Muchas cajas -> una OrdenPacking (obligatoria, RN01).
 *   - Muchas cajas -> un Usuario (el supervisor que la registro).
 *   - Muchas cajas -> un CertificadoTrazabilidad (NULL hasta que el lote se certifica).
 */
@Entity
@Table(name = "caja")
public class Caja {

    /** Clave primaria (id_caja), generada por Oracle. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_caja")
    private Long id;

    /** RELACION (muchas a una): la orden de packing a la que pertenece la caja (RN01). */
    @ManyToOne
    @JoinColumn(name = "id_orden", nullable = false)
    private OrdenPacking orden;

    /** Supervisor que registro la unidad. */
    @ManyToOne
    @JoinColumn(name = "id_usuario_registro", nullable = false)
    private Usuario usuarioRegistro;

    /** Certificado que ampara la caja. Vacio (NULL) mientras el lote no se certifique. */
    @ManyToOne
    @JoinColumn(name = "id_certificado")
    private CertificadoTrazabilidad certificado;

    /** Codigo unico de trazabilidad; es el texto que contiene el QR. */
    @Column(name = "codigo_trazabilidad", nullable = false, unique = true, length = 20)
    private String codigoTrazabilidad;

    /** Si la unidad es una caja o un pallet (enum TipoUnidad). */
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_unidad", nullable = false, length = 10)
    private TipoUnidad tipoUnidad;

    /** Peso neto de la caja en kilogramos; se descuenta del saldo de la orden (CU-03). */
    @Column(name = "peso_neto_kg", nullable = false, precision = 8, scale = 2)
    private BigDecimal pesoNetoKg;

    /** Material del empaque (por ejemplo, "Carton"). */
    @Column(name = "tipo_empaque", nullable = false, length = 60)
    private String tipoEmpaque;

    /** Presentacion comercial (por ejemplo, "Caja de 5 kg"). */
    @Column(name = "presentacion", nullable = false, length = 60)
    private String presentacion;

    @Column(name = "fecha_hora_registro", nullable = false)
    private LocalDateTime fechaHoraRegistro = LocalDateTime.now();

    /** Constructor vacio que exige JPA para crear el objeto al leer la tabla. */
    public Caja() {
    }

    /** Una caja esta "amparada" cuando ya tiene un Certificado de Trazabilidad. */
    public boolean estaAmparada() {
        return certificado != null;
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

    public OrdenPacking getOrden() {
        return orden;
    }

    public void setOrden(OrdenPacking orden) {
        this.orden = orden;
    }

    public Usuario getUsuarioRegistro() {
        return usuarioRegistro;
    }

    public void setUsuarioRegistro(Usuario usuarioRegistro) {
        this.usuarioRegistro = usuarioRegistro;
    }

    public CertificadoTrazabilidad getCertificado() {
        return certificado;
    }

    public void setCertificado(CertificadoTrazabilidad certificado) {
        this.certificado = certificado;
    }

    public String getCodigoTrazabilidad() {
        return codigoTrazabilidad;
    }

    public void setCodigoTrazabilidad(String codigoTrazabilidad) {
        this.codigoTrazabilidad = codigoTrazabilidad;
    }

    public TipoUnidad getTipoUnidad() {
        return tipoUnidad;
    }

    public void setTipoUnidad(TipoUnidad tipoUnidad) {
        this.tipoUnidad = tipoUnidad;
    }

    public BigDecimal getPesoNetoKg() {
        return pesoNetoKg;
    }

    public void setPesoNetoKg(BigDecimal pesoNetoKg) {
        this.pesoNetoKg = pesoNetoKg;
    }

    public String getTipoEmpaque() {
        return tipoEmpaque;
    }

    public void setTipoEmpaque(String tipoEmpaque) {
        this.tipoEmpaque = tipoEmpaque;
    }

    public String getPresentacion() {
        return presentacion;
    }

    public void setPresentacion(String presentacion) {
        this.presentacion = presentacion;
    }

    public LocalDateTime getFechaHoraRegistro() {
        return fechaHoraRegistro;
    }
}
