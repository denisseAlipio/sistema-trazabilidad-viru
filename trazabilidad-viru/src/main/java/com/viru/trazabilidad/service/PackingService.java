package com.viru.trazabilidad.service;

import com.viru.trazabilidad.dto.ResumenLote;
import com.viru.trazabilidad.dto.ResumenOrden;
import com.viru.trazabilidad.exception.ReglaNegocioException;
import com.viru.trazabilidad.model.Bitacora;
import com.viru.trazabilidad.model.Caja;
import com.viru.trazabilidad.model.LoteCosecha;
import com.viru.trazabilidad.model.OrdenPacking;
import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.model.enums.EstadoLote;
import com.viru.trazabilidad.model.enums.EstadoOrden;
import com.viru.trazabilidad.model.enums.TipoUnidad;
import com.viru.trazabilidad.repository.CajaRepository;
import com.viru.trazabilidad.repository.LoteCosechaRepository;
import com.viru.trazabilidad.repository.OrdenPackingRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Servicio del Supervisor de Packing: CU-05 Generar Orden, CU-03 Registrar
 * Cajas, CU-04 Codigo QR, CU-06 Completar Orden y CU-07 Descontar Inventario.
 */
@Service
public class PackingService {

    /** Estados en que una orden sigue activa: Pendiente y En Proceso. */
    private static final List<EstadoOrden> ESTADOS_ACTIVOS =
            List.of(EstadoOrden.PENDIENTE, EstadoOrden.EN_PROCESO);

    /** CU-04, flujo 4.2: maximo de intentos para obtener un codigo que no exista. */
    private static final int MAX_INTENTOS_CODIGO = 3;

    /** Letras y numeros del codigo. Se omiten I, O, 0 y 1 porque se confunden al leerlos. */
    private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    /** Mensaje cuando no se logra generar un codigo unico (CU-04). */
    private static final String MSG_SIN_CODIGO =
            "No se pudo generar el código de trazabilidad. Intente nuevamente";

    /** Dependencias: Spring las entrega por el constructor. */
    private final OrdenPackingRepository ordenRepository;
    private final CajaRepository cajaRepository;
    private final LoteCosechaRepository loteRepository;
    private final LoteService loteService;
    private final BitacoraService bitacoraService;
    private final SecureRandom azar = new SecureRandom();

    /**
     * @param ordenRepository acceso a la tabla ORDEN_PACKING
     * @param cajaRepository acceso a la tabla CAJA
     * @param loteRepository acceso a la tabla LOTE_COSECHA
     * @param loteService calculo del stock no comprometido
     * @param bitacoraService para registrar cada operacion
     */
    public PackingService(OrdenPackingRepository ordenRepository, CajaRepository cajaRepository,
                          LoteCosechaRepository loteRepository, LoteService loteService,
                          BitacoraService bitacoraService) {
        this.ordenRepository = ordenRepository;
        this.cajaRepository = cajaRepository;
        this.loteRepository = loteRepository;
        this.loteService = loteService;
        this.bitacoraService = bitacoraService;
    }

    // =================================================================
    // CU-05  GENERAR ORDEN DE PACKING  (RF-02, RF-04)
    // =================================================================

    /**
     * CU-05, pasos 2 y 3: lotes con stock disponible para los filtros
     * indicados. Se excluyen los lotes inmovilizados.
     * @param fundo filtro por fundo (opcional)
     * @param variedad filtro por variedad (opcional)
     * @param calibre filtro por calibre (opcional)
     * @param fechaCosecha filtro por fecha (opcional)
     * @return lotes habilitados con stock disponible
     */
    public List<ResumenLote> listarLotesDisponibles(String fundo, String variedad, String calibre,
                                                    LocalDate fechaCosecha) {
        // [SECUENCIA CU-05 · 1.2] consultarLotes(filtros) → solo lotes habilitados y con stock
        List<ResumenLote> disponibles = new ArrayList<>();
        for (ResumenLote resumen : loteService.consultarCatalogo(fundo, variedad, calibre, fechaCosecha)) {
            // Solo lotes habilitados (ni inmovilizados ni despachados) y con stock.
            if (resumen.getLote().getEstado() == EstadoLote.HABILITADO && resumen.isConStock()) {
                disponibles.add(resumen);
            }
        }
        return disponibles;
    }

    /**
     * CU-05, pasos 6 a 9: valida y crea la orden en estado Pendiente.
     * @Transactional: si algo falla, no queda nada guardado.
     * @param idLote lote del que se empaca
     * @param cantidadKg kilos a empacar
     * @param presentacion presentacion pedida
     * @param observaciones indicaciones opcionales
     * @param supervisor Supervisor de Packing que genera la orden
     * @return la orden guardada, en estado Pendiente
     */
    @Transactional
    public OrdenPacking generarOrden(Long idLote, BigDecimal cantidadKg, String presentacion,
                                     String observaciones, Usuario supervisor) {
        LoteCosecha lote = loteService.obtener(idLote);

        // [SECUENCIA CU-05 · 3.1] validarCantidad(cantidad) → si algo no cumple, se muestra un mensaje y no se guarda nada
        // Precondicion de CU-05: el lote no debe estar inmovilizado.
        if (lote.estaInmovilizado()) {
            throw new ReglaNegocioException("El lote " + lote.getCodigoLote()
                    + " se encuentra inmovilizado y no admite nuevas órdenes de packing.");
        }
        // Supuesto: un lote despachado (CU-12) tampoco admite nuevas ordenes.
        if (lote.getEstado() == EstadoLote.DESPACHADO) {
            throw new ReglaNegocioException("El lote " + lote.getCodigoLote()
                    + " ya fue despachado y no admite nuevas órdenes de packing.");
        }
        if (cantidadKg == null || cantidadKg.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ReglaNegocioException("La cantidad requerida debe ser mayor que cero.");
        }
        if (cantidadKg.scale() > 2) {
            throw new ReglaNegocioException("La cantidad admite como máximo 2 decimales.");
        }
        presentacion = textoObligatorio(presentacion, "La presentación de empaque", 60);
        observaciones = textoOpcional(observaciones, "Las observaciones", 300);

        // [SECUENCIA CU-05 · 3.2] calcularStock(id) → se vuelve a calcular el stock disponible
        BigDecimal disponible = loteService.stockNoComprometido(lote);
        if (cantidadKg.compareTo(disponible) > 0) {
            // Flujo alterno 7.1 (texto del informe)
            throw new ReglaNegocioException("La cantidad solicitada (" + kg(cantidadKg)
                    + " kg) supera el stock disponible no comprometido del lote (" + kg(disponible)
                    + " kg). Ajuste la cantidad");
        }

        // [SECUENCIA CU-05 · 3.3] generarOrden(lote, cantidad) → se arma la orden en estado Pendiente
        OrdenPacking orden = new OrdenPacking();
        orden.setLote(lote);
        orden.setSupervisor(supervisor);
        orden.setCodigoOrden(siguienteCodigoDeOrden());
        orden.setCantidadKg(cantidadKg);
        orden.setPresentacion(presentacion);
        orden.setObservaciones(observaciones);
        // [SECUENCIA CU-05 · 3.4] guardar(orden) → INSERT en ORDEN_PACKING
        ordenRepository.save(orden);

        // [SECUENCIA CU-05 · 3.5] registrar(evento) → se avisa a la bitacora
        bitacoraService.registrar(AccionesBitacora.ORDEN_GENERADA, "OrdenPacking", orden.getId(),
                "Orden " + orden.getCodigoOrden() + " generada: " + kg(cantidadKg) + " kg del lote "
                        + lote.getCodigoLote() + ", presentación " + presentacion, Bitacora.EXITO);
        return orden;
    }

    // =================================================================
    // CONSULTAS DE ORDENES Y CAJAS
    // =================================================================

    /**
     * Ordenes del supervisor. Si estado es null, devuelve las de todos los estados.
     * @param supervisor supervisor en sesion
     * @param estado estado a filtrar (null = todos)
     * @return sus ordenes con sus valores calculados
     */
    public List<ResumenOrden> listarOrdenes(Usuario supervisor, EstadoOrden estado) {
        List<OrdenPacking> ordenes;
        // [SECUENCIA CU-06 · 1.2] listarOrdenes(EN_PROCESO) → ordenes del supervisor, filtradas por estado
        if (estado == null) {
            ordenes = ordenRepository.findBySupervisorOrderByFechaCreacionDesc(supervisor);
        } else {
            // [SECUENCIA CU-06 · 1.3] buscarPorEstado() → SELECT en ORDEN_PACKING
            ordenes = ordenRepository.findBySupervisorAndEstadoOrderByFechaCreacionDesc(supervisor, estado);
        }
        return resumirTodas(ordenes);
    }

    /**
     * CU-03, paso 2: ordenes Pendiente o En Proceso asignadas al Supervisor,
     * excluyendo las bloqueadas.
     * @param supervisor supervisor en sesion
     * @return sus ordenes activas
     */
    public List<ResumenOrden> listarOrdenesActivas(Usuario supervisor) {
        // [SECUENCIA CU-03 · 1.2] listarOrdenes() → ordenes Pendiente o En Proceso, sin las bloqueadas
        // [SECUENCIA CU-03 · 1.3] buscarActivas() → SELECT en ORDEN_PACKING
        return resumirTodas(ordenRepository
                .findBySupervisorAndEstadoInAndBloqueadaFalseOrderByFechaCreacionDesc(supervisor, ESTADOS_ACTIVOS));
    }

    /**
     * Busca una orden y comprueba que pertenezca al supervisor que la pide.
     * @param idOrden identificador de la orden
     * @param supervisor supervisor en sesion
     * @return la orden
     * @throws ReglaNegocioException si no existe o es de otro supervisor
     */
    public OrdenPacking obtenerOrden(Long idOrden, Usuario supervisor) {
        OrdenPacking orden = ordenRepository.findById(idOrden).orElse(null);
        if (orden == null || !orden.getSupervisor().getId().equals(supervisor.getId())) {
            throw new ReglaNegocioException("La orden solicitada no existe o no está asignada a su usuario.");
        }
        return orden;
    }

    /**
     * Calcula cajas, peso empacado y saldo de una orden.
     * @param orden la orden
     * @return resumen con sus valores calculados
     */
    public ResumenOrden resumir(OrdenPacking orden) {
        // [SECUENCIA CU-03 · 2.1] calcularSaldo(id) → saldo = cantidad de la orden - peso ya empacado
        // [SECUENCIA CU-03 · 2.3] sumarPeso(id) → suma el peso de las cajas de la orden
        BigDecimal empacado = sumarPeso(orden);
        // [SECUENCIA CU-03 · 2.2] getCantidad() → kilos pedidos en la orden
        BigDecimal cantidad = orden.getCantidadKg();
        return new ResumenOrden(orden, cajaRepository.countByOrden(orden), empacado,
                cantidad.subtract(empacado));
    }

    /**
     * Cajas de una orden, de la mas antigua a la mas nueva.
     * @param orden la orden
     * @return sus cajas
     */
    public List<Caja> listarCajas(OrdenPacking orden) {
        return cajaRepository.findByOrdenOrderByFechaHoraRegistroAsc(orden);
    }

    /**
     * Busca una caja y comprueba que su orden pertenezca al supervisor.
     * @param idCaja identificador de la caja
     * @param supervisor supervisor en sesion
     * @return la caja
     * @throws ReglaNegocioException si no existe o es de otro supervisor
     */
    public Caja obtenerCaja(Long idCaja, Usuario supervisor) {
        Caja caja = cajaRepository.findById(idCaja).orElse(null);
        if (caja == null || !caja.getOrden().getSupervisor().getId().equals(supervisor.getId())) {
            throw new ReglaNegocioException("La caja solicitada no existe o no pertenece a sus órdenes.");
        }
        return caja;
    }

    // =================================================================
    // CU-03  REGISTRAR CAJAS/PALLETS  +  CU-04  ASIGNAR CODIGO QR/BARRAS
    // =================================================================

    /** CU-03, paso 4: saldo restante = cantidad de la orden - peso de las cajas ya registradas. */
    public BigDecimal getSaldo(OrdenPacking orden) {
        // [SECUENCIA CU-03 · 3.3] getSaldo() → kilos que faltan empacar en la orden
        return orden.getCantidadKg().subtract(sumarPeso(orden));
    }

    /**
     * CU-03, paso 5: el peso es valido si es mayor que cero y no supera el saldo.
     * @param pesoNetoKg peso de la caja
     * @param saldo kilos que faltan empacar en la orden
     * @return true si el peso es valido
     */
    public boolean validarPeso(BigDecimal pesoNetoKg, BigDecimal saldo) {
        // [SECUENCIA CU-03 · 3.2] validarPeso(peso) → mayor que cero y sin pasar el saldo
        return pesoNetoKg.compareTo(BigDecimal.ZERO) > 0 && pesoNetoKg.compareTo(saldo) <= 0;
    }

    /**
     * Suma del peso neto de las cajas registradas bajo la orden (CU-07, paso 2).
     * @param orden la orden
     * @return suma del peso neto (cero si no tiene cajas)
     */
    public BigDecimal sumarPeso(OrdenPacking orden) {
        // [SECUENCIA CU-07 · 2.4] sumarPeso(id) → SELECT SUM del peso en CAJA
        BigDecimal suma = cajaRepository.sumarPesoPorOrden(orden);
        return (suma == null) ? BigDecimal.ZERO : suma;
    }

    /**
     * CU-03, pasos 5 a 10. Devuelve la caja ya guardada, con su codigo.
     * @param idOrden orden a la que pertenece la caja
     * @param tipoUnidad caja o pallet
     * @param pesoNetoKg peso neto en kg
     * @param tipoEmpaque material del empaque
     * @param presentacion presentacion comercial
     * @param supervisor supervisor que la registra
     * @return la caja guardada, con su codigo de trazabilidad
     */
    @Transactional
    public Caja registrarCaja(Long idOrden, TipoUnidad tipoUnidad, BigDecimal pesoNetoKg,
                              String tipoEmpaque, String presentacion, Usuario supervisor) {
        // [SECUENCIA CU-03 · 4.1] registrar(caja) → empieza el registro de la caja
        // [SECUENCIA CU-04 · 2.1] registrar(caja) → empieza el registro de la caja
        OrdenPacking orden = obtenerOrden(idOrden, supervisor);

        // Precondiciones de CU-03: orden Pendiente o En Proceso, y no bloqueada.
        if (orden.isBloqueada()) {
            throw new ReglaNegocioException("La Orden " + orden.getCodigoOrden()
                    + " está bloqueada porque su lote fue inmovilizado. No admite nuevas cajas.");
        }
        if (!orden.estaActiva()) {
            throw new ReglaNegocioException("La Orden " + orden.getCodigoOrden()
                    + " ya fue completada y no admite nuevas cajas.");
        }
        // Supuesto: un lote despachado (CU-12) ya salio en un contenedor y no admite nuevas cajas.
        if (orden.getLote().getEstado() == EstadoLote.DESPACHADO) {
            throw new ReglaNegocioException("El lote " + orden.getLote().getCodigoLote()
                    + " ya fue despachado y no admite nuevas cajas.");
        }

        // Paso 5 / flujo 5.2: datos completos.
        if (tipoUnidad == null) {
            throw new ReglaNegocioException("Indique si la unidad es una caja o un pallet.");
        }
        if (pesoNetoKg == null || pesoNetoKg.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ReglaNegocioException("El peso neto debe ser mayor que cero.");
        }
        if (pesoNetoKg.scale() > 2 || pesoNetoKg.compareTo(new BigDecimal("999999.99")) > 0) {
            throw new ReglaNegocioException("El peso neto admite como máximo 2 decimales y 6 cifras enteras.");
        }
        tipoEmpaque = textoObligatorio(tipoEmpaque, "El tipo de empaque", 60);
        presentacion = textoObligatorio(presentacion, "La presentación", 60);

        // Paso 5 / flujo 5.1: el peso no puede superar el saldo restante (pasos 3.2 y 3.3 del diagrama).
        BigDecimal saldo = getSaldo(orden);
        if (!validarPeso(pesoNetoKg, saldo)) {
            throw new ReglaNegocioException("El peso ingresado (" + kg(pesoNetoKg)
                    + " kg) supera el saldo restante de la Orden " + orden.getCodigoOrden()
                    + ". Saldo disponible: " + kg(saldo) + " kg");
        }

        // Paso 7: CU-04 asigna el codigo unico.
        // [SECUENCIA CU-03 · 4.2] asignarQR() → pide un codigo unico (CU-04)
        // [SECUENCIA CU-04 · 2.2] asignarCodigoQR(caja) → pide un codigo unico
        String codigo = asignarCodigoQR(orden);

        // Paso 8: se guarda la caja, ligada a la orden (y por ella al lote: RN01).
        Caja caja = new Caja();
        caja.setOrden(orden);
        caja.setUsuarioRegistro(supervisor);
        caja.setCodigoTrazabilidad(codigo);
        caja.setTipoUnidad(tipoUnidad);
        caja.setPesoNetoKg(pesoNetoKg);
        caja.setTipoEmpaque(tipoEmpaque);
        caja.setPresentacion(presentacion);
        // [SECUENCIA CU-03 · 4.3] guardar(caja, cod) → INSERT en CAJA
        cajaRepository.save(caja);

        // Paso 9: con la primera caja, la orden pasa de Pendiente a En Proceso.
        // [SECUENCIA CU-03 · 4.4] actualizarEstado() → solo con la primera caja
        if (orden.getEstado() == EstadoOrden.PENDIENTE) {
            // [SECUENCIA CU-03 · 4.5] cambiarEstado() → UPDATE en ORDEN_PACKING (En Proceso)
            orden.cambiarEstado(EstadoOrden.EN_PROCESO);
            ordenRepository.save(orden);
        }

        // Paso 10: bitacora.
        // [SECUENCIA CU-03 · 4.6] registrar(evento) → se avisa a la bitacora
        // [SECUENCIA CU-04 · 2.10] registrar(evento) → se avisa a la bitacora
        bitacoraService.registrar(AccionesBitacora.CAJA_REGISTRADA, "Caja", caja.getId(),
                "Unidad registrada: " + tipoUnidad.getEtiqueta() + " " + codigo + ", " + kg(pesoNetoKg)
                        + " kg, orden " + orden.getCodigoOrden() + ", lote " + orden.getLote().getCodigoLote(),
                Bitacora.EXITO);
        return caja;
    }

    /**
     * CU-04: genera un codigo unico de trazabilidad para una unidad de la orden.
     * Si el codigo ya existe, genera otro (hasta 3 intentos).
     * @param orden orden a la que pertenecera la caja
     * @return el codigo unico generado (CJ-...)
     */
    public String asignarCodigoQR(OrdenPacking orden) {
        // Paso 2 / flujo 2.1: la orden debe estar vinculada a un lote y en un estado valido.
        // [SECUENCIA CU-04 · 2.3] validarVinculacion(orden) → la orden debe tener lote y estar activa
        // [SECUENCIA CU-04 · 2.4] getEstado() → estado de la orden (Pendiente o En Proceso)
        // [SECUENCIA CU-04 · 2.5] getLote() → lote de la orden
        if (orden.getLote() == null || !orden.estaActiva()) {
            bitacoraService.registrar(AccionesBitacora.ERROR_CODIGO_TRAZABILIDAD, "OrdenPacking", orden.getId(),
                    "Vinculación inválida al asignar código: la orden " + orden.getCodigoOrden()
                            + " no está vinculada a un lote o no está en un estado válido", Bitacora.FALLO);
            throw new ReglaNegocioException(MSG_SIN_CODIGO);
        }

        for (int intento = 1; intento <= MAX_INTENTOS_CODIGO; intento++) {
            // [SECUENCIA CU-04 · 2.6] generarCodigo() → codigo al azar como CJ-7KQ2M9XA
            String codigo = generarCodigo();
            // [SECUENCIA CU-04 · 2.7] verificarUnicidad(cod) → que ninguna otra caja lo tenga
            if (esUnico(codigo)) {
                return codigo;
            }
            // flujo 4.1: codigo duplicado -> se descarta y se genera uno nuevo
        }

        // Flujo 4.2: limite de regeneracion alcanzado.
        bitacoraService.registrar(AccionesBitacora.ERROR_CODIGO_TRAZABILIDAD, "OrdenPacking", orden.getId(),
                "Límite de regeneración alcanzado: no se obtuvo un código único tras "
                        + MAX_INTENTOS_CODIGO + " intentos", Bitacora.FALLO);
        throw new ReglaNegocioException(MSG_SIN_CODIGO);
    }

    /**
     * CU-04, paso 4: un codigo es unico si todavia no existe en el Registro de Cajas.
     * @param codigo codigo generado
     * @return true si nadie mas lo tiene
     */
    public boolean esUnico(String codigo) {
        // [SECUENCIA CU-04 · 2.8] existeCodigo(cod) → SELECT en CAJA
        return !cajaRepository.existsByCodigoTrazabilidad(codigo);
    }

    /** Arma un codigo como CJ-7KQ2M9XA: prefijo + 8 caracteres al azar. */
    private String generarCodigo() {
        StringBuilder codigo = new StringBuilder("CJ-");
        for (int i = 0; i < 8; i++) {
            codigo.append(ALFABETO.charAt(azar.nextInt(ALFABETO.length())));
        }
        return codigo.toString();
    }

    // =================================================================
    // CU-06  COMPLETAR ORDEN  +  CU-07  DESCONTAR INVENTARIO  (RF-03)
    // =================================================================

    /**
     * CU-06, pasos 7 a 9. El cambio de estado y el descuento de inventario
     * son UNA sola transaccion: o se hacen los dos, o no se hace ninguno.
     * @param idOrden orden que se completa
     * @param supervisor supervisor en sesion
     * @return la orden completada
     */
    @Transactional
    public OrdenPacking completarOrden(Long idOrden, Usuario supervisor) {
        // [SECUENCIA CU-06 · 4.1] completar(id) → empieza a completar la orden
        // [SECUENCIA CU-07 · 2.1] completar(id) → empieza a completar la orden
        OrdenPacking orden = obtenerOrden(idOrden, supervisor);

        if (orden.getEstado() == EstadoOrden.COMPLETADO) {
            throw new ReglaNegocioException("La Orden " + orden.getCodigoOrden() + " ya fue completada.");
        }
        if (orden.isBloqueada()) {
            throw new ReglaNegocioException("La Orden " + orden.getCodigoOrden()
                    + " está bloqueada porque su lote fue inmovilizado. No se puede completar.");
        }
        // Flujo alterno 4.1: no hay cajas registradas bajo la orden.
        // [SECUENCIA CU-06 · 3.1] validarCajas(id) → la orden debe tener al menos una caja
        // [SECUENCIA CU-06 · 3.2] contarCajas(id) → SELECT COUNT en CAJA
        if (cajaRepository.countByOrden(orden) == 0) {
            throw new ReglaNegocioException("No se puede completar la orden: no se han registrado "
                    + "cajas/pallets. Registre al menos una unidad");
        }

        // Paso 7: la orden pasa a Completado.
        // [SECUENCIA CU-06 · 4.2] cambiarEstado(COMPLETADO) → UPDATE en ORDEN_PACKING
        orden.cambiarEstado(EstadoOrden.COMPLETADO);
        ordenRepository.save(orden);

        // Paso 8: CU-07 descuenta del lote el peso total empacado.
        // [SECUENCIA CU-07 · 2.3] calcularPeso(id) → peso total de las cajas de la orden
        BigDecimal pesoTotal = sumarPeso(orden);
        // [SECUENCIA CU-06 · 4.3] descontarInventario(orden) → se descuenta del lote (CU-07)
        // [SECUENCIA CU-07 · 2.2] descontarInventario(orden) → se descuenta del lote
        BigDecimal stockResultante = descontarStock(orden.getLote(), orden, pesoTotal);

        // Paso 9: bitacora del cambio de estado.
        // [SECUENCIA CU-06 · 4.5] registrar(evento) → se avisa a la bitacora
        bitacoraService.registrar(AccionesBitacora.ORDEN_COMPLETADA, "OrdenPacking", orden.getId(),
                "Orden " + orden.getCodigoOrden() + " completada con " + kg(pesoTotal) + " kg empacados. "
                        + "Stock del lote " + orden.getLote().getCodigoLote() + ": " + kg(stockResultante) + " kg",
                Bitacora.EXITO);
        return orden;
    }

    /**
     * CU-07: descuenta del Catalogo de Lotes el peso neto procesado.
     * Devuelve el stock resultante.
     *
     * Flujo 4.1: si el peso procesado supera el stock actual, se registra la
     * inconsistencia y se lanza una excepcion. Como estamos dentro de la
     * transaccion de completarOrden(), TODO se deshace: la orden vuelve a
     * quedar "En Proceso" (CU-06, flujo 8.1) y el stock no cambia.
     * @param lote lote del que se descuenta
     * @param orden orden que se completa
     * @param pesoTotal peso neto total de sus cajas
     * @return el stock que queda en el lote
     */
    private BigDecimal descontarStock(LoteCosecha lote, OrdenPacking orden, BigDecimal pesoTotal) {
        // [SECUENCIA CU-07 · 2.6] getStock() → stock actual del lote
        BigDecimal stockAnterior = lote.getStockActualKg();

        // [SECUENCIA CU-07 · 2.5] validarStock(lote, peso) → el peso no puede ser mayor que el stock
        if (pesoTotal.compareTo(stockAnterior) > 0) {
            bitacoraService.registrar(AccionesBitacora.INCONSISTENCIA_INVENTARIO, "LoteCosecha", lote.getId(),
                    "Inconsistencia de inventario: la orden " + orden.getCodigoOrden() + " procesó "
                            + kg(pesoTotal) + " kg pero el lote " + lote.getCodigoLote() + " solo tiene "
                            + kg(stockAnterior) + " kg", Bitacora.FALLO);
            throw new ReglaNegocioException("No se pudo actualizar el inventario. La orden se mantiene En Proceso");
        }

        // [SECUENCIA CU-07 · 2.7] actualizarStock(lote, peso) → se resta el peso y se guarda el lote
        // [SECUENCIA CU-06 · 4.4] descontarStock(peso) → stock = stock - peso
        // [SECUENCIA CU-07 · 2.8] descontarStock(peso) → stock = stock - peso
        lote.descontarStock(pesoTotal);
        loteRepository.save(lote);

        // [SECUENCIA CU-07 · 2.9] registrar(evento) → se avisa a la bitacora
        bitacoraService.registrar(AccionesBitacora.DESCUENTO_INVENTARIO, "LoteCosecha", lote.getId(),
                "Lote " + lote.getCodigoLote() + ", orden " + orden.getCodigoOrden() + ": stock anterior "
                        + kg(stockAnterior) + " kg, peso descontado " + kg(pesoTotal) + " kg, stock resultante "
                        + kg(lote.getStockActualKg()) + " kg", Bitacora.EXITO);
        return lote.getStockActualKg();
    }

    // =================================================================
    // Metodos privados de apoyo
    // =================================================================

    /**
     * Arma el resumen de cada orden de la lista.
     * @param ordenes ordenes a resumir
     * @return lista de resumenes
     */
    private List<ResumenOrden> resumirTodas(List<OrdenPacking> ordenes) {
        List<ResumenOrden> resumenes = new ArrayList<>();
        for (OrdenPacking orden : ordenes) {
            resumenes.add(resumir(orden));
        }
        return resumenes;
    }

    /**
     * Codigo correlativo de orden: OP-<anio>-<numero de 5 cifras>.
     * Es el numero mas alto del anio + 1 (ver Correlativo).
     * @return el siguiente codigo de orden libre
     */
    private String siguienteCodigoDeOrden() {
        String prefijo = "OP-" + LocalDate.now().getYear() + "-";
        String masAlto = ordenRepository.buscarCodigoMasAlto(Correlativo.patron(prefijo), prefijo.length() + 5);
        return Correlativo.siguiente(prefijo, masAlto, 5);
    }

    /**
     * Exige que un texto no este vacio y no supere el largo maximo.
     * @param valor texto escrito
     * @param nombreCampo nombre del campo para el mensaje de error
     * @param maximo cantidad maxima de caracteres
     * @return el texto sin espacios al inicio ni al final
     */
    private String textoObligatorio(String valor, String nombreCampo, int maximo) {
        if (valor == null || valor.isBlank()) {
            throw new ReglaNegocioException(nombreCampo + " es un dato obligatorio.");
        }
        return textoOpcional(valor, nombreCampo, maximo);
    }

    /**
     * Texto opcional: si esta vacio devuelve null; si no, revisa el largo maximo.
     * @param valor texto escrito
     * @param nombreCampo nombre del campo para el mensaje de error
     * @param maximo cantidad maxima de caracteres
     * @return el texto limpio o null
     */
    private String textoOpcional(String valor, String nombreCampo, int maximo) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        valor = valor.trim();
        if (valor.length() > maximo) {
            throw new ReglaNegocioException(nombreCampo + " no puede superar los " + maximo + " caracteres.");
        }
        return valor;
    }

    /**
     * Da formato a los kilos con 2 decimales para los mensajes: 1200.5 -> "1200.50".
     * @param valor kilos
     * @return texto con 2 decimales
     */
    private String kg(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
