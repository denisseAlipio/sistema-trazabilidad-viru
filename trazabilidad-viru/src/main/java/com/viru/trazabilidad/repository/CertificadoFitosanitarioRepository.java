package com.viru.trazabilidad.repository;

import com.viru.trazabilidad.model.CertificadoFitosanitario;
import com.viru.trazabilidad.model.LoteCosecha;
import com.viru.trazabilidad.model.enums.EstadoCertificadoFito;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** REPOSITORIO de CertificadoFitosanitario. */
public interface CertificadoFitosanitarioRepository extends JpaRepository<CertificadoFitosanitario, Long> {

    /** Certificado fitosanitario de un lote (si tiene). */
    Optional<CertificadoFitosanitario> findByLote(LoteCosecha lote);

    /** Cuantos certificados hay en un estado (Vigente, Expirado o Revocado). */
    long countByEstado(EstadoCertificadoFito estado);
}
