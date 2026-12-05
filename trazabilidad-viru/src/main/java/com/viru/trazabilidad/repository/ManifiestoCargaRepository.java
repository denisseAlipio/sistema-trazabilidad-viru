package com.viru.trazabilidad.repository;

import com.viru.trazabilidad.model.ContenedorReefer;
import com.viru.trazabilidad.model.ManifiestoCarga;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Repositorio de ManifiestoCarga (CU-12). */
public interface ManifiestoCargaRepository extends JpaRepository<ManifiestoCarga, Long> {

    /** RN-04: un contenedor solo puede tener un manifiesto. */
    boolean existsByContenedor(ContenedorReefer contenedor);

    /** Todos los manifiestos, del mas reciente al mas antiguo. */
    List<ManifiestoCarga> findAllByOrderByFechaEmisionDesc();

    /** Codigo de manifiesto mas alto con ese prefijo y largo; sirve para calcular el siguiente correlativo. */
    @Query("select max(x.codigoManifiesto) from ManifiestoCarga x where x.codigoManifiesto like :patron and length(x.codigoManifiesto) = :largo")
    String buscarCodigoMasAlto(@Param("patron") String patron, @Param("largo") int largo);
}
