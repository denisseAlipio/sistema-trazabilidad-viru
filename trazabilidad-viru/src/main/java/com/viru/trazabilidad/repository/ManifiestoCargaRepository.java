package com.viru.trazabilidad.repository;

import com.viru.trazabilidad.model.ContenedorReefer;
import com.viru.trazabilidad.model.ManifiestoCarga;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Repositorio de ManifiestoCarga (CU-12). */
public interface ManifiestoCargaRepository extends JpaRepository<ManifiestoCarga, Long> {

    /** RN-04: un contenedor solo puede tener un manifiesto. */
    boolean existsByContenedor(ContenedorReefer contenedor);

    /** Todos los manifiestos, del mas reciente al mas antiguo. */
    List<ManifiestoCarga> findAllByOrderByFechaEmisionDesc();
}
