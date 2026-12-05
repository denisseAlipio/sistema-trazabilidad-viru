package com.viru.trazabilidad.repository;

import com.viru.trazabilidad.model.LoteCosecha;
import com.viru.trazabilidad.model.OrdenPacking;
import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.model.enums.EstadoOrden;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** REPOSITORIO de OrdenPacking. */
public interface OrdenPackingRepository extends JpaRepository<OrdenPacking, Long> {

    /** Todas las ordenes de un supervisor, de la mas nueva a la mas antigua. */
    List<OrdenPacking> findBySupervisorOrderByFechaCreacionDesc(Usuario supervisor);

    /** Ordenes de un supervisor en un estado, de la mas reciente a la mas antigua. */
    List<OrdenPacking> findBySupervisorAndEstadoOrderByFechaCreacionDesc(Usuario supervisor, EstadoOrden estado);

    /** CU-03, paso 2: ordenes Pendiente o En Proceso del supervisor, sin las bloqueadas. */
    List<OrdenPacking> findBySupervisorAndEstadoInAndBloqueadaFalseOrderByFechaCreacionDesc(
            Usuario supervisor, List<EstadoOrden> estados);

    /** Ordenes de un lote que estan en alguno de los estados indicados. */
    List<OrdenPacking> findByLoteAndEstadoIn(LoteCosecha lote, List<EstadoOrden> estados);

    /** Cuantas ordenes hay en un estado. */
    long countByEstado(EstadoOrden estado);

    /** Cuantas ordenes de un supervisor hay en un estado. */
    long countBySupervisorAndEstado(Usuario supervisor, EstadoOrden estado);

    /** true si el lote ya tiene alguna orden (entonces no se puede editar). */
    boolean existsByLote(LoteCosecha lote);

    /**
     * CU-05, paso 4: suma de las cantidades de las ordenes de un lote en los
     * estados indicados (la "cantidad comprometida").
     * Devuelve null si no hay ninguna orden: el servicio lo convierte en 0.
     */
    @Query("select sum(o.cantidadKg) from OrdenPacking o where o.lote = :lote and o.estado in :estados")
    BigDecimal sumarCantidadPorLote(@Param("lote") LoteCosecha lote, @Param("estados") List<EstadoOrden> estados);

    /** Codigo de orden mas alto con ese prefijo y largo; sirve para calcular el siguiente correlativo. */
    @Query("select max(x.codigoOrden) from OrdenPacking x where x.codigoOrden like :patron and length(x.codigoOrden) = :largo")
    String buscarCodigoMasAlto(@Param("patron") String patron, @Param("largo") int largo);
}
