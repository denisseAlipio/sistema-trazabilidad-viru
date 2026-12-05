package com.viru.trazabilidad.config;

import com.viru.trazabilidad.dto.ResultadoEmision;
import com.viru.trazabilidad.model.ContenedorReefer;
import com.viru.trazabilidad.model.LoteCosecha;
import com.viru.trazabilidad.model.OrdenPacking;
import com.viru.trazabilidad.model.Producto;
import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.model.enums.ResultadoValidacion;
import com.viru.trazabilidad.model.enums.Rol;
import com.viru.trazabilidad.model.enums.TipoUnidad;
import com.viru.trazabilidad.repository.LoteCosechaRepository;
import com.viru.trazabilidad.repository.ProductoRepository;
import com.viru.trazabilidad.repository.UsuarioRepository;
import com.viru.trazabilidad.service.CertificacionService;
import com.viru.trazabilidad.service.DespachoService;
import com.viru.trazabilidad.service.LoteService;
import com.viru.trazabilidad.service.PackingService;
import com.viru.trazabilidad.service.ProductoService;
import com.viru.trazabilidad.service.ProtocoloFrioService;
import com.viru.trazabilidad.service.UsuarioService;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Carga DATOS DE EJEMPLO (supuesto de implementacion) para mostrar el sistema
 * con informacion parecida a la real: 4 productos, 4 protocolos de frio,
 * 12 lotes, 6 usuarios, 11 ordenes, 24 cajas/pallets, 5 certificados,
 * 1 lote inmovilizado y 2 manifiestos de carga.
 *
 * Importante:
 *   - Esta APAGADA por defecto. Se activa una sola vez arrancando con
 *     virutrace.datos-ejemplo.cargar=true (ver application.properties).
 *   - No escribe INSERT a mano: usa los MISMOS servicios que las pantallas
 *     (generarOrden, registrarCaja, completarOrden, emitirCertificado,
 *     registrarParametros, generarManifiesto). Asi cada dato cumple
 *     RN01 a RN06 y queda en la bitacora como si lo hubiera hecho un usuario.
 *   - Es ficticia: productos y variedades son cultivos comunes de la
 *     agroexportacion, pero fundos, productores, personas, contenedores y
 *     precintos son inventados. No es el catalogo oficial de Viru S.A.
 *   - Si el lote L-2026-0101 ya existe, no hace nada (no duplica datos).
 *   - Cada usuario nuevo recibe una clave aleatoria distinta que nadie conoce.
 *     No se toca ningun usuario que ya exista (admin.demo y los demas).
 *
 * Relaciones: usa los servicios de producto, lote, usuario, packing,
 * certificacion, protocolo de frio y despacho; no tiene tabla propia.
 */
@Component
@Order(3)
public class CargaDatosEjemplo implements CommandLineRunner {

    /** Lote "marca": si ya existe, los datos de ejemplo ya se cargaron. */
    static final String LOTE_MARCA = "L-2026-0101";

    /** Nota que se guarda en la descripcion de cada producto de ejemplo. */
    private static final String NOTA = "Dato de ejemplo (supuesto). No es el catálogo oficial de Virú S.A.";

    // Dependencias: Spring las entrega por el constructor.
    private final ProductoService productoService;
    private final ProductoRepository productoRepository;
    private final LoteService loteService;
    private final LoteCosechaRepository loteRepository;
    private final UsuarioService usuarioService;
    private final UsuarioRepository usuarioRepository;
    private final ProtocoloFrioService protocoloService;
    private final PackingService packingService;
    private final CertificacionService certificacionService;
    private final DespachoService despachoService;

    /** true = cargar los datos al arrancar (se usa una sola vez). */
    private final boolean activada;

    /** Generador de numeros aleatorios seguro, para las claves de los usuarios nuevos. */
    private final SecureRandom azar = new SecureRandom();

    /**
     * @param productoService para registrar productos
     * @param productoRepository para buscar productos ya existentes
     * @param loteService para registrar lotes
     * @param loteRepository para saber si los datos ya se cargaron
     * @param usuarioService para crear usuarios con la politica de contrasenas
     * @param usuarioRepository para buscar usuarios ya existentes
     * @param protocoloService para los rangos de frio y los contenedores
     * @param packingService para ordenes y cajas
     * @param certificacionService para certificar con SENASA simulado
     * @param despachoService para generar los manifiestos
     * @param activada valor de virutrace.datos-ejemplo.cargar
     */
    public CargaDatosEjemplo(ProductoService productoService, ProductoRepository productoRepository,
                             LoteService loteService, LoteCosechaRepository loteRepository,
                             UsuarioService usuarioService, UsuarioRepository usuarioRepository,
                             ProtocoloFrioService protocoloService, PackingService packingService,
                             CertificacionService certificacionService, DespachoService despachoService,
                             @Value("${virutrace.datos-ejemplo.cargar:false}") boolean activada) {
        this.productoService = productoService;
        this.productoRepository = productoRepository;
        this.loteService = loteService;
        this.loteRepository = loteRepository;
        this.usuarioService = usuarioService;
        this.usuarioRepository = usuarioRepository;
        this.protocoloService = protocoloService;
        this.packingService = packingService;
        this.certificacionService = certificacionService;
        this.despachoService = despachoService;
        this.activada = activada;
    }

    /**
     * Se ejecuta al arrancar, pero solo carga si la opcion esta activada.
     * No es @Transactional a proposito: cada servicio maneja su propia
     * transaccion (por ejemplo, la consulta a SENASA va fuera de ella).
     * @param args argumentos de arranque (no se usan)
     */
    @Override
    public void run(String... args) {
        if (activada) {
            cargar();
        }
    }

    /**
     * Carga todos los datos de ejemplo.
     * @return true si los cargo; false si ya existian
     */
    public boolean cargar() {
        if (loteRepository.existsByCodigoLote(LOTE_MARCA)) {
            System.out.println("[ViruTrace] Datos de ejemplo: ya estaban cargados (existe " + LOTE_MARCA + ").");
            return false;
        }
        try {
            // ---------- 1. Datos maestros (los registra el Administrador) ----------
            actuarComo(usuarioRepository.findByUsername("admin.demo").orElse(null));

            Producto esparrago = producto("Espárrago verde");
            Producto arandano = producto("Arándano");
            Producto palta = producto("Palta Hass");
            Producto alcachofa = producto("Alcachofa");

            // Rangos de frio REFERENCIALES (valores generales de conservacion, no oficiales de Viru S.A.).
            rangos(esparrago, "0.00", "2.00", "95.00", "100.00");
            rangos(arandano, "-0.50", "0.50", "90.00", "95.00");
            rangos(palta, "5.00", "7.00", "85.00", "90.00");
            rangos(alcachofa, "0.00", "2.00", "95.00", "100.00");

            Usuario supervisor1 = usuario("jramos", "Jorge", "Ramos Valverde", Rol.SUPERVISOR_PACKING);
            Usuario supervisor2 = usuario("lparedes", "Lucía", "Paredes Gamboa", Rol.SUPERVISOR_PACKING);
            Usuario tecnico1 = usuario("cmendoza", "Carlos", "Mendoza Ríos", Rol.TECNICO_CALIDAD);
            usuario("rvillanueva", "Rosa", "Villanueva León", Rol.TECNICO_CALIDAD);
            Usuario despacho1 = usuario("msaldana", "Miguel", "Saldaña Cruz", Rol.JEFE_DESPACHO);
            usuario("atorres", "Ana", "Torres Benites", Rol.JEFE_DESPACHO);

            //                 codigo         producto   productor    fundo                   parcela   variedad         calibre       cosecha   kg
            LoteCosecha l01 = lote("L-2026-0101", esparrago, "PRD-0418", "Fundo El Algarrobal", "A-03", "UC-157",        "XL",          10, "2450.00");
            LoteCosecha l02 = lote("L-2026-0102", esparrago, "PRD-0418", "Fundo El Algarrobal", "A-07", "UC-157",        "L",           11, "1980.00");
            LoteCosecha l03 = lote("L-2026-0103", esparrago, "PRD-0522", "Fundo La Pampa",      "B-02", "Atlas",         "XL",          13, "2100.00");
            LoteCosecha l04 = lote("L-2026-0104", esparrago, "PRD-0522", "Fundo La Pampa",      "B-05", "Atlas",         "L",           15, "1650.00");
            LoteCosecha l05 = lote("L-2026-0105", arandano,  "PRD-0731", "Fundo Santa Rosa",    "C-01", "Biloxi",        "Jumbo",       12, "1200.00");
            LoteCosecha l06 = lote("L-2026-0106", arandano,  "PRD-0731", "Fundo Santa Rosa",    "C-04", "Ventura",       "Superjumbo",  14, "980.00");
            LoteCosecha l07 = lote("L-2026-0107", arandano,  "PRD-0815", "Fundo Los Médanos",   "D-02", "Biloxi",        "Jumbo",       17, "1350.00");
            lote("L-2026-0108", arandano,  "PRD-0815", "Fundo Los Médanos",   "D-06", "Ventura",       "Large",       19, "860.00");
            LoteCosecha l09 = lote("L-2026-0109", palta,     "PRD-0907", "Fundo El Carrizal",   "E-01", "Hass",          "Calibre 16",  16, "3000.00");
            LoteCosecha l10 = lote("L-2026-0110", palta,     "PRD-0907", "Fundo El Carrizal",   "E-03", "Hass",          "Calibre 18",  20, "2750.00");
            LoteCosecha l11 = lote("L-2026-0111", alcachofa, "PRD-1012", "Fundo San Isidro",    "F-02", "Imperial Star", "Calibre 12",  18, "1400.00");
            lote("L-2026-0112", alcachofa, "PRD-1012", "Fundo San Isidro",    "F-05", "Imperial Star", "Calibre 18",  21, "800.00");

            // ---------- 2. Packing (CU-05, CU-03/CU-04, CU-06/CU-07) ----------
            actuarComo(supervisor1);
            OrdenPacking o01 = orden(l01, "1000.00", "Caja 5 kg - atados 500 g", supervisor1);
            pallet(o01, "480.00", "Caja 5 kg - atados 500 g", supervisor1);
            pallet(o01, "480.00", "Caja 5 kg - atados 500 g", supervisor1);
            caja(o01, "5.00", "Caja 5 kg - atados 500 g", supervisor1);
            caja(o01, "5.00", "Caja 5 kg - atados 500 g", supervisor1);
            completar(o01, supervisor1);

            OrdenPacking o02 = orden(l02, "800.00", "Caja 5 kg - atados 500 g", supervisor1);
            pallet(o02, "480.00", "Caja 5 kg - atados 500 g", supervisor1);
            caja(o02, "5.00", "Caja 5 kg - atados 500 g", supervisor1);
            caja(o02, "5.00", "Caja 5 kg - atados 500 g", supervisor1);
            completar(o02, supervisor1);

            OrdenPacking o03 = orden(l03, "600.00", "Caja 11 lb - granel", supervisor1);
            pallet(o03, "450.00", "Caja 11 lb - granel", supervisor1);
            caja(o03, "5.00", "Caja 11 lb - granel", supervisor1);
            caja(o03, "5.00", "Caja 11 lb - granel", supervisor1);
            completar(o03, supervisor1);

            OrdenPacking o04 = orden(l04, "500.00", "Caja 5 kg - atados 500 g", supervisor1);   // queda En Proceso
            caja(o04, "5.00", "Caja 5 kg - atados 500 g", supervisor1);
            caja(o04, "5.00", "Caja 5 kg - atados 500 g", supervisor1);

            actuarComo(supervisor2);
            OrdenPacking o05 = orden(l05, "400.00", "Clamshell 125 g x 12", supervisor2);
            pallet(o05, "324.00", "Clamshell 125 g x 12", supervisor2);
            caja(o05, "1.50", "Clamshell 125 g x 12", supervisor2);
            caja(o05, "1.50", "Clamshell 125 g x 12", supervisor2);
            caja(o05, "1.50", "Clamshell 125 g x 12", supervisor2);
            completar(o05, supervisor2);

            OrdenPacking o06 = orden(l06, "300.00", "Clamshell 170 g x 12", supervisor2);
            caja(o06, "2.04", "Clamshell 170 g x 12", supervisor2);
            caja(o06, "2.04", "Clamshell 170 g x 12", supervisor2);
            caja(o06, "2.04", "Clamshell 170 g x 12", supervisor2);
            completar(o06, supervisor2);
            orden(l06, "200.00", "Clamshell 170 g x 12", supervisor2);   // queda Pendiente y luego bloqueada (CU-11)

            orden(l07, "500.00", "Clamshell 125 g x 12", supervisor2);   // queda Pendiente

            OrdenPacking o09 = orden(l09, "1200.00", "Caja 4 kg", supervisor2);
            pallet(o09, "880.00", "Caja 4 kg", supervisor2);
            caja(o09, "4.00", "Caja 4 kg", supervisor2);
            caja(o09, "4.00", "Caja 4 kg", supervisor2);
            completar(o09, supervisor2);

            OrdenPacking o10 = orden(l10, "900.00", "Caja 10 kg", supervisor2);   // queda En Proceso
            caja(o10, "10.00", "Caja 10 kg", supervisor2);
            caja(o10, "10.00", "Caja 10 kg", supervisor2);

            actuarComo(supervisor1);
            orden(l11, "600.00", "Caja 6 kg", supervisor1);   // queda Pendiente

            // ---------- 3. Certificacion con SENASA simulado (CU-09 a CU-11) ----------
            actuarComo(tecnico1);
            certificar(l01, tecnico1);
            certificar(l02, tecnico1);
            certificar(l03, tecnico1);
            certificar(l05, tecnico1);
            certificar(l09, tecnico1);
            certificar(l06, tecnico1);   // el simulador lo declara No Conforme: queda inmovilizado

            // ---------- 4. Despacho Reefer (CU-13 y CU-12) ----------
            actuarComo(despacho1);
            despachar(List.of(l01, l02), esparrago, "VTCU4810021", "1.00", "96.00", "ADU-2026-004812", despacho1);
            despachar(List.of(l05), arandano, "VTCU4810038", "0.00", "92.00", "ADU-2026-004827", despacho1);

            System.out.println("[ViruTrace] Datos de ejemplo cargados: 4 productos, 4 protocolos, 12 lotes, "
                    + "6 usuarios, 11 órdenes, 24 cajas/pallets, 5 certificados, 1 lote inmovilizado "
                    + "y 2 manifiestos.");
            return true;
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    // ---------------------------------------------------------------
    // Metodos de apoyo (cada uno llama a un servicio real)
    // ---------------------------------------------------------------

    /**
     * Pone a un usuario como "el que esta en sesion", para que la bitacora
     * registre a la persona correcta (la IP queda como "interno").
     * @param usuario usuario que realiza las operaciones (null = sin usuario)
     */
    private void actuarComo(Usuario usuario) {
        if (usuario == null) {
            SecurityContextHolder.clearContext();
            return;
        }
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                usuario.getUsername(), null,
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name()))));
    }

    /**
     * Devuelve el producto con ese nombre; si no existe, lo registra.
     * @param nombre nombre del producto
     * @return el producto
     */
    private Producto producto(String nombre) {
        for (Producto existente : productoRepository.findAll()) {
            if (existente.getNombre().equalsIgnoreCase(nombre)) {
                return existente;
            }
        }
        return productoService.registrar(nombre, NOTA);
    }

    /**
     * Guarda los rangos de frio del producto, marcados como "Referencial".
     * @param producto el producto
     * @param tMin temperatura minima en °C
     * @param tMax temperatura maxima en °C
     * @param hMin humedad minima en %
     * @param hMax humedad maxima en %
     */
    private void rangos(Producto producto, String tMin, String tMax, String hMin, String hMax) {
        protocoloService.guardarRangos(producto, new BigDecimal(tMin), new BigDecimal(tMax),
                new BigDecimal(hMin), new BigDecimal(hMax), true);
    }

    /**
     * Devuelve el usuario; si no existe, lo crea con una clave ALEATORIA propia.
     * Nadie conoce esa clave (no se imprime ni se guarda; Oracle solo tiene su hash).
     * Para usar la cuenta, el Administrador le asigna una clave en "Usuarios y roles".
     * El correo usa el dominio ficticio virutrace.test.
     * @param username nombre de usuario
     * @param nombres nombres
     * @param apellidos apellidos
     * @param rol rol asignado
     * @return el usuario
     */
    private Usuario usuario(String username, String nombres, String apellidos, Rol rol) {
        return usuarioRepository.findByUsername(username).orElseGet(() -> usuarioService.crearUsuario(
                username, username + "@virutrace.test", nombres, apellidos, rol, claveAleatoria()));
    }

    /**
     * Arma una clave aleatoria de 24 caracteres que cumple la politica de CU-02:
     * al menos una mayuscula, una minuscula, un numero y un caracter especial.
     * @return la clave generada (solo se usa para calcular su hash)
     */
    private String claveAleatoria() {
        String mayusculas = "ABCDEFGHJKLMNPQRSTUVWXYZ";
        String minusculas = "abcdefghijkmnopqrstuvwxyz";
        String numeros = "23456789";
        String especiales = "#$%&*+-=?@_";
        String todos = mayusculas + minusculas + numeros + especiales;

        List<Character> letras = new ArrayList<>();
        letras.add(mayusculas.charAt(azar.nextInt(mayusculas.length())));
        letras.add(minusculas.charAt(azar.nextInt(minusculas.length())));
        letras.add(numeros.charAt(azar.nextInt(numeros.length())));
        letras.add(especiales.charAt(azar.nextInt(especiales.length())));
        while (letras.size() < 24) {
            letras.add(todos.charAt(azar.nextInt(todos.length())));
        }
        Collections.shuffle(letras, azar);     // los 4 caracteres obligatorios no quedan al inicio

        StringBuilder clave = new StringBuilder();
        for (char letra : letras) {
            clave.append(letra);
        }
        return clave.toString();
    }

    /**
     * Registra un lote de cosecha de noviembre de 2026.
     * @param codigo codigo del lote
     * @param producto producto
     * @param productor codigo del productor
     * @param fundo fundo de origen
     * @param parcela parcela
     * @param variedad variedad
     * @param calibre calibre
     * @param dia dia de noviembre de 2026 en que se cosecho
     * @param kg peso cosechado
     * @return el lote guardado
     */
    private LoteCosecha lote(String codigo, Producto producto, String productor, String fundo, String parcela,
                             String variedad, String calibre, int dia, String kg) {
        return loteService.registrar(codigo, producto.getId(), productor, fundo, "Parcela " + parcela,
                variedad, calibre, LocalDate.of(2026, 11, dia), new BigDecimal(kg));
    }

    /**
     * CU-05: genera una orden de packing.
     * @param lote lote que se empaca
     * @param kg cantidad pedida
     * @param presentacion presentacion de empaque
     * @param supervisor supervisor responsable
     * @return la orden
     */
    private OrdenPacking orden(LoteCosecha lote, String kg, String presentacion, Usuario supervisor) {
        return packingService.generarOrden(lote.getId(), new BigDecimal(kg), presentacion,
                "Orden de ejemplo", supervisor);
    }

    /**
     * CU-03/CU-04: registra una caja con su codigo y QR.
     * @param orden orden de la caja
     * @param kg peso neto
     * @param presentacion presentacion
     * @param supervisor supervisor que la registra
     */
    private void caja(OrdenPacking orden, String kg, String presentacion, Usuario supervisor) {
        packingService.registrarCaja(orden.getId(), TipoUnidad.CAJA, new BigDecimal(kg),
                "Caja de cartón corrugado", presentacion, supervisor);
    }

    /**
     * CU-03/CU-04: registra un pallet con su codigo y QR.
     * @param orden orden del pallet
     * @param kg peso neto
     * @param presentacion presentacion
     * @param supervisor supervisor que lo registra
     */
    private void pallet(OrdenPacking orden, String kg, String presentacion, Usuario supervisor) {
        packingService.registrarCaja(orden.getId(), TipoUnidad.PALLET, new BigDecimal(kg),
                "Pallet de madera con esquineros", presentacion, supervisor);
    }

    /**
     * CU-06/CU-07: completa la orden y descuenta el stock del lote.
     * @param orden orden que se completa
     * @param supervisor supervisor responsable
     */
    private void completar(OrdenPacking orden, Usuario supervisor) {
        packingService.completarOrden(orden.getId(), supervisor);
    }

    /**
     * CU-09: pide la validacion a SENASA simulado (Conforme = certificado; No Conforme = inmovilizado).
     * @param lote lote que se certifica
     * @param tecnico Tecnico de Calidad
     */
    private void certificar(LoteCosecha lote, Usuario tecnico) {
        ResultadoEmision resultado = certificacionService.emitirCertificado(lote.getId(), tecnico);
        if (resultado.getResultado() != ResultadoValidacion.CONFORME
                && resultado.getResultado() != ResultadoValidacion.NO_CONFORME) {
            throw new IllegalStateException("Certificación de ejemplo no concluida: " + resultado.getMensaje());
        }
    }

    /**
     * CU-13 y CU-12: registra el contenedor y genera su manifiesto bloqueado.
     * @param lotes lotes del contenedor (mismo producto)
     * @param producto producto de los lotes
     * @param contenedor codigo del contenedor
     * @param temperatura set point en °C
     * @param humedad humedad relativa en %
     * @param precinto precinto de aduanas
     * @param jefe Jefe de Despacho
     */
    private void despachar(List<LoteCosecha> lotes, Producto producto, String contenedor, String temperatura,
                           String humedad, String precinto, Usuario jefe) {
        ContenedorReefer reefer = protocoloService.registrarParametros(producto, contenedor,
                new BigDecimal(temperatura), new BigDecimal(humedad), precinto);
        List<Long> ids = lotes.stream().map(LoteCosecha::getId).toList();
        despachoService.generarManifiesto(ids, reefer.getId(), jefe);
    }
}
