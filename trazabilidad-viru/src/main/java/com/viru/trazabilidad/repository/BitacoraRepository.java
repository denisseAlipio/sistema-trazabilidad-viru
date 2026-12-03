package com.viru.trazabilidad.repository;

import com.viru.trazabilidad.model.Bitacora;
import com.viru.trazabilidad.model.Usuario;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * REPOSITORIO de Bitacora. Solo se usa para INSERTAR (save) y CONSULTAR.
 */
public interface BitacoraRepository extends JpaRepository<Bitacora, Long> {

    /** Registros de un rango de fechas, del mas reciente al mas antiguo. */
    List<Bitacora> findByFechaHoraBetweenOrderByFechaHoraDesc(LocalDateTime desde, LocalDateTime hasta);

    /** Los 8 registros mas recientes de todo el sistema. */
    List<Bitacora> findTop8ByOrderByFechaHoraDesc();

    /** Los 8 registros mas recientes de un usuario. */
    List<Bitacora> findTop8ByUsuarioOrderByFechaHoraDesc(Usuario usuario);

    /** Los 8 registros mas recientes de un usuario para una accion concreta. */
    List<Bitacora> findTop8ByUsuarioAndAccionOrderByFechaHoraDesc(Usuario usuario, String accion);

    /** Cuenta los registros posteriores a una fecha (indicador del panel del Administrador). */
    long countByFechaHoraAfter(LocalDateTime desde);
}
