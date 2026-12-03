package com.viru.trazabilidad.repository;

import com.viru.trazabilidad.model.Caja;
import com.viru.trazabilidad.model.CertificadoTrazabilidad;
import com.viru.trazabilidad.model.LoteCosecha;
import com.viru.trazabilidad.model.OrdenPacking;
import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.model.enums.EstadoOrden;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** REPOSITORIO de Caja (el "Registro de Cajas"). */
public interface CajaRepository extends JpaRepository<Caja, Long> {

    /** CU-04, paso 4: el codigo ya existe en el Registro de Cajas? */
    boolean existsByCodigoTrazabilidad(String codigoTrazabilidad);

    /** CU-08, paso 4: busca una caja por su codigo. */
    Optional<Caja> findByCodigoTrazabilidad(String codigoTrazabilidad);

    /** Cajas de una orden, de la mas antigua a la mas nueva. */
    List<Caja> findByOrdenOrderByFechaHoraRegistroAsc(OrdenPacking orden);

    /** Cuantas cajas tiene una orden. */
    long countByOrden(OrdenPacking orden);

    /** Cuantas cajas registro un usuario (indicador del panel). */
    long countByUsuarioRegistro(Usuario usuario);

    /** Cajas amparadas por un certificado. */
    List<Caja> findByCertificadoOrderByCodigoTrazabilidadAsc(CertificadoTrazabilidad certificado);

    /** Cuantas cajas ya estan amparadas por un certificado. */
    long countByCertificadoIsNotNull();

    /** Suma del peso neto de las cajas de una orden (null si no tiene cajas). */
    @Query("select sum(c.pesoNetoKg) from Caja c where c.orden = :orden")
    BigDecimal sumarPesoPorOrden(@Param("orden") OrdenPacking orden);

    /**
     * Cajas de un lote que pertenecen a ordenes en el estado indicado y que
     * todavia no tienen certificado. Se usa en CU-09 para saber que cajas
     * quedan amparadas por el nuevo certificado.
     */
    @Query("select c from Caja c where c.orden.lote = :lote and c.orden.estado = :estado "
            + "and c.certificado is null order by c.fechaHoraRegistro")
    List<Caja> buscarSinCertificado(@Param("lote") LoteCosecha lote, @Param("estado") EstadoOrden estado);
}
