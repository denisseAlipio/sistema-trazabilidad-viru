package com.viru.trazabilidad.controller;

import com.viru.trazabilidad.exception.ReglaNegocioException;
import com.viru.trazabilidad.model.CertificadoFitosanitario;
import com.viru.trazabilidad.model.CertificadoTrazabilidad;
import com.viru.trazabilidad.model.ContenedorReefer;
import com.viru.trazabilidad.model.LoteCosecha;
import com.viru.trazabilidad.model.ManifiestoCarga;
import com.viru.trazabilidad.service.CertificacionService;
import com.viru.trazabilidad.service.DespachoService;
import com.viru.trazabilidad.service.ProtocoloFrioService;
import com.viru.trazabilidad.service.UsuarioService;
import java.math.BigDecimal;
import java.security.Principal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controlador de Despacho Reefer (Jefe de Despacho): CU-12 Generar
 * Manifiesto de Carga y CU-13 Registrar Parametros Reefer.
 * Pantallas: i_despachoReefer (reefer.html) e i_parametrosReefer (parametros.html).
 */
@Controller
@RequestMapping("/despacho")
public class DespachoController {

    /** Dependencias: Spring las entrega por el constructor. */
    private final DespachoService despachoService;
    private final ProtocoloFrioService protocoloFrioService;
    private final CertificacionService certificacionService;
    private final UsuarioService usuarioService;

    /**
     * @param despachoService reglas del despacho (CU-12)
     * @param protocoloFrioService rangos y parametros Reefer (CU-13)
     * @param certificacionService consulta de certificados
     * @param usuarioService para saber quien es el Jefe de Despacho en sesion
     */
    public DespachoController(DespachoService despachoService, ProtocoloFrioService protocoloFrioService,
                              CertificacionService certificacionService, UsuarioService usuarioService) {
        this.despachoService = despachoService;
        this.protocoloFrioService = protocoloFrioService;
        this.certificacionService = certificacionService;
        this.usuarioService = usuarioService;
    }

    // =================================================================
    // CU-12, pasos 1 a 3: "Nuevo Manifiesto" y seleccion de lotes
    // =================================================================

    /**
     * GET /despacho/reefer: lotes disponibles para un nuevo manifiesto (CU-12, pasos 1 y 2).
     * @param model datos que se envian a la pantalla
     * @return la pantalla despacho/reefer
     */
    @GetMapping("/reefer")
    public String nuevoManifiesto(Model model) {
        // [SECUENCIA CU-12 · 1.1] abrir() → abre la pantalla Despacho Reefer
        // [SECUENCIA CU-13 · 1.1] abrir() → abre la pantalla Despacho Reefer
        model.addAttribute("certificados", despachoService.listarLotes());
        return "despacho/reefer";
    }

    /**
     * CU-12, pasos 3 a 6: valida la seleccion, verifica la vigencia en SENASA
     * y abre el formulario de parametros Reefer (CU-13, pasos 1 y 2).
     * @param lotes identificadores de los lotes marcados
     * @param numeroContenedor codigo del contenedor Reefer
     * @param model datos que se envian a la pantalla
     * @return la pantalla de parametros, o de vuelta a la seleccion con el error
     */
    @PostMapping("/reefer/parametros")
    public String abrirParametros(@RequestParam(required = false) List<Long> lotes,
                                  @RequestParam(required = false) String numeroContenedor,
                                  Model model) {
        try {
            List<LoteCosecha> seleccion = despachoService.validarSeleccion(lotes);
            String contenedor = protocoloFrioService.normalizarContenedor(numeroContenedor);
            // Se verifica la vigencia aqui tambien, para avisar antes de pedir los parametros
            // (el paso del diagrama, CU-12 2.2, esta en DespachoService.generarManifiesto).
            despachoService.verificarVigencia(seleccion);
            // [SECUENCIA CU-13 · 2.1] abrir(producto) → abre la pantalla de parametros con los rangos del producto
            prepararFormulario(model, seleccion, contenedor);
            return "despacho/parametros";

        } catch (ReglaNegocioException error) {
            model.addAttribute("error", error.getMessage());
            model.addAttribute("certificados", despachoService.listarLotes());
            model.addAttribute("seleccionados", (lotes == null) ? new ArrayList<Long>() : lotes);
            model.addAttribute("numeroContenedor", numeroContenedor);
            return "despacho/reefer";
        }
    }

    /**
     * CU-13, pasos 3 a 8: valida y registra los parametros; luego habilita el manifiesto.
     * @param lotes identificadores de los lotes elegidos
     * @param numeroContenedor codigo del contenedor
     * @param temperatura temperatura set point en °C
     * @param humedad humedad relativa en %
     * @param precinto numero de precinto de aduanas
     * @param model datos que se envian a la pantalla
     * @return la pantalla de parametros (con los datos registrados o con el error)
     */
    @PostMapping("/reefer/parametros/registrar")
    public String registrarParametros(@RequestParam(required = false) List<Long> lotes,
                                      @RequestParam String numeroContenedor,
                                      @RequestParam(required = false) BigDecimal temperatura,
                                      @RequestParam(required = false) BigDecimal humedad,
                                      @RequestParam(required = false) String precinto,
                                      Model model) {
        List<LoteCosecha> seleccion = despachoService.validarSeleccion(lotes);
        try {
            ContenedorReefer contenedor = protocoloFrioService.registrarParametros(
                    seleccion.get(0).getProducto(), numeroContenedor, temperatura, humedad, precinto);
            prepararFormulario(model, seleccion, contenedor.getNumeroContenedor());
            // [SECUENCIA CU-13 · 3.10] habilitarManifiesto() → aparece el boton "Generar Manifiesto de Carga"
            model.addAttribute("contenedor", contenedor);
            model.addAttribute("exito", "Parámetros del contenedor registrados. Ya puede generar el Manifiesto de Carga.");

        } catch (ReglaNegocioException error) {
            // Flujos 5.1, 5.2 y 6.1: se vuelve al formulario con los valores ingresados.
            prepararFormulario(model, seleccion, numeroContenedor);
            model.addAttribute("error", error.getMessage());
            model.addAttribute("temperatura", temperatura);
            model.addAttribute("humedad", humedad);
            model.addAttribute("precinto", precinto);
        }
        return "despacho/parametros";
    }

    // =================================================================
    // CU-12, pasos 7 a 10: generar y mostrar el Manifiesto de Carga
    // =================================================================

    /**
     * POST /despacho/manifiestos: genera el Manifiesto de Carga (CU-12, pasos 6 a 9).
     * @param lotes identificadores de los lotes del contenedor
     * @param idContenedor contenedor registrado en CU-13
     * @param principal Jefe de Despacho con sesion iniciada
     * @param mensajes mensaje de confirmacion o error
     * @return redireccion al manifiesto generado, o de vuelta a Despacho Reefer
     */
    @PostMapping("/manifiestos")
    public String generarManifiesto(@RequestParam(required = false) List<Long> lotes,
                                    @RequestParam Long idContenedor,
                                    Principal principal, RedirectAttributes mensajes) {
        try {
            ManifiestoCarga manifiesto = despachoService.generarManifiesto(lotes, idContenedor,
                    usuarioService.buscarPorUsername(principal.getName()));
            mensajes.addFlashAttribute("exito", "Manifiesto de Carga " + manifiesto.getCodigoManifiesto()
                    + " generado y bloqueado. Los lotes quedaron despachados.");
            // [SECUENCIA CU-12 · 2.14] mostrar(manifiesto) → abre el manifiesto generado
            return "redirect:/despacho/manifiestos/" + manifiesto.getId();

        } catch (ReglaNegocioException error) {
            mensajes.addFlashAttribute("error", error.getMessage());
            return "redirect:/despacho/reefer";
        }
    }

    /**
     * GET /despacho/manifiestos: lista de manifiestos emitidos.
     * @param model datos que se envian a la pantalla
     * @return la pantalla despacho/manifiestos
     */
    @GetMapping("/manifiestos")
    public String manifiestos(Model model) {
        model.addAttribute("manifiestos", despachoService.listarManifiestos());
        return "despacho/manifiestos";
    }

    /**
     * CU-12, paso 10: manifiesto listo para imprimir o guardar como PDF desde el navegador.
     * @param id identificador del manifiesto
     * @param model datos que se envian a la pantalla
     * @return la pantalla despacho/manifiesto
     */
    @GetMapping("/manifiestos/{id}")
    public String verManifiesto(@PathVariable Long id, Model model) {
        ManifiestoCarga manifiesto = despachoService.obtenerManifiesto(id);
        List<LoteCosecha> lotes = despachoService.lotesDelManifiesto(manifiesto);
        model.addAttribute("manifiesto", manifiesto);
        model.addAttribute("lotes", lotes);
        model.addAttribute("certificados", certificadosPorLote(lotes));
        Map<Long, CertificadoFitosanitario> fitosanitarios = new LinkedHashMap<>();
        for (LoteCosecha lote : lotes) {
            fitosanitarios.put(lote.getId(), despachoService.fitosanitarioDe(lote));
        }
        model.addAttribute("fitosanitarios", fitosanitarios);
        return "despacho/manifiesto";
    }

    // =================================================================
    // Consulta de certificados de trazabilidad
    // =================================================================

    /**
     * GET /despacho/certificados: certificados de trazabilidad (consulta).
     * @param model datos que se envian a la pantalla
     * @return la pantalla certificados/lista
     */
    @GetMapping("/certificados")
    public String certificados(Model model) {
        model.addAttribute("certificados", certificacionService.listarCertificados());
        model.addAttribute("urlBase", "/despacho/certificados");
        return "certificados/lista";
    }

    /**
     * GET /despacho/certificados/{id}: un certificado con sus cajas.
     * @param id identificador del certificado
     * @param model datos que se envian a la pantalla
     * @return la pantalla certificados/ver
     */
    @GetMapping("/certificados/{id}")
    public String verCertificado(@PathVariable Long id, Model model) {
        CertificadoTrazabilidad certificado = certificacionService.obtenerCertificado(id);
        model.addAttribute("certificado", certificado);
        model.addAttribute("cajas", certificacionService.listarCajasAmparadas(certificado));
        model.addAttribute("fitosanitario", certificacionService.buscarFitosanitario(certificado.getLote()));
        model.addAttribute("urlBase", "/despacho/certificados");
        return "certificados/ver";
    }

    // ---------------------------------------------------------------
    // Apoyo
    // ---------------------------------------------------------------

    /**
     * Datos que usa el formulario de parametros: lotes, producto, rangos y contenedor.
     * @param model datos que se envian a la pantalla
     * @param seleccion lotes elegidos
     * @param numeroContenedor codigo del contenedor
     */
    private void prepararFormulario(Model model, List<LoteCosecha> seleccion, String numeroContenedor) {
        model.addAttribute("lotes", seleccion);
        model.addAttribute("certificados", certificadosPorLote(seleccion));
        model.addAttribute("producto", seleccion.get(0).getProducto());
        model.addAttribute("protocolo", protocoloFrioService.obtenerRangos(seleccion.get(0).getProducto()));
        model.addAttribute("numeroContenedor", numeroContenedor);
    }

    /**
     * Arma un mapa lote -> certificado para mostrar ambos en la misma tabla.
     * @param lotes lotes del manifiesto
     * @return mapa con el id del lote como clave
     */
    private Map<Long, CertificadoTrazabilidad> certificadosPorLote(List<LoteCosecha> lotes) {
        Map<Long, CertificadoTrazabilidad> certificados = new LinkedHashMap<>();
        for (LoteCosecha lote : lotes) {
            certificados.put(lote.getId(), despachoService.certificadoDe(lote));
        }
        return certificados;
    }
}
