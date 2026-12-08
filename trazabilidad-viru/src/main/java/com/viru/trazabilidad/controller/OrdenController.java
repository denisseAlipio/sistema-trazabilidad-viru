package com.viru.trazabilidad.controller;

import com.viru.trazabilidad.exception.ReglaNegocioException;
import com.viru.trazabilidad.model.OrdenPacking;
import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.model.enums.EstadoOrden;
import com.viru.trazabilidad.service.LoteService;
import com.viru.trazabilidad.service.PackingService;
import com.viru.trazabilidad.service.UsuarioService;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controlador del Supervisor de Packing: catalogo de lotes (RF-04),
 * CU-05 Generar Orden y CU-06 Completar Orden de Packing. URL /packing.
 */
@Controller
@RequestMapping("/packing")
public class OrdenController {

    /** Dependencias: Spring las entrega por el constructor. */
    private final PackingService packingService;
    private final LoteService loteService;
    private final UsuarioService usuarioService;

    /**
     * @param packingService reglas de packing
     * @param loteService catalogo de lotes
     * @param usuarioService para saber quien es el supervisor en sesion
     */
    public OrdenController(PackingService packingService, LoteService loteService,
                           UsuarioService usuarioService) {
        this.packingService = packingService;
        this.loteService = loteService;
        this.usuarioService = usuarioService;
    }

    /**
     * RF-04: Catalogo de Lotes con filtros y stock.
     * @param fundo filtro por fundo (opcional)
     * @param variedad filtro por variedad (opcional)
     * @param calibre filtro por calibre (opcional)
     * @param fechaCosecha filtro por fecha de cosecha (opcional)
     * @param model datos que se envian a la pantalla
     * @return la pantalla packing/lotes
     */
    @GetMapping("/lotes")
    public String catalogo(@RequestParam(required = false) String fundo,
                           @RequestParam(required = false) String variedad,
                           @RequestParam(required = false) String calibre,
                           @RequestParam(required = false)
                           @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCosecha,
                           Model model) {
        model.addAttribute("lotes", loteService.consultarCatalogo(fundo, variedad, calibre, fechaCosecha));
        return "packing/lotes";
    }

    /**
     * Lista de ordenes del supervisor, con filtro opcional por estado.
     * @param estado estado a filtrar (opcional)
     * @param principal supervisor con sesion iniciada
     * @param model datos que se envian a la pantalla
     * @return la pantalla packing/ordenes
     */
    @GetMapping("/ordenes")
    public String listar(@RequestParam(required = false) EstadoOrden estado, Principal principal, Model model) {
        // [SECUENCIA CU-06 · 1.1] abrir() → se abre la lista de ordenes (filtro En Proceso)
        // [SECUENCIA CU-07 · 1.1] abrir() → se abre la lista de ordenes
        model.addAttribute("ordenes", packingService.listarOrdenes(supervisorActual(principal), estado));
        model.addAttribute("estados", EstadoOrden.values());
        model.addAttribute("estadoElegido", estado);
        return "packing/ordenes";
    }

    /**
     * CU-05, pasos 1 a 5: catalogo con filtros y, al elegir un lote, el formulario.
     * @param fundo filtro por fundo (opcional)
     * @param variedad filtro por variedad (opcional)
     * @param calibre filtro por calibre (opcional)
     * @param fechaCosecha filtro por fecha de cosecha (opcional)
     * @param idLote lote elegido (opcional)
     * @param model datos que se envian a la pantalla
     * @return la pantalla packing/orden-nueva
     */
    @GetMapping("/ordenes/nueva")
    public String nueva(@RequestParam(required = false) String fundo,
                        @RequestParam(required = false) String variedad,
                        @RequestParam(required = false) String calibre,
                        @RequestParam(required = false)
                        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCosecha,
                        @RequestParam(required = false) Long idLote,
                        Model model) {
        // [SECUENCIA CU-05 · 1.1] abrir() → se abre la pantalla de nueva orden
        model.addAttribute("lotes", packingService.listarLotesDisponibles(fundo, variedad, calibre, fechaCosecha));
        if (idLote != null) {
            // Se eligio un lote con «Seleccionar» (paso 2.0): se calcula su stock (paso 2.1)
            model.addAttribute("seleccionado", loteService.resumir(loteService.obtener(idLote)));
        }
        return "packing/orden-nueva";
    }

    /**
     * CU-05, pasos 6 a 10: genera la orden.
     * @param idLote lote elegido
     * @param cantidadKg cantidad a empacar en kg
     * @param presentacion presentacion pedida
     * @param observaciones indicaciones opcionales
     * @param principal supervisor con sesion iniciada
     * @param model datos para volver a mostrar el formulario si hay error
     * @param mensajes mensaje de confirmacion
     * @return redireccion a la orden generada, o el formulario con el error
     */
    @PostMapping("/ordenes")
    public String generar(@RequestParam Long idLote,
                          @RequestParam(required = false) BigDecimal cantidadKg,
                          @RequestParam(required = false) String presentacion,
                          @RequestParam(required = false) String observaciones,
                          Principal principal, Model model, RedirectAttributes mensajes) {
        // Llega el boton «Generar Orden» (paso 3.0). Los pasos 3.1 a 3.6 estan en PackingService.generarOrden().
        try {
            OrdenPacking orden = packingService.generarOrden(idLote, cantidadKg, presentacion, observaciones,
                    supervisorActual(principal));
            // [SECUENCIA CU-05 · 3.7] mostrar(orden) → mensaje de exito y se abre la orden
            mensajes.addFlashAttribute("exito", "Orden " + orden.getCodigoOrden() + " generada en estado Pendiente.");
            return "redirect:/packing/ordenes/" + orden.getId();

        } catch (ReglaNegocioException error) {
            // Si la validacion falla (por ejemplo, mas kilos que el stock), no se guarda nada.
            // Se vuelve a mostrar el formulario con el mensaje (CU-05, flujo 7.1: "Retorna al paso 5").
            model.addAttribute("error", error.getMessage());
            model.addAttribute("lotes", packingService.listarLotesDisponibles(null, null, null, null));
            model.addAttribute("seleccionado", loteService.resumir(loteService.obtener(idLote)));
            return "packing/orden-nueva";
        }
    }

    /**
     * Resumen de una orden con sus cajas (CU-05, paso 10 y CU-06, paso 3).
     * @param id identificador de la orden
     * @param principal supervisor con sesion iniciada
     * @param model datos que se envian a la pantalla
     * @return la pantalla packing/orden
     */
    @GetMapping("/ordenes/{id}")
    public String ver(@PathVariable Long id, Principal principal, Model model) {
        // [SECUENCIA CU-06 · 2.1] obtenerResumen(id) → se juntan los datos de la orden
        // [SECUENCIA CU-06 · 2.2] getDatos() → SELECT de la orden en ORDEN_PACKING
        OrdenPacking orden = packingService.obtenerOrden(id, supervisorActual(principal));
        model.addAttribute("resumen", packingService.resumir(orden));
        // [SECUENCIA CU-06 · 2.3] listarCajas(id) → SELECT de sus cajas en CAJA
        model.addAttribute("cajas", packingService.listarCajas(orden));
        return "packing/orden";
    }

    /**
     * CU-06, pasos 6 a 10: completa la orden y descuenta el inventario (CU-07).
     * @param id identificador de la orden
     * @param principal supervisor con sesion iniciada
     * @param mensajes mensaje de confirmacion o error
     * @return redireccion a la orden
     */
    @PostMapping("/ordenes/{id}/completar")
    public String completar(@PathVariable Long id, Principal principal, RedirectAttributes mensajes) {
        try {
            OrdenPacking orden = packingService.completarOrden(id, supervisorActual(principal));
            // [SECUENCIA CU-06 · 4.7] mostrar(mensaje) → «Orden completada exitosamente. Inventario actualizado»
            // [SECUENCIA CU-07 · 2.11] mostrar(mensaje) → «Orden completada exitosamente. Inventario actualizado»
            mensajes.addFlashAttribute("exito", "Orden " + orden.getCodigoOrden()
                    + " completada exitosamente. Inventario actualizado");
        } catch (ReglaNegocioException error) {
            mensajes.addFlashAttribute("error", error.getMessage());
        }
        return "redirect:/packing/ordenes/" + id;
    }

    /**
     * Busca en la tabla USUARIO al supervisor que tiene la sesion iniciada.
     * @param principal datos de la sesion
     * @return el usuario supervisor
     */
    private Usuario supervisorActual(Principal principal) {
        return usuarioService.buscarPorUsername(principal.getName());
    }
}
