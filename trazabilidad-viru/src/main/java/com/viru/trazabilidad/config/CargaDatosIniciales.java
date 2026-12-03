package com.viru.trazabilidad.config;

import com.viru.trazabilidad.model.LoteCosecha;
import com.viru.trazabilidad.model.Producto;
import com.viru.trazabilidad.model.ProtocoloFrio;
import com.viru.trazabilidad.model.enums.EstadoLote;
import com.viru.trazabilidad.model.enums.Rol;
import com.viru.trazabilidad.repository.LoteCosechaRepository;
import com.viru.trazabilidad.repository.ProductoRepository;
import com.viru.trazabilidad.repository.ProtocoloFrioRepository;
import com.viru.trazabilidad.repository.UsuarioRepository;
import com.viru.trazabilidad.service.UsuarioService;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Datos de prueba FICTICIOS que se cargan al arrancar (usuarios demo,
 * productos, lotes y protocolos de frio referenciales). Cada grupo se
 * inserta solo si todavia no existe, asi no se duplica al reiniciar.
 */
@Component
@Order(2)
public class CargaDatosIniciales implements CommandLineRunner {

    /** Repositorios y servicios que Spring entrega por el constructor. */
    private final ProductoRepository productoRepository;
    private final LoteCosechaRepository loteCosechaRepository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioService usuarioService;
    private final ProtocoloFrioRepository protocoloRepository;

    /**
     * Clave inicial de los usuarios de demostracion. Viene de la variable de
     * entorno VIRUTRACE_DEMO_CLAVE (ver application.properties); si no existe,
     * llega vacia y no se crean usuarios.
     */
    @Value("${virutrace.demo.clave-inicial:}")
    private String claveInicialDemo;

    /**
     * INYECCION DE DEPENDENCIAS por constructor: nosotros no hacemos "new".
     * Spring ve que el constructor pide estos objetos y los entrega listos.
     * @param productoRepository acceso a la tabla PRODUCTO
     * @param loteCosechaRepository acceso a la tabla LOTE_COSECHA
     * @param usuarioRepository acceso a la tabla USUARIO
     * @param usuarioService para crear los usuarios demo con la politica de contrasenas
     * @param protocoloRepository acceso a la tabla PROTOCOLO_FRIO
     */
    public CargaDatosIniciales(ProductoRepository productoRepository,
                               LoteCosechaRepository loteCosechaRepository,
                               UsuarioRepository usuarioRepository,
                               UsuarioService usuarioService,
                               ProtocoloFrioRepository protocoloRepository) {
        this.productoRepository = productoRepository;
        this.loteCosechaRepository = loteCosechaRepository;
        this.usuarioRepository = usuarioRepository;
        this.usuarioService = usuarioService;
        this.protocoloRepository = protocoloRepository;
    }

    /**
     * @Transactional: todo lo que hace el metodo es UNA sola transaccion.
     * Si algo falla a la mitad, Oracle deshace todo (rollback).
     * @param args argumentos de arranque (no se usan)
     */
    @Override
    @Transactional
    public void run(String... args) {
        cargarUsuariosDemo();
        cargarProductosYLotes();
        cargarProtocolosReferenciales();
    }

    /**
     * Rangos de frio de los dos productos demo (CU-13 los necesita).
     * Son valores REFERENCIALES de prueba: el Administrador puede cambiarlos.
     */
    private void cargarProtocolosReferenciales() {
        if (protocoloRepository.count() > 0) {
            return;
        }
        int creados = 0;
        for (Producto producto : productoRepository.findAll()) {
            ProtocoloFrio protocolo = null;
            if (producto.getNombre().equals("Producto Demo A (ficticio)")) {
                protocolo = crearProtocolo(producto, "0.00", "2.00", "85.00", "95.00");
            } else if (producto.getNombre().equals("Producto Demo B (ficticio)")) {
                protocolo = crearProtocolo(producto, "4.00", "8.00", "85.00", "90.00");
            }
            if (protocolo != null) {
                protocoloRepository.save(protocolo);
                creados++;
            }
        }
        if (creados > 0) {
            System.out.println("[ViruTrace] Protocolos de frío referenciales cargados: " + creados);
        }
    }

    /**
     * Arma un protocolo de frio referencial para un producto.
     * @param producto producto al que se asignan los rangos
     * @param temperaturaMin temperatura minima en °C (texto, por ejemplo "0.00")
     * @param temperaturaMax temperatura maxima en °C
     * @param humedadMin humedad minima en %
     * @param humedadMax humedad maxima en %
     * @return el protocolo listo para guardar
     */
    private ProtocoloFrio crearProtocolo(Producto producto, String temperaturaMin, String temperaturaMax,
                                         String humedadMin, String humedadMax) {
        ProtocoloFrio protocolo = new ProtocoloFrio();
        protocolo.setProducto(producto);
        protocolo.setTemperaturaMinC(new BigDecimal(temperaturaMin));
        protocolo.setTemperaturaMaxC(new BigDecimal(temperaturaMax));
        protocolo.setHumedadMinPct(new BigDecimal(humedadMin));
        protocolo.setHumedadMaxPct(new BigDecimal(humedadMax));
        protocolo.setReferencial(true);     // no son datos oficiales de Viru S.A.
        return protocolo;
    }

    /** Un usuario de demostracion por cada rol del sistema (RF-14). */
    private void cargarUsuariosDemo() {
        if (usuarioRepository.count() > 0) {
            return;
        }
        // Sin clave configurada (o con una clave debil) no se crea ningun usuario:
        // asi nunca existe una cuenta con una clave conocida o escrita en el codigo.
        if (!usuarioService.validarPolitica(claveInicialDemo)) {
            System.out.println("[ViruTrace] No se crearon usuarios de demostracion: defina la variable de "
                    + "entorno VIRUTRACE_DEMO_CLAVE con una clave que cumpla la politica (minimo 8 caracteres, "
                    + "una mayuscula, un numero y un caracter especial) y reinicie.");
            return;
        }
        // La clave NO se guarda: UsuarioService la convierte en un hash BCrypt.
        usuarioService.crearUsuario("admin.demo", "admin.demo@virutrace.test",
                "Usuario Demo", "Administrador", Rol.ADMINISTRADOR, claveInicialDemo);
        usuarioService.crearUsuario("supervisor.demo", "supervisor.demo@virutrace.test",
                "Usuario Demo", "Supervisor", Rol.SUPERVISOR_PACKING, claveInicialDemo);
        usuarioService.crearUsuario("calidad.demo", "calidad.demo@virutrace.test",
                "Usuario Demo", "Calidad", Rol.TECNICO_CALIDAD, claveInicialDemo);
        usuarioService.crearUsuario("despacho.demo", "despacho.demo@virutrace.test",
                "Usuario Demo", "Despacho", Rol.JEFE_DESPACHO, claveInicialDemo);

        System.out.println("[ViruTrace] Usuarios de demostracion creados: admin.demo, supervisor.demo, "
                + "calidad.demo y despacho.demo (clave inicial: variable VIRUTRACE_DEMO_CLAVE).");
    }

    /** Inserta 2 productos ficticios y 7 lotes de prueba (L-DEMO-01 a L-DEMO-07). */
    private void cargarProductosYLotes() {
        // Si ya hay productos, los datos se cargaron en un arranque anterior.
        if (productoRepository.count() > 0) {
            return;
        }

        // ---------- Productos (ficticios) ----------
        String nota = "Dato de prueba. No corresponde a un producto real de Viru S.A.";

        // save() hace el INSERT y devuelve el objeto ya con su id asignado.
        Producto productoA = productoRepository.save(
                new Producto("Producto Demo A (ficticio)", nota));
        Producto productoB = productoRepository.save(
                new Producto("Producto Demo B (ficticio)", nota));

        // ---------- Lotes de cosecha (ficticios) ----------
        //                               codigo       producto   productor       fundo               parcela       variedad           calibre      fecha cosecha               peso kg
        loteCosechaRepository.save(crearLote("L-DEMO-01", productoA, "PROD-DEMO-01", "Fundo Demo Norte", "Parcela 01", "Variedad Demo 1", "Calibre 1", LocalDate.of(2026, 11, 2), "1200.00"));
        loteCosechaRepository.save(crearLote("L-DEMO-02", productoA, "PROD-DEMO-01", "Fundo Demo Norte", "Parcela 02", "Variedad Demo 1", "Calibre 2", LocalDate.of(2026, 11, 3), "950.50"));
        loteCosechaRepository.save(crearLote("L-DEMO-03", productoA, "PROD-DEMO-02", "Fundo Demo Sur",   "Parcela 01", "Variedad Demo 2", "Calibre 1", LocalDate.of(2026, 11, 4), "800.00"));
        loteCosechaRepository.save(crearLote("L-DEMO-04", productoB, "PROD-DEMO-02", "Fundo Demo Sur",   "Parcela 02", "Variedad Demo 3", "Calibre 1", LocalDate.of(2026, 11, 5), "1500.00"));
        loteCosechaRepository.save(crearLote("L-DEMO-05", productoB, "PROD-DEMO-03", "Fundo Demo Este",  "Parcela 01", "Variedad Demo 3", "Calibre 2", LocalDate.of(2026, 11, 6), "600.00"));
        loteCosechaRepository.save(crearLote("L-DEMO-06", productoB, "PROD-DEMO-03", "Fundo Demo Este",  "Parcela 02", "Variedad Demo 4", "Calibre 2", LocalDate.of(2026, 11, 7), "1100.00"));
        // Lote con poco stock: servira para probar "stock insuficiente" (CU-05, flujo 7.1).
        loteCosechaRepository.save(crearLote("L-DEMO-07", productoA, "PROD-DEMO-01", "Fundo Demo Norte", "Parcela 03", "Variedad Demo 2", "Calibre 3", LocalDate.of(2026, 11, 8), "50.00"));

        System.out.println("[ViruTrace] Datos de prueba cargados: "
                + productoRepository.count() + " productos y "
                + loteCosechaRepository.count() + " lotes.");
    }

    /**
     * Metodo auxiliar: arma un objeto LoteCosecha con sus datos.
     * Todavia NO lo guarda; eso lo hace save().
     * @param codigoLote codigo del lote
     * @param producto producto del lote
     * @param codigoProductor codigo del productor
     * @param fundo fundo
     * @param parcela parcela
     * @param variedad variedad
     * @param calibre calibre
     * @param fechaCosecha fecha de cosecha
     * @param pesoKg peso en kg (texto, por ejemplo "1200.00")
     * @return el lote listo para guardar
     */
    private LoteCosecha crearLote(String codigoLote, Producto producto, String codigoProductor,
                                  String fundo, String parcela, String variedad, String calibre,
                                  LocalDate fechaCosecha, String pesoKg) {
        // BigDecimal se crea desde un TEXTO ("1200.00") para que el valor sea exacto.
        BigDecimal peso = new BigDecimal(pesoKg);

        LoteCosecha lote = new LoteCosecha();
        lote.setCodigoLote(codigoLote);
        lote.setProducto(producto);
        lote.setCodigoProductor(codigoProductor);
        lote.setFundo(fundo);
        lote.setParcela(parcela);
        lote.setVariedad(variedad);
        lote.setCalibre(calibre);
        lote.setFechaCosecha(fechaCosecha);
        lote.setPesoInicialKg(peso);
        lote.setStockActualKg(peso);            // al inicio, todo el peso esta disponible
        lote.setEstado(EstadoLote.HABILITADO);
        return lote;
    }
}
