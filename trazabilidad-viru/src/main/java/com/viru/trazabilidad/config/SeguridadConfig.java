package com.viru.trazabilidad.config;

import com.viru.trazabilidad.model.Bitacora;
import com.viru.trazabilidad.service.AccionesBitacora;
import com.viru.trazabilidad.service.BitacoraService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuracion de seguridad (CU-01, RNF-01): decide en el servidor que rol
 * puede abrir cada URL (/admin, /packing, /calidad, /despacho).
 */
@Configuration
public class SeguridadConfig {

    /** BCrypt: algoritmo con el que se cifran (hash) las contrasenas. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Reglas de seguridad: que URL abre cada rol, pantalla de login y cierre de sesion.
     * @param http objeto de Spring Security donde se configuran las reglas
     * @param loginExitoso que hacer cuando el login es correcto
     * @param loginFallido que hacer cuando el login falla
     * @param bitacoraService para registrar el cierre de sesion
     * @return la cadena de filtros que protege todas las peticiones
     */
    @Bean
    public SecurityFilterChain filtroDeSeguridad(HttpSecurity http,
                                                 ManejadorLoginExitoso loginExitoso,
                                                 ManejadorLoginFallido loginFallido,
                                                 BitacoraService bitacoraService) throws Exception {
        http
            // 1. Permisos por URL (se evaluan de arriba hacia abajo).
            .authorizeHttpRequests(permisos -> permisos
                .requestMatchers("/login", "/recuperar", "/recuperar/**", "/css/**", "/img/**", "/webjars/**", "/error").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMINISTRADOR")
                .requestMatchers("/packing/**").hasRole("SUPERVISOR_PACKING")
                .requestMatchers("/calidad/**").hasRole("TECNICO_CALIDAD")
                .requestMatchers("/despacho/**").hasRole("JEFE_DESPACHO")
                .anyRequest().authenticated())

            // 2. Formulario de inicio de sesion propio (templates/login.html).
            .formLogin(formulario -> formulario
                .loginPage("/login")
                .successHandler(loginExitoso)
                .failureHandler(loginFallido)
                .permitAll())

            // 3. Cierre de sesion: se anota en la bitacora y vuelve al login.
            .logout(salida -> salida
                .logoutUrl("/logout")
                .addLogoutHandler((peticion, respuesta, autenticacion) -> {
                    if (autenticacion != null) {
                        bitacoraService.registrar(AccionesBitacora.CIERRE_SESION, "Usuario", null,
                                "Cierre de sesión", Bitacora.EXITO);
                    }
                })
                .logoutSuccessUrl("/login?salida"))

            // 4. Si un usuario entra a una URL de otro rol: pagina "Acceso denegado".
            .exceptionHandling(errores -> errores.accessDeniedPage("/acceso-denegado"));

        return http.build();
    }
}
