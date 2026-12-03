package com.viru.trazabilidad.dto;

import java.math.BigDecimal;

/** Fila del resumen "stock por producto" del panel del Supervisor. */
public class StockProducto {

    /** Nombre del producto. */
    private final String nombreProducto;
    /** Cantidad de lotes habilitados de ese producto. */
    private final int numeroLotes;
    /** Kilos disponibles sumando esos lotes. */
    private final BigDecimal disponibleKg;

    /**
     * @param nombreProducto nombre del producto
     * @param numeroLotes lotes habilitados
     * @param disponibleKg kilos disponibles
     */
    public StockProducto(String nombreProducto, int numeroLotes, BigDecimal disponibleKg) {
        this.nombreProducto = nombreProducto;
        this.numeroLotes = numeroLotes;
        this.disponibleKg = disponibleKg;
    }

    public String getNombreProducto() {
        return nombreProducto;
    }

    public int getNumeroLotes() {
        return numeroLotes;
    }

    public BigDecimal getDisponibleKg() {
        return disponibleKg;
    }
}
