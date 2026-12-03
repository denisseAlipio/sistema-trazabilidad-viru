package com.viru.trazabilidad.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * Entidad TokenRecuperacion (tabla TOKEN_RECUPERACION): enlace de un solo uso
 * para recuperar la contrasena, valido por 30 minutos (CU-02).
 *
 * Relaciones:
 *   - Muchos tokens -> un Usuario (el dueno de la cuenta que se recupera).
 */
@Entity
@Table(name = "token_recuperacion")
public class TokenRecuperacion {

    /** Clave primaria (id_token), generada por Oracle. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_token")
    private Long id;

    /** RELACION (muchos a uno): el usuario que pidio recuperar su contrasena. */
    @ManyToOne
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    // Solo se guarda el resumen SHA-256 del enlace (64 caracteres), nunca el enlace.
    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    /** Momento en que el enlace deja de servir (creacion + 30 minutos). */
    @Column(name = "fecha_expiracion", nullable = false)
    private LocalDateTime fechaExpiracion;

    // true = el enlace ya se uso (o se reemplazo por uno nuevo).
    @Column(name = "usado", nullable = false)
    private boolean usado = false;

    /** Constructor vacio que exige JPA. */
    public TokenRecuperacion() {
    }

    /**
     * Crea un enlace nuevo, todavia sin usar.
     * @param usuario dueno de la cuenta
     * @param tokenHash resumen SHA-256 del enlace (el enlace real no se guarda)
     * @param fechaExpiracion momento en que vence
     */
    public TokenRecuperacion(Usuario usuario, String tokenHash, LocalDateTime fechaExpiracion) {
        this.usuario = usuario;
        this.tokenHash = tokenHash;
        this.fechaExpiracion = fechaExpiracion;
    }

    // ---------------------------------------------------------------
    // Metodos de negocio
    // ---------------------------------------------------------------

    /**
     * Vigente = no se ha usado y todavia no llega la hora de expiracion.
     * @param ahora momento actual
     * @return true si el enlace todavia sirve
     */
    public boolean estaVigente(LocalDateTime ahora) {
        return !usado && ahora.isBefore(fechaExpiracion);
    }

    /** CU-02, postcondicion: el enlace queda inutilizado. */
    public void invalidar() {
        this.usado = true;
    }

    // ---------------------------------------------------------------
    // Metodos get
    // ---------------------------------------------------------------

    public Long getId() {
        return id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public LocalDateTime getFechaExpiracion() {
        return fechaExpiracion;
    }

    public boolean isUsado() {
        return usado;
    }
}
