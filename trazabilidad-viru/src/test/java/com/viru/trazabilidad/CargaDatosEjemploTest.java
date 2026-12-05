package com.viru.trazabilidad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import com.viru.trazabilidad.config.CargaDatosEjemplo;
import com.viru.trazabilidad.model.LoteCosecha;
import com.viru.trazabilidad.model.enums.EstadoLote;
import com.viru.trazabilidad.repository.CajaRepository;
import com.viru.trazabilidad.repository.CertificadoTrazabilidadRepository;
import com.viru.trazabilidad.repository.LoteCosechaRepository;
import com.viru.trazabilidad.repository.ManifiestoCargaRepository;
import com.viru.trazabilidad.repository.OrdenPackingRepository;
import com.viru.trazabilidad.repository.UsuarioRepository;
import com.viru.trazabilidad.service.BitacoraService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

/**
 * Prueba de CargaDatosEjemplo: carga todo usando los servicios reales y el
 * SENASA simulado, revisa el resultado y hace rollback (no deja datos en Oracle).
 * Si los datos de ejemplo ya estan en Oracle, la prueba se omite.
 */
@SpringBootTest
@Transactional
class CargaDatosEjemploTest {

    @Autowired
    private CargaDatosEjemplo carga;
    @Autowired
    private LoteCosechaRepository loteRepository;
    @Autowired
    private OrdenPackingRepository ordenRepository;
    @Autowired
    private CajaRepository cajaRepository;
    @Autowired
    private CertificadoTrazabilidadRepository certificadoRepository;
    @Autowired
    private ManifiestoCargaRepository manifiestoRepository;
    @Autowired
    private UsuarioRepository usuarioRepository;

    @MockitoBean
    private BitacoraService bitacoraService;

    @Test
    void cargaLosDatosDeEjemploCumpliendoLasReglasYNoLosDuplica() {
        assumeFalse(loteRepository.existsByCodigoLote("L-2026-0101"), "Los datos de ejemplo ya estan cargados");
        long lotes = loteRepository.count();
        long ordenes = ordenRepository.count();
        long cajas = cajaRepository.count();
        long certificados = certificadoRepository.count();
        long manifiestos = manifiestoRepository.count();

        assertTrue(carga.cargar());

        assertEquals(lotes + 12, loteRepository.count());
        assertEquals(ordenes + 11, ordenRepository.count());
        assertEquals(cajas + 24, cajaRepository.count());
        assertEquals(certificados + 5, certificadoRepository.count());
        assertEquals(manifiestos + 2, manifiestoRepository.count());

        // Estados finales que muestra el sistema.
        assertEquals(EstadoLote.DESPACHADO, estado("L-2026-0101"));
        assertEquals(EstadoLote.DESPACHADO, estado("L-2026-0102"));
        assertEquals(EstadoLote.DESPACHADO, estado("L-2026-0105"));
        assertEquals(EstadoLote.INMOVILIZADO, estado("L-2026-0106"));   // No Conforme del simulador
        assertEquals(EstadoLote.HABILITADO, estado("L-2026-0103"));     // certificado, listo para despachar
        assertEquals(EstadoLote.HABILITADO, estado("L-2026-0108"));     // sin ordenes

        // Los 6 usuarios nuevos existen y estan activos (con su clave aleatoria).
        for (String username : List.of("jramos", "lparedes", "cmendoza", "rvillanueva", "msaldana", "atorres")) {
            assertTrue(usuarioRepository.findByUsername(username).orElseThrow().isActivo());
        }

        // Una segunda carga no duplica nada.
        assertFalse(carga.cargar());
        assertEquals(lotes + 12, loteRepository.count());
    }

    /**
     * @param codigo codigo del lote
     * @return su estado actual
     */
    private EstadoLote estado(String codigo) {
        for (LoteCosecha lote : loteRepository.findAllByOrderByCodigoLoteAsc()) {
            if (lote.getCodigoLote().equals(codigo)) {
                return lote.getEstado();
            }
        }
        throw new AssertionError("No existe el lote " + codigo);
    }
}
