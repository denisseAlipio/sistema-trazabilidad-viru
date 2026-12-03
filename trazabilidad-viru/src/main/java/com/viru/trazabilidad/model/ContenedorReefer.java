package com.viru.trazabilidad.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entidad ContenedorReefer (tabla CONTENEDOR_REEFER): contenedor refrigerado
 * con los parametros registrados en CU-13 y su precinto de aduanas.
 *
 * Relaciones:
 *   - Muchos contenedores -> un ProtocoloFrio (los rangos con los que se valido).
 *   - Uno a uno con ManifiestoCarga (la FK esta en la tabla MANIFIESTO_CARGA).
 */
@Entity
@Table(name = "contenedor_reefer")
public class ContenedorReefer {

    /** Clave primaria (id_contenedor), generada por Oracle. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_contenedor")
    private Long id;

    // Protocolo de frio con el que se validaron los parametros.
    @ManyToOne
    @JoinColumn(name = "id_protocolo", nullable = false)
    private ProtocoloFrio protocolo;

    // Codigo del contenedor, por ejemplo MSKU1234567.
    @Column(name = "numero_contenedor", nullable = false, length = 20)
    private String numeroContenedor;

    /** Temperatura programada en el contenedor, en grados Celsius (CU-13, paso 5). */
    @Column(name = "temperatura_set_point_c", nullable = false, precision = 5, scale = 2)
    private BigDecimal temperaturaSetPointC;

    /** Humedad relativa programada, en porcentaje (CU-13, paso 5). */
    @Column(name = "humedad_relativa_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal humedadRelativaPct;

    // Un precinto de aduanas no se puede repetir.
    @Column(name = "numero_precinto", nullable = false, unique = true, length = 30)
    private String numeroPrecinto;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro = LocalDateTime.now();

    /** Constructor vacio que exige JPA. */
    public ContenedorReefer() {
    }

    // ---------------------------------------------------------------
    // Metodos get y set
    // ---------------------------------------------------------------

    public Long getId() {
        return id;
    }

    public ProtocoloFrio getProtocolo() {
        return protocolo;
    }

    public void setProtocolo(ProtocoloFrio protocolo) {
        this.protocolo = protocolo;
    }

    public String getNumeroContenedor() {
        return numeroContenedor;
    }

    public void setNumeroContenedor(String numeroContenedor) {
        this.numeroContenedor = numeroContenedor;
    }

    public BigDecimal getTemperaturaSetPointC() {
        return temperaturaSetPointC;
    }

    public void setTemperaturaSetPointC(BigDecimal temperaturaSetPointC) {
        this.temperaturaSetPointC = temperaturaSetPointC;
    }

    public BigDecimal getHumedadRelativaPct() {
        return humedadRelativaPct;
    }

    public void setHumedadRelativaPct(BigDecimal humedadRelativaPct) {
        this.humedadRelativaPct = humedadRelativaPct;
    }

    public String getNumeroPrecinto() {
        return numeroPrecinto;
    }

    public void setNumeroPrecinto(String numeroPrecinto) {
        this.numeroPrecinto = numeroPrecinto;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }
}
