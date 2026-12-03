package com.viru.trazabilidad.repository;

import com.viru.trazabilidad.model.Producto;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio de Producto. Al heredar de JpaRepository ya tiene save,
 * findAll, findById y count sin escribir SQL.
 */
public interface ProductoRepository extends JpaRepository<Producto, Long> {

    /** Todos los productos ordenados por nombre. */
    List<Producto> findAllByOrderByNombreAsc();

    /** Hay algun producto con ese nombre? (sin distinguir mayusculas) */
    boolean existsByNombreIgnoreCase(String nombre);
}
