package com.viru.trazabilidad.repository;

import com.viru.trazabilidad.model.CertificadoTrazabilidad;
import com.viru.trazabilidad.model.LoteCosecha;
import com.viru.trazabilidad.model.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** REPOSITORIO de CertificadoTrazabilidad. */
public interface CertificadoTrazabilidadRepository extends JpaRepository<CertificadoTrazabilidad, Long> {

    /** CU-09, precondicion: el lote ya tiene certificado? */
    boolean existsByLote(LoteCosecha lote);

    /** Certificado de trazabilidad de un lote (si tiene). */
    Optional<CertificadoTrazabilidad> findByLote(LoteCosecha lote);

    /** Todos los certificados, del mas reciente al mas antiguo. */
    List<CertificadoTrazabilidad> findAllByOrderByFechaEmisionDesc();

    /** Cuantos certificados emitio un tecnico. */
    long countByTecnico(Usuario tecnico);

    /** Codigo de certificado mas alto con ese prefijo y largo; sirve para calcular el siguiente correlativo. */
    @Query("select max(x.codigoCertificado) from CertificadoTrazabilidad x where x.codigoCertificado like :patron and length(x.codigoCertificado) = :largo")
    String buscarCodigoMasAlto(@Param("patron") String patron, @Param("largo") int largo);
}
