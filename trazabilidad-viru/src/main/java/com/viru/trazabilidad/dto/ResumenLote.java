package com.viru.trazabilidad.dto;

import com.viru.trazabilidad.model.LoteCosecha;
import java.math.BigDecimal;

/**
 * Un lote con sus valores calculados para el catalogo: kg comprometidos,
 * kg disponibles (CU-05, paso 4) y si ya tiene certificado. No se guardan.
 */
public class ResumenLote {

    /** El lote del catalogo. */
    private final LoteCosecha lote;
    /** Kilos reservados por ordenes Pendiente y En Proceso. */
    private final BigDecimal comprometidoKg;
    /** Kilos que todavia se pueden pedir (stock - comprometido). */
    private final BigDecimal disponibleKg;
    /** true si el lote ya tiene Certificado de Trazabilidad. */
    private final boolean certificado;
    /** true si el lote ya tiene ordenes (entonces ya no se puede editar). */
    private final boolean conOrdenes;

    /**
     * @param lote el lote
     * @param comprometidoKg kilos comprometidos
     * @param disponibleKg kilos disponibles
     * @param certificado si ya esta certificado
     * @param conOrdenes si ya tiene ordenes
     */
    public ResumenLote(LoteCosecha lote, BigDecimal comprometidoKg, BigDecimal disponibleKg,
                       boolean certificado, boolean conOrdenes) {
        this.lote = lote;
        this.comprometidoKg = comprometidoKg;
        this.disponibleKg = disponibleKg;
        this.certificado = certificado;
        this.conOrdenes = conOrdenes;
    }

    /** true si todavia queda stock para generar nuevas ordenes. */
    public boolean isConStock() {
        return disponibleKg.compareTo(BigDecimal.ZERO) > 0;
    }

    public LoteCosecha getLote() {
        return lote;
    }

    public BigDecimal getComprometidoKg() {
        return comprometidoKg;
    }

    public BigDecimal getDisponibleKg() {
        return disponibleKg;
    }

    public boolean isCertificado() {
        return certificado;
    }

    public boolean isConOrdenes() {
        return conOrdenes;
    }
}
