package com.viru.trazabilidad.model;

import com.viru.trazabilidad.model.enums.Rol;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * Entidad Usuario (tabla USUARIO): persona que inicia sesion con un rol.
 * La contrasena nunca se guarda tal cual, solo su hash BCrypt.
 *
 * Relaciones:
 *   - Un usuario aparece en muchas tablas como responsable: ORDEN_PACKING
 *     (supervisor), CAJA, CERTIFICADO_TRAZABILIDAD (tecnico), MANIFIESTO_CARGA
 *     (jefe de despacho), BITACORA y TOKEN_RECUPERACION.
 */
@Entity
@Table(name = "usuario")
public class Usuario {

    /** CU-01: intentos permitidos y minutos de bloqueo. */
    public static final int MAX_INTENTOS = 3;
    /** CU-01: minutos que la cuenta queda bloqueada tras 3 intentos fallidos. */
    public static final int MINUTOS_BLOQUEO = 15;

    /** Clave primaria (id_usuario), generada por Oracle. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private Long id;

    /** Nombre de usuario con el que inicia sesion (unico). */
    @Column(name = "username", nullable = false, unique = true, length = 50)
    private String username;

    /** Correo registrado; se usa para recuperar la contrasena (CU-02). Unico. */
    @Column(name = "email", nullable = false, unique = true, length = 120)
    private String email;

    /** Nombres de la persona. */
    @Column(name = "nombres", nullable = false, length = 80)
    private String nombres;

    /** Apellidos de la persona. */
    @Column(name = "apellidos", nullable = false, length = 80)
    private String apellidos;

    /** Hash BCrypt de la contrasena (60 caracteres). */
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    /** Rol del usuario; decide que modulos puede abrir (enum Rol). */
    @Enumerated(EnumType.STRING)
    @Column(name = "rol", nullable = false, length = 20)
    private Rol rol;

    /** false = el Administrador desactivo la cuenta y no puede ingresar. */
    @Column(name = "activo", nullable = false)
    private boolean activo = true;

    /** Intentos de inicio de sesion fallidos consecutivos (CU-01, flujo 5.1). */
    @Column(name = "intentos_fallidos", nullable = false)
    private int intentosFallidos = 0;

    /** Si tiene fecha futura, la cuenta esta bloqueada hasta ese momento. */
    @Column(name = "bloqueado_hasta")
    private LocalDateTime bloqueadoHasta;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    /** Constructor vacio que exige JPA. */
    public Usuario() {
    }

    // ---------------------------------------------------------------
    // Metodos de negocio
    // ---------------------------------------------------------------

    /** La cuenta esta bloqueada si la fecha de bloqueo todavia no ha pasado. */
    public boolean estaBloqueado() {
        return bloqueadoHasta != null && LocalDateTime.now().isBefore(bloqueadoHasta);
    }

    /** CU-01, flujo 5.1: suma un intento fallido; al tercero bloquea la cuenta 15 minutos. */
    public void registrarIntentoFallido() {
        // Si tenia un bloqueo que ya vencio, la cuenta empieza de cero.
        if (bloqueadoHasta != null && !estaBloqueado()) {
            reiniciarIntentos();
        }
        intentosFallidos++;
        if (intentosFallidos >= MAX_INTENTOS) {
            bloqueadoHasta = LocalDateTime.now().plusMinutes(MINUTOS_BLOQUEO);
        }
    }

    /** Tras un ingreso correcto (o un desbloqueo) el contador vuelve a cero. */
    public void reiniciarIntentos() {
        intentosFallidos = 0;
        bloqueadoHasta = null;
    }

    /**
     * CU-02, paso 10: guarda el hash BCrypt de la nueva contrasena.
     * @param hash contrasena ya cifrada con BCrypt
     */
    public void cambiarClave(String hash) {
        this.passwordHash = hash;
    }

    public String getNombreCompleto() {
        return nombres + " " + apellidos;
    }

    // ---------------------------------------------------------------
    // Metodos get y set
    // ---------------------------------------------------------------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getNombres() {
        return nombres;
    }

    public void setNombres(String nombres) {
        this.nombres = nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Rol getRol() {
        return rol;
    }

    public void setRol(Rol rol) {
        this.rol = rol;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public int getIntentosFallidos() {
        return intentosFallidos;
    }

    public void setIntentosFallidos(int intentosFallidos) {
        this.intentosFallidos = intentosFallidos;
    }

    public LocalDateTime getBloqueadoHasta() {
        return bloqueadoHasta;
    }

    public void setBloqueadoHasta(LocalDateTime bloqueadoHasta) {
        this.bloqueadoHasta = bloqueadoHasta;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }
}
