package com.viru.trazabilidad.repository;

import com.viru.trazabilidad.model.TokenRecuperacion;
import com.viru.trazabilidad.model.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Repositorio de TokenRecuperacion: enlaces para recuperar la contrasena (CU-02). */
public interface TokenRecuperacionRepository extends JpaRepository<TokenRecuperacion, Long> {

    /** Se busca por el hash: el enlace original nunca se guarda. */
    Optional<TokenRecuperacion> findByTokenHash(String tokenHash);

    /** Enlaces todavia sin usar de un usuario (se invalidan al pedir uno nuevo). */
    List<TokenRecuperacion> findByUsuarioAndUsadoFalse(Usuario usuario);
}
