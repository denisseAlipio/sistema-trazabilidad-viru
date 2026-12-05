package com.viru.trazabilidad.service;

/**
 * Arma los codigos correlativos que el sistema asigna solo
 * (lotes L-, ordenes OP-, certificados CT- y manifiestos MC-).
 *
 * Regla: toma el numero MAS ALTO ya usado con ese prefijo y le suma 1.
 * Asi, aunque se borren registros, nunca se repite un codigo existente
 * (con "cantidad de registros + 1" si se repetiria).
 *
 * Relaciones: la usan LoteService, PackingService, CertificacionService y
 * DespachoService, que le pasan el codigo mas alto leido de su repositorio.
 */
final class Correlativo {

    private Correlativo() {
        // Solo tiene metodos estaticos.
    }

    /**
     * Calcula el siguiente codigo.
     * Ejemplo: prefijo "OP-2026-", codigoMasAlto "OP-2026-00014", 5 cifras -> "OP-2026-00015".
     * @param prefijo inicio fijo del codigo, con el anio (por ejemplo "OP-2026-")
     * @param codigoMasAlto codigo mas alto que ya existe con ese prefijo (null si no hay ninguno)
     * @param cifras cantidad de cifras del numero (se completa con ceros a la izquierda)
     * @return el siguiente codigo libre
     */
    static String siguiente(String prefijo, String codigoMasAlto, int cifras) {
        long numero = 1;
        if (codigoMasAlto != null) {
            try {
                numero = Long.parseLong(codigoMasAlto.substring(prefijo.length())) + 1;
            } catch (NumberFormatException | IndexOutOfBoundsException e) {
                throw new IllegalStateException("No se pudo calcular el siguiente código a partir de " + codigoMasAlto);
            }
        }
        return prefijo + String.format("%0" + cifras + "d", numero);
    }

    /**
     * Patron para buscar en Oracle los codigos de un prefijo (por ejemplo "OP-2026-%").
     * @param prefijo inicio fijo del codigo
     * @return el patron para el LIKE de la consulta
     */
    static String patron(String prefijo) {
        return prefijo + "%";
    }
}
