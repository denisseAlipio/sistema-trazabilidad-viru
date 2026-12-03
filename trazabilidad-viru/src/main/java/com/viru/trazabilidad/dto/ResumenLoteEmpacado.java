package com.viru.trazabilidad.dto;

import com.viru.trazabilidad.model.LoteCosecha;
import java.math.BigDecimal;

/**
 * Resumen de un lote para la certificacion (CU-09, paso 4): el lote, el
 * numero de cajas de sus ordenes completadas y el peso total de esas cajas.
 */
public class ResumenLoteEmpacado {

    /** El lote. */
    private final LoteCosecha lote;
    /** Cantidad de cajas empacadas del lote. */
    private final int numeroCajas;
    /** Peso total de esas cajas, en kilogramos. */
    private final BigDecimal pesoTotalKg;

    /**
     * @param lote el lote
     * @param numeroCajas cajas empacadas
     * @param pesoTotalKg peso total en kg
     */
    public ResumenLoteEmpacado(LoteCosecha lote, int numeroCajas, BigDecimal pesoTotalKg) {
        this.lote = lote;
        this.numeroCajas = numeroCajas;
        this.pesoTotalKg = pesoTotalKg;
    }

    public LoteCosecha getLote() {
        return lote;
    }

    public int getNumeroCajas() {
        return numeroCajas;
    }

    public BigDecimal getPesoTotalKg() {
        return pesoTotalKg;
    }
}
