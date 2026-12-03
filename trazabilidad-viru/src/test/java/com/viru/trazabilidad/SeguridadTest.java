package com.viru.trazabilidad;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Pruebas de acceso por rol (RNF-01): un rol no puede abrir el modulo de
 * otro aunque escriba la URL (respuesta 403).
 */
@SpringBootTest
@AutoConfigureMockMvc
class SeguridadTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void sinSesionSeRedirigeAlInicioDeSesion() throws Exception {
        mockMvc.perform(get("/panel"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void laPantallaDeInicioDeSesionEsPublica() throws Exception {
        mockMvc.perform(get("/login")).andExpect(status().isOk());
    }

    @Test
    void laRecuperacionDeContrasenaEsPublica() throws Exception {
        // CU-02: se usa justamente cuando el usuario no puede iniciar sesion.
        mockMvc.perform(get("/recuperar")).andExpect(status().isOk());
    }

    // ---------- Supervisor de Packing ----------

    @Test
    @WithMockUser(username = "supervisor.demo", roles = "SUPERVISOR_PACKING")
    void elSupervisorEntraASuPanelYASuModulo() throws Exception {
        mockMvc.perform(get("/panel")).andExpect(status().isOk());
        mockMvc.perform(get("/packing/lotes")).andExpect(status().isOk());
        mockMvc.perform(get("/packing/ordenes")).andExpect(status().isOk());
        mockMvc.perform(get("/packing/ordenes/nueva")).andExpect(status().isOk());
        mockMvc.perform(get("/packing/cajas")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "supervisor.demo", roles = "SUPERVISOR_PACKING")
    void elSupervisorNoEntraAOtrosModulos() throws Exception {
        mockMvc.perform(get("/admin/usuarios")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/bitacora")).andExpect(status().isForbidden());
        mockMvc.perform(get("/calidad/certificacion")).andExpect(status().isForbidden());
        mockMvc.perform(get("/despacho/reefer")).andExpect(status().isForbidden());
    }

    // ---------- Tecnico de Calidad ----------

    @Test
    @WithMockUser(username = "calidad.demo", roles = "TECNICO_CALIDAD")
    void elTecnicoEntraASuPanelYASuModulo() throws Exception {
        mockMvc.perform(get("/panel")).andExpect(status().isOk());
        mockMvc.perform(get("/calidad/trazabilidad")).andExpect(status().isOk());
        mockMvc.perform(get("/calidad/certificacion")).andExpect(status().isOk());
        mockMvc.perform(get("/calidad/certificados")).andExpect(status().isOk());
        mockMvc.perform(get("/calidad/inmovilizados")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "calidad.demo", roles = "TECNICO_CALIDAD")
    void elTecnicoNoEntraAOtrosModulos() throws Exception {
        mockMvc.perform(get("/packing/ordenes")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/usuarios")).andExpect(status().isForbidden());
        mockMvc.perform(get("/despacho/reefer")).andExpect(status().isForbidden());
    }

    // ---------- Jefe de Despacho ----------

    @Test
    @WithMockUser(username = "despacho.demo", roles = "JEFE_DESPACHO")
    void elJefeDeDespachoEntraASuPanelYASuModulo() throws Exception {
        mockMvc.perform(get("/panel")).andExpect(status().isOk());
        mockMvc.perform(get("/despacho/reefer")).andExpect(status().isOk());
        mockMvc.perform(get("/despacho/manifiestos")).andExpect(status().isOk());
        mockMvc.perform(get("/despacho/certificados")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "despacho.demo", roles = "JEFE_DESPACHO")
    void elJefeDeDespachoNoPuedeEmitirCertificados() throws Exception {
        mockMvc.perform(get("/calidad/certificacion")).andExpect(status().isForbidden());
        mockMvc.perform(get("/packing/cajas")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/bitacora")).andExpect(status().isForbidden());
    }

    // ---------- Administrador ----------

    @Test
    @WithMockUser(username = "admin.demo", roles = "ADMINISTRADOR")
    void elAdministradorEntraASuPanelYASuModulo() throws Exception {
        mockMvc.perform(get("/panel")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/usuarios")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/usuarios/nuevo")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/productos")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/productos/nuevo")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/lotes")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/lotes/nuevo")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/bitacora")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "admin.demo", roles = "ADMINISTRADOR")
    void elAdministradorNoOperaPackingNiCertificacion() throws Exception {
        mockMvc.perform(get("/packing/ordenes")).andExpect(status().isForbidden());
        mockMvc.perform(get("/calidad/certificacion")).andExpect(status().isForbidden());
    }
}
