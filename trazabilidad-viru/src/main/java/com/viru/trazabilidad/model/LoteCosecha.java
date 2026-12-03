package com.viru.trazabilidad.model;

import com.viru.trazabilidad.model.enums.EstadoLote;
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
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Entidad LoteCosecha (tabla LOTE_COSECHA): lote cosechado en un fundo,
 * con su stock y su estado (habilitado, inmovilizado o despachado).
 *
 * Relaciones:
 *   - Muchos lotes -> un Producto (obligatorio).
 *   - Muchos lotes -> un ManifiestoCarga (NULL hasta que el lote se despacha).
 *   - Un lote tiene muchas OrdenPacking, y como maximo un CertificadoTrazabilidad
 *     y un CertificadoFitosanitario (las FK estan en esas tablas).
 */
@Entity
@Table(name = "lote_cosecha")
public class LoteCosecha {

    /** Clave primaria, generada automaticamente por Oracle. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_lote")
    private Long id;

    /**
     * RELACION: muchos lotes pertenecen a un producto.
     *
     * @ManyToOne  : "muchos (lotes) a uno (producto)".
     * @JoinColumn : nombre de la columna que guarda la clave foranea (FK).
     *               En la tabla se guarda solo el numero id_producto;
     *               en Java tenemos el objeto Producto completo.
     */
    @ManyToOne
    @JoinColumn(name = "id_producto", nullable = false)
    private Producto producto;

    /**
     * Manifiesto de Carga en el que salio el lote (CU-12).
     * Queda vacio (NULL) mientras el lote no se despacha.
     */
    @ManyToOne
    @JoinColumn(name = "id_manifiesto")
    private ManifiestoCarga manifiesto;

    /** Codigo visible del lote. unique = true -> no se puede repetir. */
    @Column(name = "codigo_lote", nullable = false, unique = true, length = 20)
    private String codigoLote;

    /** Codigo del productor; se enviara a SENASA en la validacion sanitaria (CU-08). */
    @Column(name = "codigo_productor", nullable = false, length = 20)
    private String codigoProductor;

    /** Fundo (campo agricola) donde se cosecho el lote. */
    @Column(name = "fundo", nullable = false, length = 80)
    private String fundo;

    /** Parcela del fundo. */
    @Column(name = "parcela", nullable = false, length = 40)
    private String parcela;

    /** Variedad del producto (por ejemplo, "Variedad Demo 1"). */
    @Column(name = "variedad", nullable = false, length = 60)
    private String variedad;

    /** Calibre (tamano) de la fruta. */
    @Column(name = "calibre", nullable = false, length = 20)
    private String calibre;

    /** LocalDate = fecha sin hora. En Oracle se guarda como DATE. */
    @Column(name = "fecha_cosecha", nullable = false)
    private LocalDate fechaCosecha;

    /**
     * Peso neto cosechado, en kilogramos.
     *
     * Se usa BigDecimal (y no double) porque double comete pequenos errores
     * de redondeo (0.1 + 0.2 = 0.30000000000000004), y con el stock eso
     * produciria diferencias de kilos.
     *
     * precision = 10, scale = 2 -> NUMBER(10,2): hasta 99 999 999.99 kg.
     */
    @Column(name = "peso_inicial_kg", nullable = false, precision = 10, scale = 2)
    private BigDecimal pesoInicialKg;

    /** Kilos que todavia quedan disponibles en el lote. */
    @Column(name = "stock_actual_kg", nullable = false, precision = 10, scale = 2)
    private BigDecimal stockActualKg;

    /**
     * Estado del lote.
     * EnumType.STRING -> en la tabla se guarda el TEXTO ("HABILITADO"),
     * que se entiende al leerlo en SQL Developer. La otra opcion (ORDINAL)
     * guardaria un numero (0, 1) dificil de interpretar.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 15)
    private EstadoLote estado = EstadoLote.HABILITADO;

    /** Solo se llena si SENASA declara el lote "No Conforme" (CU-11). */
    @Column(name = "motivo_inmovilizacion", length = 300)
    private String motivoInmovilizacion;

    /** Fecha y hora de la ultima "No Conformidad" (CU-11). Opcional. */
    @Column(name = "fecha_ultima_no_conformidad")
    private LocalDateTime fechaUltimaNoConformidad;

    /** Constructor vacio exigido por JPA. */
    public LoteCosecha() {
    }

    // ---------------------------------------------------------------
    // Metodos de negocio
    // ---------------------------------------------------------------

    /** Devuelve true si el lote esta inmovilizado por una "No Conformidad" (CU-11). */
    public boolean estaInmovilizado() {
        return estado == EstadoLote.INMOVILIZADO;
    }

    /**
     * CU-07, paso 5: resta del stock el peso neto procesado.
     * @param pesoKg kilos que se restan del stock
     */
    public void descontarStock(BigDecimal pesoKg) {
        this.stockActualKg = this.stockActualKg.subtract(pesoKg);
    }

    /**
     * CU-11, paso 2 (y flujo 2.1): pasa a Inmovilizado y guarda motivo y fecha.
     * @param motivo dictamen de SENASA
     */
    public void inmovilizar(String motivo) {
        this.estado = EstadoLote.INMOVILIZADO;
        this.motivoInmovilizacion = motivo;
        this.fechaUltimaNoConformidad = LocalDateTime.now();
    }

    /** CU-09, paso 9: una revalidacion "Conforme" retira la inmovilizacion. */
    public void levantarInmovilizacion() {
        this.estado = EstadoLote.HABILITADO;
        this.motivoInmovilizacion = null;
    }

    /**
     * CU-12, paso 8: el lote sale en el manifiesto y ya no admite ordenes ni cajas.
     * @param manifiesto manifiesto en el que sale el lote
     */
    public void marcarDespachado(ManifiestoCarga manifiesto) {
        this.estado = EstadoLote.DESPACHADO;
        this.manifiesto = manifiesto;
    }

    // ---------------------------------------------------------------
    // Metodos get y set (en NetBeans se generan con Alt + Insert)
    // ---------------------------------------------------------------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Producto getProducto() {
        return producto;
    }

    public void setProducto(Producto producto) {
        this.producto = producto;
    }

    public ManifiestoCarga getManifiesto() {
        return manifiesto;
    }

    public String getCodigoLote() {
        return codigoLote;
    }

    public void setCodigoLote(String codigoLote) {
        this.codigoLote = codigoLote;
    }

    public String getCodigoProductor() {
        return codigoProductor;
    }

    public void setCodigoProductor(String codigoProductor) {
        this.codigoProductor = codigoProductor;
    }

    public String getFundo() {
        return fundo;
    }

    public void setFundo(String fundo) {
        this.fundo = fundo;
    }

    public String getParcela() {
        return parcela;
    }

    public void setParcela(String parcela) {
        this.parcela = parcela;
    }

    public String getVariedad() {
        return variedad;
    }

    public void setVariedad(String variedad) {
        this.variedad = variedad;
    }

    public String getCalibre() {
        return calibre;
    }

    public void setCalibre(String calibre) {
        this.calibre = calibre;
    }

    public LocalDate getFechaCosecha() {
        return fechaCosecha;
    }

    public void setFechaCosecha(LocalDate fechaCosecha) {
        this.fechaCosecha = fechaCosecha;
    }

    public BigDecimal getPesoInicialKg() {
        return pesoInicialKg;
    }

    public void setPesoInicialKg(BigDecimal pesoInicialKg) {
        this.pesoInicialKg = pesoInicialKg;
    }

    public BigDecimal getStockActualKg() {
        return stockActualKg;
    }

    public void setStockActualKg(BigDecimal stockActualKg) {
        this.stockActualKg = stockActualKg;
    }

    public EstadoLote getEstado() {
        return estado;
    }

    public void setEstado(EstadoLote estado) {
        this.estado = estado;
    }

    public String getMotivoInmovilizacion() {
        return motivoInmovilizacion;
    }

    public void setMotivoInmovilizacion(String motivoInmovilizacion) {
        this.motivoInmovilizacion = motivoInmovilizacion;
    }

    public LocalDateTime getFechaUltimaNoConformidad() {
        return fechaUltimaNoConformidad;
    }

    public void setFechaUltimaNoConformidad(LocalDateTime fechaUltimaNoConformidad) {
        this.fechaUltimaNoConformidad = fechaUltimaNoConformidad;
    }
}
