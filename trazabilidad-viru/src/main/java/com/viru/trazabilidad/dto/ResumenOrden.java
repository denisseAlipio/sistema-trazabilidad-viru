package com.viru.trazabilidad.dto;

import com.viru.trazabilidad.model.OrdenPacking;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Una orden con sus valores calculados: numero de cajas, peso empacado y
 * saldo restante (CU-03, paso 4).
 */
public class ResumenOrden {

    /** La orden de packing. */
    private final OrdenPacking orden;
    /** Cantidad de cajas o pallets registrados. */
    private final long numeroCajas;
    /** Suma del peso neto de esas cajas, en kilogramos. */
    private final BigDecimal pesoEmpacadoKg;
    /** Kilos que faltan empacar (cantidad de la orden - peso empacado). */
    private final BigDecimal saldoKg;

    /**
     * @param orden la orden
     * @param numeroCajas cajas registradas
     * @param pesoEmpacadoKg peso empacado en kg
     * @param saldoKg saldo restante en kg
     */
    public ResumenOrden(OrdenPacking orden, long numeroCajas, BigDecimal pesoEmpacadoKg, BigDecimal saldoKg) {
        this.orden = orden;
        this.numeroCajas = numeroCajas;
        this.pesoEmpacadoKg = pesoEmpacadoKg;
        this.saldoKg = saldoKg;
    }

    /** Porcentaje empacado de la orden (0 a 100), para la barra de avance. */
    public int getPorcentajeAvance() {
        if (orden.getCantidadKg().compareTo(BigDecimal.ZERO) <= 0) {
            return 0;
        }
        return pesoEmpacadoKg.multiply(new BigDecimal("100"))
                .divide(orden.getCantidadKg(), 0, RoundingMode.DOWN)
                .intValue();
    }

    public OrdenPacking getOrden() {
        return orden;
    }

    public long getNumeroCajas() {
        return numeroCajas;
    }

    public BigDecimal getPesoEmpacadoKg() {
        return pesoEmpacadoKg;
    }

    public BigDecimal getSaldoKg() {
        return saldoKg;
    }
}
