package com.viru.trazabilidad.repository;

import com.viru.trazabilidad.model.Producto;
import com.viru.trazabilidad.model.ProtocoloFrio;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Repositorio de ProtocoloFrio: rangos de frio por producto (CU-13). */
public interface ProtocoloFrioRepository extends JpaRepository<ProtocoloFrio, Long> {

    /** CU-13, paso 2.3: rangos del producto a despachar. */
    Optional<ProtocoloFrio> findByProducto(Producto producto);
}
