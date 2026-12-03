package com.viru.trazabilidad.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entidad ProtocoloFrio (tabla PROTOCOLO_FRIO): rangos de temperatura y
 * humedad que debe cumplir el contenedor Reefer de un producto (RN-03, CU-13).
 *
 * Relaciones:
 *   - Uno a uno con Producto: cada producto tiene un solo protocolo de frio.
 *   - Un protocolo se usa en muchos ContenedorReefer.
 */
@Entity
@Table(name = "protocolo_frio")
public class ProtocoloFrio {

    /** Clave primaria (id_protocolo), generada por Oracle. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_protocolo")
    private Long id;

    // Cada producto tiene como maximo un protocolo (unique = true).
    @OneToOne
    @JoinColumn(name = "id_producto", nullable = false, unique = true)
    private Producto producto;

    // NUMBER(5,2): por ejemplo -1.50 o 95.00
    @Column(name = "temperatura_min_c", nullable = false, precision = 5, scale = 2)
    private BigDecimal temperaturaMinC;

    /** Temperatura maxima permitida, en grados Celsius. */
    @Column(name = "temperatura_max_c", nullable = false, precision = 5, scale = 2)
    private BigDecimal temperaturaMaxC;

    /** Humedad relativa minima permitida, en porcentaje. */
    @Column(name = "humedad_min_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal humedadMinPct;

    /** Humedad relativa maxima permitida, en porcentaje. */
    @Column(name = "humedad_max_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal humedadMaxPct;

    // true = valores de referencia del prototipo (no son datos oficiales de Viru S.A.)
    @Column(name = "referencial", nullable = false)
    private boolean referencial = true;

    @Column(name = "fecha_actualizacion", nullable = false)
    private LocalDateTime fechaActualizacion = LocalDateTime.now();

    /** Constructor vacio que exige JPA. */
    public ProtocoloFrio() {
    }

    // ---------------------------------------------------------------
    // Metodos de negocio (CU-13, paso 5)
    // ---------------------------------------------------------------

    /**
     * true si la temperatura esta entre el minimo y el maximo (ambos incluidos).
     * @param temperatura temperatura en °C
     * @return true si esta dentro del rango
     */
    public boolean temperaturaEnRango(BigDecimal temperatura) {
        return temperatura.compareTo(temperaturaMinC) >= 0 && temperatura.compareTo(temperaturaMaxC) <= 0;
    }

    /**
     * true si la humedad esta entre el minimo y el maximo (ambos incluidos).
     * @param humedad humedad en %
     * @return true si esta dentro del rango
     */
    public boolean humedadEnRango(BigDecimal humedad) {
        return humedad.compareTo(humedadMinPct) >= 0 && humedad.compareTo(humedadMaxPct) <= 0;
    }

    // ---------------------------------------------------------------
    // Metodos get y set
    // ---------------------------------------------------------------

    public Long getId() {
        return id;
    }

    public Producto getProducto() {
        return producto;
    }

    public void setProducto(Producto producto) {
        this.producto = producto;
    }

    public BigDecimal getTemperaturaMinC() {
        return temperaturaMinC;
    }

    public void setTemperaturaMinC(BigDecimal temperaturaMinC) {
        this.temperaturaMinC = temperaturaMinC;
    }

    public BigDecimal getTemperaturaMaxC() {
        return temperaturaMaxC;
    }

    public void setTemperaturaMaxC(BigDecimal temperaturaMaxC) {
        this.temperaturaMaxC = temperaturaMaxC;
    }

    public BigDecimal getHumedadMinPct() {
        return humedadMinPct;
    }

    public void setHumedadMinPct(BigDecimal humedadMinPct) {
        this.humedadMinPct = humedadMinPct;
    }

    public BigDecimal getHumedadMaxPct() {
        return humedadMaxPct;
    }

    public void setHumedadMaxPct(BigDecimal humedadMaxPct) {
        this.humedadMaxPct = humedadMaxPct;
    }

    public boolean isReferencial() {
        return referencial;
    }

    public void setReferencial(boolean referencial) {
        this.referencial = referencial;
    }

    public LocalDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(LocalDateTime fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }
}
