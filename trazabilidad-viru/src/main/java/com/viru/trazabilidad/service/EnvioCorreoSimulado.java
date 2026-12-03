package com.viru.trazabilidad.service;

import org.springframework.stereotype.Component;

/**
 * Correo SIMULADO (CU-02, paso 2.5): no envia correos reales. Escribe el
 * mensaje con el enlace de recuperacion en la consola del servidor.
 */
@Component
public class EnvioCorreoSimulado {

    /**
     * 2.5 enviarCorreo: "envia" el enlace de recuperacion al correo registrado.
     * @param destinatario correo registrado del usuario
     * @param enlace enlace de recuperacion de un solo uso
     */
    public void enviarCorreo(String destinatario, String enlace) {
        System.out.println();
        System.out.println("==================== CORREO SIMULADO (no se envía) ====================");
        System.out.println("Para:    " + destinatario);
        System.out.println("Asunto:  ViruTrace - Recuperación de contraseña");
        System.out.println("Ingrese al siguiente enlace para crear una nueva contraseña.");
        System.out.println("El enlace vence en " + RecuperacionService.MINUTOS_VIGENCIA
                + " minutos y solo se puede usar una vez:");
        System.out.println(enlace);
        System.out.println("=======================================================================");
        System.out.println();
    }
}
