package com.viru.trazabilidad;

import com.viru.trazabilidad.model.LoteCosecha;
import com.viru.trazabilidad.model.Producto;
import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.model.enums.Rol;
import com.viru.trazabilidad.repository.LoteCosechaRepository;
import com.viru.trazabilidad.repository.ProductoRepository;
import com.viru.trazabilidad.repository.UsuarioRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Ayudante de las pruebas: crea un usuario y un lote exclusivos para cada
 * prueba. Como las pruebas son @Transactional, al terminar se hace rollback
 * y estos datos NO quedan guardados en Oracle.
 */
@Component
public class DatosDePrueba {

    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private ProductoRepository productoRepository;
    @Autowired
    private LoteCosechaRepository loteRepository;

    /** Sufijo distinto en cada llamada, para no repetir codigos unicos. */
    private String sufijo() {
        return String.valueOf(System.nanoTime() % 100000000L);
    }

    public Usuario crearUsuario(Rol rol) {
        String nombre = "prueba." + sufijo();
        Usuario usuario = new Usuario();
        usuario.setUsername(nombre);
        usuario.setEmail(nombre + "@virutrace.test");
        usuario.setNombres("Usuario");
        usuario.setApellidos("De Prueba");
        usuario.setPasswordHash("hash-de-prueba-sin-uso");
        usuario.setRol(rol);
        return usuarioRepository.save(usuario);
    }

    public LoteCosecha crearLote(String pesoKg) {
        Producto producto = productoRepository.save(new Producto("Producto de prueba " + sufijo(), null));
        LoteCosecha lote = new LoteCosecha();
        lote.setCodigoLote("T-" + sufijo());
        lote.setProducto(producto);
        lote.setCodigoProductor("PROD-PRUEBA");
        lote.setFundo("Fundo de prueba");
        lote.setParcela("Parcela de prueba");
        lote.setVariedad("Variedad de prueba");
        lote.setCalibre("Calibre 1");
        lote.setFechaCosecha(LocalDate.now().minusDays(3));
        lote.setPesoInicialKg(new BigDecimal(pesoKg));
        lote.setStockActualKg(new BigDecimal(pesoKg));
        return loteRepository.save(lote);
    }
}
