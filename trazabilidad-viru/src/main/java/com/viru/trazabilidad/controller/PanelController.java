package com.viru.trazabilidad.controller;

import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.service.AccionesBitacora;
import com.viru.trazabilidad.service.BitacoraService;
import com.viru.trazabilidad.service.CertificacionService;
import com.viru.trazabilidad.service.DespachoService;
import com.viru.trazabilidad.service.PackingService;
import com.viru.trazabilidad.service.PanelService;
import com.viru.trazabilidad.service.UsuarioService;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controlador del panel principal (CU-01, paso 7): muestra a cada rol su
 * propio panel con sus indicadores.
 */
@Controller
public class PanelController {

    /** Dependencias: Spring las entrega por el constructor. */
    private final UsuarioService usuarioService;
    private final PanelService panelService;
    private final PackingService packingService;
    private final CertificacionService certificacionService;
    private final DespachoService despachoService;
    private final BitacoraService bitacoraService;

    /** Spring entrega todos los servicios que usan los cuatro paneles. */
    public PanelController(UsuarioService usuarioService, PanelService panelService,
                           PackingService packingService, CertificacionService certificacionService,
                           DespachoService despachoService,
                           BitacoraService bitacoraService) {
        this.usuarioService = usuarioService;
        this.panelService = panelService;
        this.packingService = packingService;
        this.certificacionService = certificacionService;
        this.despachoService = despachoService;
        this.bitacoraService = bitacoraService;
    }

    /**
     * GET /panel: muestra el panel que corresponde al rol del usuario (CU-01, paso 7).
     * @param principal usuario con sesion iniciada
     * @param model datos que se envian a la pantalla
     * @return panel/supervisor, panel/calidad, panel/despacho o panel/admin
     */
    @GetMapping("/panel")
    public String mostrarPanel(Principal principal, Model model) {
        Usuario usuario = usuarioService.buscarPorUsername(principal.getName());

        // [SECUENCIA CU-01 · 1.8] getRol() → se lee el rol del usuario
        // [SECUENCIA CU-01 · 1.9] mostrarPanel(rol) → cada rol ve su propio panel
        switch (usuario.getRol()) {
            case SUPERVISOR_PACKING:
                model.addAttribute("indicadores", panelService.indicadoresSupervisor(usuario));
                model.addAttribute("ordenesActivas", packingService.listarOrdenesActivas(usuario));
                model.addAttribute("stockPorProducto", panelService.stockPorProducto());
                model.addAttribute("actividad", bitacoraService.ultimosDe(usuario));
                return "panel/supervisor";

            case TECNICO_CALIDAD:
                model.addAttribute("indicadores", panelService.indicadoresTecnico(usuario));
                model.addAttribute("pendientes", certificacionService.listarLotesPendientes());
                model.addAttribute("inmovilizados", certificacionService.listarInmovilizados());
                model.addAttribute("validaciones",
                        bitacoraService.ultimosDe(usuario, AccionesBitacora.VALIDACION_SENASA));
                return "panel/calidad";

            case JEFE_DESPACHO:
                model.addAttribute("indicadores", panelService.indicadoresDespacho());
                model.addAttribute("certificados", despachoService.listarLotes());
                model.addAttribute("actividad", bitacoraService.ultimosDe(usuario));
                return "panel/despacho";

            default: // ADMINISTRADOR
                model.addAttribute("indicadores", panelService.indicadoresAdministrador());
                model.addAttribute("inmovilizados", certificacionService.listarInmovilizados());
                model.addAttribute("actividad", bitacoraService.ultimosDelSistema());
                return "panel/admin";
        }
    }
}
