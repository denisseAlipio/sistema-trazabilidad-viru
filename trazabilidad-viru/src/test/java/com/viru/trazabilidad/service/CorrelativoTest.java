package com.viru.trazabilidad.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Pruebas de Correlativo (no usan Oracle): el siguiente codigo es el mas
 * alto + 1, aunque falten numeros intermedios porque se borraron registros.
 */
class CorrelativoTest {

    @Test
    void sinCodigosPreviosEmpiezaEnUno() {
        assertEquals("OP-2026-00001", Correlativo.siguiente("OP-2026-", null, 5));
        assertEquals("L-2026-0001", Correlativo.siguiente("L-2026-", null, 4));
    }

    @Test
    void tomaElMasAltoYLeSumaUno() {
        assertEquals("MC-2026-00005", Correlativo.siguiente("MC-2026-", "MC-2026-00004", 5));
        assertEquals("L-2026-0113", Correlativo.siguiente("L-2026-", "L-2026-0112", 4));
    }
}
