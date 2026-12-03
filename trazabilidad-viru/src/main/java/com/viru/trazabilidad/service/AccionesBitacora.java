package com.viru.trazabilidad.service;

/**
 * Lista de las acciones que se registran en la bitacora.
 * Se usan constantes para no escribir el texto a mano cada vez
 * (asi se evitan errores de tipeo).
 */
public final class AccionesBitacora {

    private AccionesBitacora() {
    }

    // Acceso (CU-01)
    public static final String INICIO_SESION = "INICIO_SESION";
    public static final String INICIO_SESION_FALLIDO = "INICIO_SESION_FALLIDO";
    public static final String CUENTA_BLOQUEADA = "CUENTA_BLOQUEADA";
    public static final String CIERRE_SESION = "CIERRE_SESION";

    // Usuarios (RF-14)
    public static final String USUARIO_CREADO = "USUARIO_CREADO";
    public static final String USUARIO_ACTUALIZADO = "USUARIO_ACTUALIZADO";
    public static final String USUARIO_ESTADO = "USUARIO_ESTADO";
    public static final String USUARIO_DESBLOQUEADO = "USUARIO_DESBLOQUEADO";
    public static final String CONTRASENA_CAMBIADA = "CONTRASENA_CAMBIADA";

    // Datos maestros
    public static final String PRODUCTO_REGISTRADO = "PRODUCTO_REGISTRADO";
    public static final String PRODUCTO_ACTUALIZADO = "PRODUCTO_ACTUALIZADO";
    public static final String LOTE_REGISTRADO = "LOTE_REGISTRADO";
    public static final String LOTE_ACTUALIZADO = "LOTE_ACTUALIZADO";

    // Packing (CU-03 a CU-07)
    public static final String ORDEN_GENERADA = "ORDEN_GENERADA";
    public static final String CAJA_REGISTRADA = "CAJA_REGISTRADA";
    public static final String ERROR_CODIGO_TRAZABILIDAD = "ERROR_CODIGO_TRAZABILIDAD";
    public static final String ORDEN_COMPLETADA = "ORDEN_COMPLETADA";
    public static final String DESCUENTO_INVENTARIO = "DESCUENTO_INVENTARIO";
    public static final String INCONSISTENCIA_INVENTARIO = "INCONSISTENCIA_INVENTARIO";

    // Certificacion (CU-09 a CU-11)
    public static final String VALIDACION_SENASA = "VALIDACION_SENASA";
    public static final String CERTIFICADO_EMITIDO = "CERTIFICADO_EMITIDO";
    public static final String CERTIFICACION_NO_CONCLUIDA = "CERTIFICACION_NO_CONCLUIDA";
    public static final String LOTE_INMOVILIZADO = "LOTE_INMOVILIZADO";
    public static final String INMOVILIZACION_LEVANTADA = "INMOVILIZACION_LEVANTADA";

    // Despacho Reefer (CU-12, CU-13)
    public static final String PROTOCOLO_FRIO_ACTUALIZADO = "PROTOCOLO_FRIO_ACTUALIZADO";
    public static final String PARAMETROS_REEFER_REGISTRADOS = "PARAMETROS_REEFER_REGISTRADOS";
    public static final String VIGENCIA_CONSULTADA = "VIGENCIA_CONSULTADA";
    public static final String MANIFIESTO_EMITIDO = "MANIFIESTO_EMITIDO";

    // Recuperacion de contrasena (CU-02)
    public static final String RECUPERACION_SOLICITADA = "RECUPERACION_SOLICITADA";
    public static final String CONTRASENA_RECUPERADA = "CONTRASENA_RECUPERADA";
}
