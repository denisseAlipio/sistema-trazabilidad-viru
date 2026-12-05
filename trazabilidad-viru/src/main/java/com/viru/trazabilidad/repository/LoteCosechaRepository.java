package com.viru.trazabilidad.repository;

import com.viru.trazabilidad.model.LoteCosecha;
import com.viru.trazabilidad.model.ManifiestoCarga;
import com.viru.trazabilidad.model.Producto;
import com.viru.trazabilidad.model.enums.EstadoLote;
import com.viru.trazabilidad.model.enums.EstadoOrden;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repositorio de LoteCosecha (Catalogo de Lotes): consultas por nombre de
 * metodo y algunas escritas en JPQL con @Query.
 */
public interface LoteCosechaRepository extends JpaRepository<LoteCosecha, Long> {

    /** Todos los lotes ordenados por codigo. */
    List<LoteCosecha> findAllByOrderByCodigoLoteAsc();

    /** Lotes en un estado, ordenados por codigo. */
    List<LoteCosecha> findByEstadoOrderByCodigoLoteAsc(EstadoLote estado);

    /** Cuantos lotes hay en un estado. */
    long countByEstado(EstadoLote estado);

    /** true si ya existe un lote con ese codigo. */
    boolean existsByCodigoLote(String codigoLote);

    /** true si algun lote usa ese producto (entonces el producto no se puede borrar). */
    boolean existsByProducto(Producto producto);

    /** Lotes que salieron en un Manifiesto de Carga (CU-12). */
    List<LoteCosecha> findByManifiestoOrderByCodigoLoteAsc(ManifiestoCarga manifiesto);

    /**
     * CU-09, paso 2: "lotes con ordenes completadas que aun no han sido
     * certificados, incluidos los lotes inmovilizados pendientes de revalidacion".
     */
    @Query("select l from LoteCosecha l "
            + "where exists (select o from OrdenPacking o where o.lote = l and o.estado = :completado) "
            + "and not exists (select c from CertificadoTrazabilidad c where c.lote = l) "
            + "order by l.codigoLote")
    List<LoteCosecha> buscarPendientesDeCertificacion(@Param("completado") EstadoOrden completado);

    /** Lotes que ya tienen Certificado de Trazabilidad y estan en el estado indicado. */
    @Query("select c.lote from CertificadoTrazabilidad c "
            + "where c.lote.estado = :estado order by c.fechaEmision desc")
    List<LoteCosecha> buscarCertificados(@Param("estado") EstadoLote estado);

    /** Codigo de lote mas alto con ese prefijo y largo; sirve para calcular el siguiente correlativo. */
    @Query("select max(x.codigoLote) from LoteCosecha x where x.codigoLote like :patron and length(x.codigoLote) = :largo")
    String buscarCodigoMasAlto(@Param("patron") String patron, @Param("largo") int largo);
}
