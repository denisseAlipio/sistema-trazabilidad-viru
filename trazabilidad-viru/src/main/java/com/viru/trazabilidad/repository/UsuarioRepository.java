package com.viru.trazabilidad.repository;

import com.viru.trazabilidad.model.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio de Usuario. Spring Data arma el SQL a partir del nombre del
 * metodo (por ejemplo findByUsername).
 */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    /** Busca al usuario por su nombre de usuario (login). */
    Optional<Usuario> findByUsername(String username);

    /** CU-02, paso 4: busca la cuenta por su correo registrado. */
    Optional<Usuario> findByEmailIgnoreCase(String email);

    /** true si ya existe ese nombre de usuario. */
    boolean existsByUsername(String username);

    /** true si ya existe ese correo. */
    boolean existsByEmail(String email);

    /** Todos los usuarios ordenados por nombre de usuario. */
    List<Usuario> findAllByOrderByUsernameAsc();

    /** Cuantos usuarios estan activos. */
    long countByActivoTrue();
}
