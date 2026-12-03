package com.viru.trazabilidad.service;

import com.viru.trazabilidad.exception.ReglaNegocioException;
import com.viru.trazabilidad.model.Bitacora;
import com.viru.trazabilidad.model.TokenRecuperacion;
import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.repository.TokenRecuperacionRepository;
import com.viru.trazabilidad.repository.UsuarioRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Servicio de CU-02 Recuperar Contrasena: valida el correo, genera un
 * enlace de un solo uso (30 minutos) y actualiza la contrasena.
 */
@Service
public class RecuperacionService {

    /** CU-02, paso 5: vigencia del enlace. */
    public static final int MINUTOS_VIGENCIA = 30;

    /** Mensaje de los flujos 6.1 (enlace vencido o ya usado), texto del informe. */
    private static final String MSG_ENLACE_VENCIDO = "El enlace de recuperación ha expirado. Solicite uno nuevo";

    /** Dependencias: Spring las entrega por el constructor. */
    private final UsuarioRepository usuarioRepository;
    private final TokenRecuperacionRepository tokenRepository;
    private final UsuarioService usuarioService;
    private final EnvioCorreoSimulado envioCorreo;
    private final PasswordEncoder passwordEncoder;
    private final BitacoraService bitacoraService;
    private final SecureRandom azar = new SecureRandom();

    /**
     * @param usuarioRepository acceso a la tabla USUARIO
     * @param tokenRepository acceso a la tabla TOKEN_RECUPERACION
     * @param usuarioService politica de contrasenas
     * @param envioCorreo correo simulado (consola)
     * @param passwordEncoder BCrypt
     * @param bitacoraService para registrar cada operacion
     */
    public RecuperacionService(UsuarioRepository usuarioRepository, TokenRecuperacionRepository tokenRepository,
                               UsuarioService usuarioService, EnvioCorreoSimulado envioCorreo,
                               PasswordEncoder passwordEncoder, BitacoraService bitacoraService) {
        this.usuarioRepository = usuarioRepository;
        this.tokenRepository = tokenRepository;
        this.usuarioService = usuarioService;
        this.envioCorreo = envioCorreo;
        this.passwordEncoder = passwordEncoder;
        this.bitacoraService = bitacoraService;
    }

    // =================================================================
    // Pasos 2.1 a 2.6: solicitar el enlace
    // =================================================================

    /**
     * 2.1 validarCorreo: el correo debe pertenecer a una cuenta activa (CU-02, paso 4).
     * @param correo correo escrito por el usuario
     * @param urlBase direccion del sitio, para armar el enlace
     */
    @Transactional
    public void validarCorreo(String correo, String urlBase) {
        String email = (correo == null) ? "" : correo.trim();
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(email).orElse(null);    // 2.2 buscarPorCorreo
        if (usuario == null || !usuario.isActivo()) {
            // Flujo 4.1 (texto del informe)
            throw new ReglaNegocioException("El correo ingresado no está asociado a ninguna cuenta");
        }
        generarToken(usuario, urlBase);                                                     // 2.3
    }

    /**
     * 2.3 generarToken: crea el enlace, guarda solo su hash (2.4) y lo envia (2.5).
     * @param usuario dueno de la cuenta
     * @param urlBase direccion del sitio, para armar el enlace
     */
    void generarToken(Usuario usuario, String urlBase) {
        // Un enlace anterior que no se uso deja de servir: solo vale el ultimo.
        List<TokenRecuperacion> anteriores = tokenRepository.findByUsuarioAndUsadoFalse(usuario);
        for (TokenRecuperacion anterior : anteriores) {
            anterior.invalidar();
            tokenRepository.save(anterior);
        }

        // 32 bytes al azar = un token imposible de adivinar.
        byte[] bytes = new byte[32];
        azar.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        TokenRecuperacion registro = new TokenRecuperacion(usuario, resumir(token),
                LocalDateTime.now().plusMinutes(MINUTOS_VIGENCIA));
        tokenRepository.save(registro);                                                     // 2.4 guardar

        envioCorreo.enviarCorreo(usuario.getEmail(), urlBase + "/recuperar/nueva?token=" + token);   // 2.5
        bitacoraService.registrarDeUsuario(usuario, AccionesBitacora.RECUPERACION_SOLICITADA, "Usuario",
                usuario.getId(), "Enlace de recuperación de contraseña enviado (correo simulado)", Bitacora.EXITO);
    }

    // =================================================================
    // Pasos 3.1 a 3.3: abrir el enlace
    // =================================================================

    /**
     * 3.1 validarToken: el enlace debe existir, no estar usado y no haber vencido.
     * @param token texto del enlace
     * @return el registro del enlace, si esta vigente
     */
    public TokenRecuperacion validarToken(String token) {
        if (token == null || token.isBlank()) {
            throw new ReglaNegocioException(MSG_ENLACE_VENCIDO);
        }
        TokenRecuperacion registro = tokenRepository.findByTokenHash(resumir(token)).orElse(null);  // 3.2
        if (registro == null || !registro.estaVigente(LocalDateTime.now())) {
            // Flujo 6.1 (texto del informe)
            throw new ReglaNegocioException(MSG_ENLACE_VENCIDO);
        }
        return registro;
    }

    // =================================================================
    // Pasos 4.1 a 4.7: guardar la nueva contrasena
    // =================================================================

    /**
     * 4.1 validarPolitica y 4.2 actualizarContrasena (CU-02, pasos 8 a 10).
     * Se vuelve a validar el enlace dentro de la transaccion.
     * @param token texto del enlace
     * @param clave nueva contrasena
     * @param confirmacion la misma contrasena repetida
     */
    @Transactional
    public void actualizarContrasena(String token, String clave, String confirmacion) {
        TokenRecuperacion registro = validarToken(token);
        if (clave == null || !clave.equals(confirmacion)) {
            throw new ReglaNegocioException("La contraseña y su confirmación no coinciden.");
        }
        List<String> faltantes = usuarioService.criteriosIncumplidos(clave);               // 4.1
        if (!faltantes.isEmpty()) {
            // Flujo 9.1: se muestran los criterios incumplidos.
            throw new ReglaNegocioException("La contraseña no cumple la política de seguridad. Falta: "
                    + String.join(", ", faltantes) + ".");
        }

        Usuario usuario = registro.getUsuario();
        usuario.cambiarClave(passwordEncoder.encode(clave));                                // 4.3
        usuarioRepository.save(usuario);
        registro.invalidar();                                                               // 4.4
        tokenRepository.save(registro);

        bitacoraService.registrarDeUsuario(usuario, AccionesBitacora.CONTRASENA_RECUPERADA, "Usuario",
                usuario.getId(), "Contraseña actualizada mediante el enlace de recuperación", Bitacora.EXITO);   // 4.5
    }

    /**
     * Resumen SHA-256 del token en hexadecimal (64 caracteres). Es lo unico que se guarda.
     * @param token texto del enlace
     * @return resumen SHA-256 en hexadecimal
     */
    private String resumir(String token) {
        try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(sha256.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 no disponible", error);
        }
    }
}
