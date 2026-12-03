package com.viru.trazabilidad.repository;

import com.viru.trazabilidad.model.ContenedorReefer;
import org.springframework.data.jpa.repository.JpaRepository;

/** Repositorio de ContenedorReefer: parametros registrados en CU-13. */
public interface ContenedorReeferRepository extends JpaRepository<ContenedorReefer, Long> {

    /** El precinto de aduanas no se puede repetir. */
    boolean existsByNumeroPrecinto(String numeroPrecinto);
}
