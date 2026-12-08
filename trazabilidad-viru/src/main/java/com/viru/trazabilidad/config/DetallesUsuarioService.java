package com.viru.trazabilidad.config;

import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.service.UsuarioService;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Puente entre Spring Security y la tabla USUARIO (CU-01, paso 5): busca al
 * usuario en Oracle y entrega su hash de contrasena, su rol y su estado.
 */
@Service
public class DetallesUsuarioService implements UserDetailsService {

    /** Servicio de usuarios (lo entrega Spring). */
    private final UsuarioService usuarioService;

    /**
     * Spring entrega el servicio de usuarios (inyeccion por constructor).
     * @param usuarioService para buscar al usuario en Oracle
     */
    public DetallesUsuarioService(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    /**
     * Spring Security llama a este metodo al presionar "Iniciar Sesion".
     * @param username nombre de usuario escrito en el formulario
     * @return los datos que Spring necesita: hash de la contrasena, rol, activo y bloqueado
     * @throws UsernameNotFoundException si el usuario no existe
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // [SECUENCIA CU-01 · 1.1] validarCredenciales(usuario, clave) → Spring Security llama aqui y
        // despues compara la clave escrita con el hash BCrypt guardado
        // [SECUENCIA CU-01 · 1.2] buscarPorUsuario(usuario) → SELECT en USUARIO
        Usuario usuario = usuarioService.buscarPorUsername(username);
        if (usuario == null) {
            throw new UsernameNotFoundException("Usuario no encontrado");
        }
        // [SECUENCIA CU-01 · 1.3] controlarIntentos(u) → si la cuenta esta bloqueada, no puede entrar
        return User.withUsername(usuario.getUsername())
                .password(usuario.getPasswordHash())
                .roles(usuario.getRol().name())          // genera la autoridad ROLE_<ROL>
                .disabled(!usuario.isActivo())
                .accountLocked(usuario.estaBloqueado())  // CU-01, flujo 5.2
                .build();
    }
}
