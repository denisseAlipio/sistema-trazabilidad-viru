package com.viru.trazabilidad.controller;

import com.viru.trazabilidad.exception.ReglaNegocioException;
import com.viru.trazabilidad.model.Caja;
import com.viru.trazabilidad.model.OrdenPacking;
import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.model.enums.TipoUnidad;
import com.viru.trazabilidad.service.CodigoQrService;
import com.viru.trazabilidad.service.PackingService;
import com.viru.trazabilidad.service.UsuarioService;
import java.math.BigDecimal;
import java.security.Principal;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controlador del Supervisor de Packing: CU-03 Registrar Cajas/Pallets y
 * CU-04 Asignar Codigo QR/Barras (etiqueta e imagenes).
 */
@Controller
@RequestMapping("/packing")
public class CajaController {

    /** Dependencias: Spring las entrega por el constructor. */
    private final PackingService packingService;
    private final CodigoQrService codigoQrService;
    private final UsuarioService usuarioService;

    /**
     * @param packingService reglas de packing (ordenes y cajas)
     * @param codigoQrService dibuja el QR y el codigo de barras
     * @param usuarioService para saber quien es el supervisor en sesion
     */
    public CajaController(PackingService packingService, CodigoQrService codigoQrService,
                          UsuarioService usuarioService) {
        this.packingService = packingService;
        this.codigoQrService = codigoQrService;
        this.usuarioService = usuarioService;
    }

    /**
     * CU-03, pasos 1 y 2: ordenes Pendiente o En Proceso del supervisor, sin las bloqueadas.
     * @param principal supervisor con sesion iniciada
     * @param model datos que se envian a la pantalla
     * @return la pantalla packing/cajas
     */
    @GetMapping("/cajas")
    public String ordenesActivas(Principal principal, Model model) {
        // [SECUENCIA CU-03 · 1.1] abrir() → se abre la pantalla de registro de cajas
        // [SECUENCIA CU-04 · 1.1] abrir() → se abre la pantalla de registro de cajas
        model.addAttribute("ordenes", packingService.listarOrdenesActivas(supervisorActual(principal)));
        return "packing/cajas";
    }

    /**
     * CU-03, pasos 3 a 5: datos del lote, saldo restante y formulario de la caja.
     * @param idOrden orden elegida
     * @param principal supervisor con sesion iniciada
     * @param model datos que se envian a la pantalla
     * @return la pantalla packing/caja-nueva
     */
    @GetMapping("/ordenes/{idOrden}/cajas/nueva")
    public String formulario(@PathVariable Long idOrden, Principal principal, Model model) {
        prepararFormulario(idOrden, principal, model);
        return "packing/caja-nueva";
    }

    /**
     * CU-03, pasos 6 a 11: registra la caja y muestra su etiqueta con el codigo.
     * @param idOrden orden a la que pertenece la caja
     * @param tipoUnidad caja o pallet
     * @param pesoNetoKg peso neto en kg
     * @param tipoEmpaque material del empaque
     * @param presentacion presentacion comercial
     * @param principal supervisor con sesion iniciada
     * @param model datos para volver a mostrar el formulario si hay error
     * @param mensajes mensaje de confirmacion
     * @return redireccion a la etiqueta, o el formulario con el error
     */
    @PostMapping("/ordenes/{idOrden}/cajas")
    public String registrarCaja(@PathVariable Long idOrden,
                                @RequestParam(required = false) TipoUnidad tipoUnidad,
                                @RequestParam(required = false) BigDecimal pesoNetoKg,
                                @RequestParam(required = false) String tipoEmpaque,
                                @RequestParam(required = false) String presentacion,
                                Principal principal, Model model, RedirectAttributes mensajes) {
        try {
            Caja caja = packingService.registrarCaja(idOrden, tipoUnidad, pesoNetoKg, tipoEmpaque,
                    presentacion, supervisorActual(principal));
            // [SECUENCIA CU-03 · 4.8] mostrar(etiquetaQR) → se abre la etiqueta de la caja
            mensajes.addFlashAttribute("exito", "Unidad registrada (" + caja.getTipoUnidad().getEtiqueta()
                    + ") con el código " + caja.getCodigoTrazabilidad() + ".");
            return "redirect:/packing/cajas/" + caja.getId();

        } catch (ReglaNegocioException error) {
            // CU-03, flujos 5.1 y 5.2: "Retorna al paso 5".
            model.addAttribute("error", error.getMessage());
            prepararFormulario(idOrden, principal, model);
            return "packing/caja-nueva";
        }
    }

    /**
     * CU-03, paso 11: muestra el codigo QR/Barras generado para su impresion.
     * @param id identificador de la caja
     * @param principal supervisor con sesion iniciada
     * @param model datos que se envian a la pantalla
     * @return la pantalla packing/etiqueta
     */
    @GetMapping("/cajas/{id}")
    public String etiqueta(@PathVariable Long id, Principal principal, Model model) {
        // [SECUENCIA CU-04 · 2.12] mostrar(etiqueta, QR, barras) → pantalla packing/etiqueta.html
        Caja caja = packingService.obtenerCaja(id, supervisorActual(principal));
        model.addAttribute("caja", caja);
        model.addAttribute("resumen", packingService.resumir(caja.getOrden()));
        return "packing/etiqueta";
    }

    /**
     * Imagen PNG del codigo QR de una caja.
     * @ResponseBody: lo que devuelve el metodo NO es el nombre de una plantilla,
     * sino el contenido de la respuesta (aqui, los bytes de la imagen).
     * @param id identificador de la caja
     * @param principal supervisor con sesion iniciada
     * @return la imagen PNG del codigo QR
     */
    @GetMapping(value = "/cajas/{id}/qr.png", produces = MediaType.IMAGE_PNG_VALUE)
    @ResponseBody
    public byte[] imagenQr(@PathVariable Long id, Principal principal) {
        Caja caja = packingService.obtenerCaja(id, supervisorActual(principal));
        // [SECUENCIA CU-04 · 2.9] generarRepresentacion(cod) → dibuja el QR (y en imagenBarras(), el codigo de barras)
        return codigoQrService.generarQR(caja.getCodigoTrazabilidad());
    }

    /**
     * Imagen PNG del codigo de barras de una caja.
     * @param id identificador de la caja
     * @param principal supervisor con sesion iniciada
     * @return la imagen PNG del codigo de barras
     */
    @GetMapping(value = "/cajas/{id}/barras.png", produces = MediaType.IMAGE_PNG_VALUE)
    @ResponseBody
    public byte[] imagenBarras(@PathVariable Long id, Principal principal) {
        Caja caja = packingService.obtenerCaja(id, supervisorActual(principal));
        return codigoQrService.generarBarras(caja.getCodigoTrazabilidad());
    }

    /**
     * Carga en el modelo el resumen de la orden y los tipos de unidad.
     * @param idOrden orden elegida
     * @param principal supervisor con sesion iniciada
     * @param model datos que se envian a la pantalla
     */
    private void prepararFormulario(Long idOrden, Principal principal, Model model) {
        OrdenPacking orden = packingService.obtenerOrden(idOrden, supervisorActual(principal));
        model.addAttribute("resumen", packingService.resumir(orden));
        model.addAttribute("tiposUnidad", TipoUnidad.values());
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
