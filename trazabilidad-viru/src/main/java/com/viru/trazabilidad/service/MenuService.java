package com.viru.trazabilidad.service;

import com.viru.trazabilidad.dto.OpcionMenu;
import com.viru.trazabilidad.model.enums.Rol;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Arma el menu lateral de cada rol. Solo decide que se muestra: el permiso
 * real lo valida SeguridadConfig.
 */
@Service
public class MenuService {

    /**
     * Opciones del menu lateral segun el rol.
     * @param rol rol del usuario en sesion
     * @return lista de opciones (texto, URL e icono)
     */
    public List<OpcionMenu> opcionesPara(Rol rol) {
        List<OpcionMenu> menu = new ArrayList<>();
        menu.add(new OpcionMenu("Panel principal", "/panel", "bi-speedometer2"));

        switch (rol) {
            case SUPERVISOR_PACKING:
                menu.add(new OpcionMenu("Catálogo de lotes", "/packing/lotes", "bi-box-seam"));
                menu.add(new OpcionMenu("Órdenes de packing", "/packing/ordenes", "bi-clipboard-check"));
                menu.add(new OpcionMenu("Registro de cajas", "/packing/cajas", "bi-qr-code"));
                break;
            case TECNICO_CALIDAD:
                menu.add(new OpcionMenu("Consulta de trazabilidad", "/calidad/trazabilidad", "bi-search"));
                menu.add(new OpcionMenu("Certificación", "/calidad/certificacion", "bi-patch-check"));
                menu.add(new OpcionMenu("Certificados emitidos", "/calidad/certificados", "bi-file-earmark-text"));
                menu.add(new OpcionMenu("Lotes inmovilizados", "/calidad/inmovilizados", "bi-slash-circle"));
                break;
            case JEFE_DESPACHO:
                menu.add(new OpcionMenu("Despacho Reefer", "/despacho/reefer", "bi-truck"));
                menu.add(new OpcionMenu("Manifiestos de carga", "/despacho/manifiestos", "bi-file-earmark-check"));
                menu.add(new OpcionMenu("Certificados", "/despacho/certificados", "bi-file-earmark-text"));
                break;
            case ADMINISTRADOR:
                menu.add(new OpcionMenu("Usuarios y roles", "/admin/usuarios", "bi-people"));
                menu.add(new OpcionMenu("Productos y protocolo de frío", "/admin/productos", "bi-basket"));
                menu.add(new OpcionMenu("Lotes de cosecha", "/admin/lotes", "bi-box-seam"));
                menu.add(new OpcionMenu("Bitácora", "/admin/bitacora", "bi-journal-text"));
                break;
            default:
                break;
        }
        return menu;
    }
}
