package com.viru.trazabilidad.controller;

import com.viru.trazabilidad.dto.ResultadoEmision;
import com.viru.trazabilidad.exception.ReglaNegocioException;
import com.viru.trazabilidad.model.Caja;
import com.viru.trazabilidad.model.CertificadoTrazabilidad;
import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.model.enums.ResultadoValidacion;
import com.viru.trazabilidad.service.CertificacionService;
import com.viru.trazabilidad.service.UsuarioService;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controlador del Tecnico de Calidad: CU-08 Consultar Historial de Caja,
 * CU-09 Emitir Certificado y consulta de lotes inmovilizados (CU-11). URL /calidad.
 */
@Controller
@RequestMapping("/calidad")
public class CertificacionController {

    /** Dependencias: Spring las entrega por el constructor. */
    private final CertificacionService certificacionService;
    private final UsuarioService usuarioService;

    /**
     * @param certificacionService reglas de certificacion
     * @param usuarioService para saber quien es el tecnico en sesion
     */
    public CertificacionController(CertificacionService certificacionService, UsuarioService usuarioService) {
        this.certificacionService = certificacionService;
        this.usuarioService = usuarioService;
    }

    /**
     * CU-08: modulo "Consulta de Trazabilidad".
     * @param codigo codigo de trazabilidad escrito por el usuario (CJ-...)
     * @param model datos que se envian a la pantalla
     * @return la pantalla calidad/trazabilidad (con la ficha de la caja si se encontro)
     */
    @GetMapping("/trazabilidad")
    public String consultarHistorial(@RequestParam(required = false) String codigo, Model model) {
        // [SECUENCIA CU-08 · 1.1] abrir() → pantalla de consulta de trazabilidad
        if (codigo != null && !codigo.isBlank()) {
            try {
                // [SECUENCIA CU-08 · 2.1] capturarCodigo(codigo) → llega el codigo escrito por el tecnico
                Caja caja = certificacionService.consultarHistorial(codigo);
                model.addAttribute("caja", caja);
            } catch (ReglaNegocioException error) {
                model.addAttribute("error", error.getMessage());   // CU-08, flujo 4.1
            }
        }
        return "calidad/trazabilidad";
    }

    /**
     * CU-09, pasos 1 y 2: lotes pendientes de certificacion.
     * @param model datos que se envian a la pantalla
     * @return la pantalla calidad/certificacion
     */
    @GetMapping("/certificacion")
    public String pendientes(Model model) {
        // [SECUENCIA CU-09 · 1.1] abrir() → pantalla de certificacion
        // [SECUENCIA CU-10 · 1.1] abrir() → pantalla de certificacion
        // [SECUENCIA CU-11 · 1.1] abrir() → pantalla de certificacion
        model.addAttribute("pendientes", certificacionService.listarLotesPendientes());
        return "calidad/certificacion";
    }

    /**
     * CU-09, pasos 3 y 4: resumen del lote antes de pedir la validacion.
     * @param idLote lote elegido
     * @param model datos que se envian a la pantalla
     * @return la pantalla calidad/certificacion-lote
     */
    @GetMapping("/certificacion/{idLote}")
    public String resumen(@PathVariable Long idLote, Model model) {
        // [SECUENCIA CU-09 · 2.1] obtenerResumen(id) → cajas y peso del lote elegido
        model.addAttribute("resumen", certificacionService.getDatos(idLote));
        return "calidad/certificacion-lote";
    }

    /**
     * CU-09, pasos 5 a 11: boton "Solicitar Validacion Fitosanitaria".
     * Segun la respuesta de SENASA se muestra el certificado, el aviso de
     * inmovilizacion o el mensaje de error tecnico.
     * @param idLote lote que se certifica
     * @param principal tecnico con sesion iniciada
     * @param mensajes mensaje con el resultado de SENASA
     * @return redireccion al certificado emitido, a los lotes inmovilizados (No Conforme) o de vuelta al lote
     */
    @PostMapping("/certificacion/{idLote}/validar")
    public String emitir(@PathVariable Long idLote, Principal principal, RedirectAttributes mensajes) {
        Usuario tecnico = usuarioService.buscarPorUsername(principal.getName());
        ResultadoEmision resultado = certificacionService.emitirCertificado(idLote, tecnico);

        // [SECUENCIA CU-10 · 2.13] mostrar(resultado) → certificado, inmovilizacion o mensaje de error
        if (resultado.isCertificadoEmitido()) {
            // [SECUENCIA CU-09 · 3.10] mostrar(certificado) → se abre el certificado emitido
            mensajes.addFlashAttribute("exito", resultado.getMensaje());
            return "redirect:/calidad/certificados/" + resultado.getCertificado().getId();
        }

        mensajes.addFlashAttribute("error", resultado.getMensaje());
        if (resultado.getResultado() == ResultadoValidacion.NO_CONFORME) {
            // [SECUENCIA CU-11 · 2.9] mostrar(alerta) → pantalla de lotes inmovilizados con el aviso
            return "redirect:/calidad/inmovilizados";            // CU-09, flujo 7.1
        }
        return "redirect:/calidad/certificacion/" + idLote;      // CU-09, flujo 7.2
    }

    /**
     * GET /calidad/certificados: lista de certificados emitidos.
     * @param model datos que se envian a la pantalla
     * @return la pantalla certificados/lista
     */
    @GetMapping("/certificados")
    public String certificados(Model model) {
        model.addAttribute("certificados", certificacionService.listarCertificados());
        model.addAttribute("urlBase", "/calidad/certificados");
        return "certificados/lista";
    }

    /**
     * CU-09, paso 11: muestra el certificado con opcion de impresion.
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
        model.addAttribute("urlBase", "/calidad/certificados");
        return "certificados/ver";
    }

    /**
     * Lotes inmovilizados: es el aviso (alerta) de CU-11, paso 4.
     * @param model datos que se envian a la pantalla
     * @return la pantalla calidad/inmovilizados
     */
    @GetMapping("/inmovilizados")
    public String inmovilizados(Model model) {
        model.addAttribute("lotes", certificacionService.listarInmovilizados());
        return "calidad/inmovilizados";
    }
}
