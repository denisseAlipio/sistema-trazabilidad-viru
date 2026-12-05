package com.viru.trazabilidad.config;

import com.viru.trazabilidad.model.enums.Rol;
import com.viru.trazabilidad.repository.UsuarioRepository;
import com.viru.trazabilidad.service.UsuarioService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crea los cuatro usuarios de DEMOSTRACION (uno por rol) la primera vez que
 * arranca el sistema con la tabla USUARIO vacia.
 *
 * Los productos, lotes, ordenes y demas datos ficticios ya no se crean aqui:
 * los carga CargaDatosEjemplo, que usa los servicios del sistema.
 *
 * Relaciones: usa UsuarioService (politica de contrasenas y hash BCrypt) y
 * UsuarioRepository (para saber si ya hay usuarios).
 */
@Component
@Order(2)
public class CargaDatosIniciales implements CommandLineRunner {

    // Dependencias: Spring las entrega por el constructor.
    private final UsuarioRepository usuarioRepository;
    private final UsuarioService usuarioService;

    /**
     * Clave inicial de los usuarios de demostracion. Viene de la variable de
     * entorno VIRUTRACE_DEMO_CLAVE (ver application.properties); si no existe,
     * llega vacia y no se crean usuarios.
     */
    @Value("${virutrace.demo.clave-inicial:}")
    private String claveInicialDemo;

    /**
     * INYECCION DE DEPENDENCIAS por constructor: nosotros no hacemos "new".
     * Spring ve que el constructor pide estos objetos y los entrega listos.
     * @param usuarioRepository acceso a la tabla USUARIO
     * @param usuarioService para crear los usuarios demo con la politica de contrasenas
     */
    public CargaDatosIniciales(UsuarioRepository usuarioRepository, UsuarioService usuarioService) {
        this.usuarioRepository = usuarioRepository;
        this.usuarioService = usuarioService;
    }

    /**
     * @Transactional: todo lo que hace el metodo es UNA sola transaccion.
     * Si algo falla a la mitad, Oracle deshace todo (rollback).
     * @param args argumentos de arranque (no se usan)
     */
    @Override
    @Transactional
    public void run(String... args) {
        cargarUsuariosDemo();
    }

    /** Un usuario de demostracion por cada rol del sistema (RF-14). */
    private void cargarUsuariosDemo() {
        if (usuarioRepository.count() > 0) {
            return;
        }
        // Sin clave configurada (o con una clave debil) no se crea ningun usuario:
        // asi nunca existe una cuenta con una clave conocida o escrita en el codigo.
        if (!usuarioService.validarPolitica(claveInicialDemo)) {
            System.out.println("[ViruTrace] No se crearon usuarios de demostracion: defina la variable de "
                    + "entorno VIRUTRACE_DEMO_CLAVE con una clave que cumpla la politica (minimo 8 caracteres, "
                    + "una mayuscula, un numero y un caracter especial) y reinicie.");
            return;
        }
        // La clave NO se guarda: UsuarioService la convierte en un hash BCrypt.
        usuarioService.crearUsuario("admin.demo", "admin.demo@virutrace.test",
                "Usuario Demo", "Administrador", Rol.ADMINISTRADOR, claveInicialDemo);
        usuarioService.crearUsuario("supervisor.demo", "supervisor.demo@virutrace.test",
                "Usuario Demo", "Supervisor", Rol.SUPERVISOR_PACKING, claveInicialDemo);
        usuarioService.crearUsuario("calidad.demo", "calidad.demo@virutrace.test",
                "Usuario Demo", "Calidad", Rol.TECNICO_CALIDAD, claveInicialDemo);
        usuarioService.crearUsuario("despacho.demo", "despacho.demo@virutrace.test",
                "Usuario Demo", "Despacho", Rol.JEFE_DESPACHO, claveInicialDemo);

        System.out.println("[ViruTrace] Usuarios de demostracion creados: admin.demo, supervisor.demo, "
                + "calidad.demo y despacho.demo (clave inicial: variable VIRUTRACE_DEMO_CLAVE).");
    }
}
