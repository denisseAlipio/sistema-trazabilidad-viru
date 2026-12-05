package com.viru.trazabilidad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.viru.trazabilidad.model.LoteCosecha;
import com.viru.trazabilidad.model.Producto;
import com.viru.trazabilidad.repository.ProductoRepository;
import com.viru.trazabilidad.service.BitacoraService;
import com.viru.trazabilidad.service.LoteService;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

/**
 * Un lote registrado sin codigo recibe uno automatico (L-anio-numero) y el
 * siguiente lote recibe el numero que sigue. Hace rollback: no deja datos.
 */
@SpringBootTest
@Transactional
class CodigoLoteAutomaticoTest {

    @Autowired
    private LoteService loteService;
    @Autowired
    private ProductoRepository productoRepository;

    @MockitoBean
    private BitacoraService bitacoraService;

    @Test
    void elCodigoDelLoteSeAsignaSoloYEsCorrelativo() {
        Producto producto = productoRepository.save(new Producto("Producto de prueba " + System.nanoTime(), null));
        String esperado = loteService.siguienteCodigoDeLote();

        LoteCosecha primero = registrarSinCodigo(producto);
        LoteCosecha segundo = registrarSinCodigo(producto);

        assertEquals(esperado, primero.getCodigoLote());
        assertTrue(primero.getCodigoLote().matches("L-" + LocalDate.now().getYear() + "-\\d{4}"));
        int numeroPrimero = Integer.parseInt(primero.getCodigoLote().substring(7));
        int numeroSegundo = Integer.parseInt(segundo.getCodigoLote().substring(7));
        assertEquals(numeroPrimero + 1, numeroSegundo);
    }

    /**
     * @param producto producto del lote
     * @return el lote registrado sin indicar codigo
     */
    private LoteCosecha registrarSinCodigo(Producto producto) {
        return loteService.registrar(null, producto.getId(), "PRD-PRUEBA", "Fundo de prueba", "Parcela 1",
                "Variedad de prueba", "Calibre 1", LocalDate.now().minusDays(1), new BigDecimal("100.00"));
    }
}
