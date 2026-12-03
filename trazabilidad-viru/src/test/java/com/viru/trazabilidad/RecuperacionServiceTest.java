package com.viru.trazabilidad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;

import com.viru.trazabilidad.exception.ReglaNegocioException;
import com.viru.trazabilidad.model.TokenRecuperacion;
import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.model.enums.Rol;
import com.viru.trazabilidad.service.BitacoraService;
import com.viru.trazabilidad.service.EnvioCorreoSimulado;
import com.viru.trazabilidad.service.RecuperacionService;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pruebas de CU-02 Recuperar Contrasena. El correo simulado se reemplaza por
 * un doble para leer el enlace; cada prueba hace rollback.
 */
@SpringBootTest
@Transactional
class RecuperacionServiceTest {

    private static final String URL_BASE = "http://localhost:8080";

    @Autowired
    private RecuperacionService recuperacionService;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private DatosDePrueba datos;

    @MockitoBean
    private BitacoraService bitacoraService;
    @MockitoBean
    private EnvioCorreoSimulado envioCorreo;

    /** Pide el enlace para el usuario y devuelve el token que llego en el "correo". */
    private String pedirEnlace(Usuario usuario) {
        recuperacionService.validarCorreo(usuario.getEmail(), URL_BASE);
        ArgumentCaptor<String> enlace = ArgumentCaptor.forClass(String.class);
        verify(envioCorreo, atLeastOnce()).enviarCorreo(anyString(), enlace.capture());
        String ultimo = enlace.getValue();
        assertTrue(ultimo.startsWith(URL_BASE + "/recuperar/nueva?token="));
        return ultimo.substring(ultimo.indexOf("token=") + "token=".length());
    }

    @Test
    void correoNoRegistradoMuestraElMensajeDelInforme() {
        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> recuperacionService.validarCorreo("nadie@virutrace.test", URL_BASE));
        assertEquals("El correo ingresado no está asociado a ninguna cuenta", error.getMessage());
    }

    @Test
    void enlaceValidoPermiteCambiarLaContrasenaUnaSolaVez() {
        Usuario usuario = datos.crearUsuario(Rol.TECNICO_CALIDAD);
        String token = pedirEnlace(usuario);
        recuperacionService.validarToken(token);

        // Flujo 9.1: una contrasena debil se rechaza y el enlace sigue sirviendo.
        assertThrows(ReglaNegocioException.class,
                () -> recuperacionService.actualizarContrasena(token, "debil", "debil"));
        // La confirmacion debe coincidir.
        assertThrows(ReglaNegocioException.class,
                () -> recuperacionService.actualizarContrasena(token, "Prueba#2026x", "Prueba#2026y"));

        recuperacionService.actualizarContrasena(token, "Prueba#2026x", "Prueba#2026x");
        assertTrue(passwordEncoder.matches("Prueba#2026x", usuario.getPasswordHash()));

        // Flujo 6.1: el enlace ya usado no vuelve a servir.
        assertThrows(ReglaNegocioException.class, () -> recuperacionService.validarToken(token));
    }

    @Test
    void unEnlaceNuevoAnulaElAnterior() {
        Usuario usuario = datos.crearUsuario(Rol.JEFE_DESPACHO);
        String primero = pedirEnlace(usuario);
        String segundo = pedirEnlace(usuario);

        assertThrows(ReglaNegocioException.class, () -> recuperacionService.validarToken(primero));
        recuperacionService.validarToken(segundo);
        assertThrows(ReglaNegocioException.class, () -> recuperacionService.validarToken("token-inventado"));
    }

    @Test
    void elEnlaceVenceALos30Minutos() {
        LocalDateTime ahora = LocalDateTime.now();
        TokenRecuperacion token = new TokenRecuperacion(null, "hash", ahora.plusMinutes(RecuperacionService.MINUTOS_VIGENCIA));

        assertTrue(token.estaVigente(ahora.plusMinutes(29)));
        assertFalse(token.estaVigente(ahora.plusMinutes(31)));
    }
}
