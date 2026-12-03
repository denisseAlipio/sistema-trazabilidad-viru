package com.viru.trazabilidad.exception;

/**
 * Error de negocio con un mensaje para el usuario (por ejemplo "la cantidad
 * supera el stock"). Si ocurre en una transaccion, esta se deshace.
 */
public class ReglaNegocioException extends RuntimeException {

    /** @param mensaje texto que vera el usuario en la pantalla */
    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
