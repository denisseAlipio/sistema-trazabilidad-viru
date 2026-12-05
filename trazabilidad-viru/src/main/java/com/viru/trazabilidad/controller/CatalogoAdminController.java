package com.viru.trazabilidad.controller;

import com.viru.trazabilidad.exception.ReglaNegocioException;
import com.viru.trazabilidad.model.LoteCosecha;
import com.viru.trazabilidad.model.Producto;
import com.viru.trazabilidad.model.ProtocoloFrio;
import com.viru.trazabilidad.service.LoteService;
import com.viru.trazabilidad.service.ProductoService;
import com.viru.trazabilidad.service.ProtocoloFrioService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
 * Controlador de datos maestros del Administrador: productos, su protocolo
 * de frio y lotes. Supuesto: el informe no trae casos de uso para esto.
 */
@Controller
@RequestMapping("/admin")
public class CatalogoAdminController {

    /** Dependencias: Spring las entrega por el constructor. */
    private final ProductoService productoService;
    private final LoteService loteService;
    private final ProtocoloFrioService protocoloFrioService;

    /**
     * @param productoService reglas de productos
     * @param loteService reglas de lotes
     * @param protocoloFrioService rangos de frio por producto
     */
    public CatalogoAdminController(ProductoService productoService, LoteService loteService,
                                   ProtocoloFrioService protocoloFrioService) {
        this.productoService = productoService;
        this.loteService = loteService;
        this.protocoloFrioService = protocoloFrioService;
    }

    // ---------------------------------------------------------------
    // Productos
    // ---------------------------------------------------------------

    /**
     * GET /admin/productos: lista de productos con su protocolo de frio.
     * @param model datos que se envian a la pantalla
     * @return la pantalla admin/productos
     */
    @GetMapping("/productos")
    public String productos(Model model) {
        List<Producto> productos = productoService.listar();
        // Protocolo de frio de cada producto (o null si no tiene)
        Map<Long, ProtocoloFrio> protocolos = new HashMap<>();
        for (Producto producto : productos) {
            protocolos.put(producto.getId(), protocoloFrioService.buscar(producto));
        }
        model.addAttribute("productos", productos);
        model.addAttribute("protocolos", protocolos);
        return "admin/productos";
    }

    /**
     * GET /admin/productos/nuevo: formulario de producto vacio.
     * @return la pantalla admin/producto-form
     */
    @GetMapping("/productos/nuevo")
    public String nuevoProducto() {
        return "admin/producto-form";
    }

    /**
     * POST /admin/productos: registra un producto.
     * @param nombre nombre del producto
     * @param descripcion descripcion (opcional)
     * @param model datos para volver a mostrar el formulario si hay error
     * @param mensajes mensaje de confirmacion
     * @return redireccion a la lista, o el formulario con el error
     */
    @PostMapping("/productos")
    public String registrarProducto(@RequestParam(required = false) String nombre,
                                    @RequestParam(required = false) String descripcion,
                                    Model model, RedirectAttributes mensajes) {
        try {
            Producto producto = productoService.registrar(nombre, descripcion);
            mensajes.addFlashAttribute("exito", "Producto «" + producto.getNombre() + "» registrado.");
            return "redirect:/admin/productos";
        } catch (ReglaNegocioException error) {
            model.addAttribute("error", error.getMessage());
            return "admin/producto-form";
        }
    }

    /**
     * GET /admin/productos/{id}/editar: formulario con los datos del producto.
     * @param id identificador del producto
     * @param model datos que se envian a la pantalla
     * @return la pantalla admin/producto-form
     */
    @GetMapping("/productos/{id}/editar")
    public String editarProducto(@PathVariable Long id, Model model) {
        model.addAttribute("producto", productoService.obtener(id));
        return "admin/producto-form";
    }

    /**
     * POST /admin/productos/{id}: guarda los cambios del producto.
     * @param id identificador del producto
     * @param nombre nombre del producto
     * @param descripcion descripcion (opcional)
     * @param mensajes mensaje de confirmacion o error
     * @return redireccion a la lista, o de vuelta al formulario si hay error
     */
    @PostMapping("/productos/{id}")
    public String actualizarProducto(@PathVariable Long id,
                                     @RequestParam(required = false) String nombre,
                                     @RequestParam(required = false) String descripcion,
                                     RedirectAttributes mensajes) {
        try {
            productoService.actualizar(id, nombre, descripcion);
            mensajes.addFlashAttribute("exito", "Producto actualizado.");
            return "redirect:/admin/productos";
        } catch (ReglaNegocioException error) {
            mensajes.addFlashAttribute("error", error.getMessage());
            return "redirect:/admin/productos/" + id + "/editar";
        }
    }

    // ---------------------------------------------------------------
    // Protocolo de frio del producto (rangos que usa CU-13)
    // ---------------------------------------------------------------

    /**
     * GET /admin/productos/{id}/protocolo: formulario de rangos de frio del producto.
     * @param id identificador del producto
     * @param model datos que se envian a la pantalla
     * @return la pantalla admin/protocolo-form
     */
    @GetMapping("/productos/{id}/protocolo")
    public String editarProtocolo(@PathVariable Long id, Model model) {
        Producto producto = productoService.obtener(id);
        model.addAttribute("producto", producto);
        model.addAttribute("protocolo", protocoloFrioService.buscar(producto));
        return "admin/protocolo-form";
    }

    /**
     * POST /admin/productos/{id}/protocolo: guarda los rangos de frio.
     * @param id identificador del producto
     * @param temperaturaMin temperatura minima en °C
     * @param temperaturaMax temperatura maxima en °C
     * @param humedadMin humedad minima en %
     * @param humedadMax humedad maxima en %
     * @param referencial true si son valores de prueba (no oficiales)
     * @param mensajes mensaje de confirmacion o error
     * @return redireccion a la lista, o de vuelta al formulario si hay error
     */
    @PostMapping("/productos/{id}/protocolo")
    public String guardarProtocolo(@PathVariable Long id,
                                   @RequestParam(required = false) BigDecimal temperaturaMin,
                                   @RequestParam(required = false) BigDecimal temperaturaMax,
                                   @RequestParam(required = false) BigDecimal humedadMin,
                                   @RequestParam(required = false) BigDecimal humedadMax,
                                   @RequestParam(defaultValue = "false") boolean referencial,
                                   RedirectAttributes mensajes) {
        Producto producto = productoService.obtener(id);
        try {
            protocoloFrioService.guardarRangos(producto, temperaturaMin, temperaturaMax,
                    humedadMin, humedadMax, referencial);
            mensajes.addFlashAttribute("exito", "Protocolo de frío de «" + producto.getNombre() + "» guardado.");
            return "redirect:/admin/productos";
        } catch (ReglaNegocioException error) {
            mensajes.addFlashAttribute("error", error.getMessage());
            return "redirect:/admin/productos/" + id + "/protocolo";
        }
    }

    // ---------------------------------------------------------------
    // Lotes de cosecha
    // ---------------------------------------------------------------

    /**
     * GET /admin/lotes: lista de lotes con su stock.
     * @param model datos que se envian a la pantalla
     * @return la pantalla admin/lotes
     */
    @GetMapping("/lotes")
    public String lotes(Model model) {
        model.addAttribute("lotes", loteService.consultarCatalogo(null, null, null, null));
        return "admin/lotes";
    }

    /**
     * GET /admin/lotes/nuevo: formulario de lote vacio.
     * @param model datos que se envian a la pantalla (lista de productos)
     * @return la pantalla admin/lote-form
     */
    @GetMapping("/lotes/nuevo")
    public String nuevoLote(Model model) {
        model.addAttribute("productos", productoService.listar());
        model.addAttribute("codigoSiguiente", loteService.siguienteCodigoDeLote());
        return "admin/lote-form";
    }

    /**
     * POST /admin/lotes: registra un lote de cosecha. El codigo lo asigna el sistema (L-anio-numero).
     * @param idProducto producto del lote
     * @param codigoProductor codigo del productor
     * @param fundo fundo de origen
     * @param parcela parcela
     * @param variedad variedad
     * @param calibre calibre
     * @param fechaCosecha fecha de cosecha
     * @param pesoInicialKg peso cosechado en kg
     * @param model datos para volver a mostrar el formulario si hay error
     * @param mensajes mensaje de confirmacion
     * @return redireccion a la lista, o el formulario con el error
     */
    @PostMapping("/lotes")
    public String registrarLote(@RequestParam(required = false) Long idProducto,
                                @RequestParam(required = false) String codigoProductor,
                                @RequestParam(required = false) String fundo,
                                @RequestParam(required = false) String parcela,
                                @RequestParam(required = false) String variedad,
                                @RequestParam(required = false) String calibre,
                                @RequestParam(required = false)
                                @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCosecha,
                                @RequestParam(required = false) BigDecimal pesoInicialKg,
                                Model model, RedirectAttributes mensajes) {
        try {
            LoteCosecha lote = loteService.registrar(null, idProducto, codigoProductor, fundo, parcela,
                    variedad, calibre, fechaCosecha, pesoInicialKg);
            mensajes.addFlashAttribute("exito", "Lote " + lote.getCodigoLote() + " registrado en el catálogo.");
            return "redirect:/admin/lotes";
        } catch (ReglaNegocioException error) {
            model.addAttribute("error", error.getMessage());
            model.addAttribute("productos", productoService.listar());
            model.addAttribute("codigoSiguiente", loteService.siguienteCodigoDeLote());
            return "admin/lote-form";
        }
    }

    /**
     * GET /admin/lotes/{id}/editar: formulario con los datos del lote.
     * @param id identificador del lote
     * @param model datos que se envian a la pantalla
     * @return la pantalla admin/lote-form
     */
    @GetMapping("/lotes/{id}/editar")
    public String editarLote(@PathVariable Long id, Model model) {
        model.addAttribute("resumen", loteService.resumir(loteService.obtener(id)));
        model.addAttribute("productos", productoService.listar());
        return "admin/lote-form";
    }

    /**
     * POST /admin/lotes/{id}: guarda los cambios del lote (solo si no tiene ordenes).
     * @param id identificador del lote
     * @param idProducto producto del lote
     * @param codigoProductor codigo del productor
     * @param fundo fundo de origen
     * @param parcela parcela
     * @param variedad variedad
     * @param calibre calibre
     * @param fechaCosecha fecha de cosecha
     * @param mensajes mensaje de confirmacion o error
     * @return redireccion a la lista, o de vuelta al formulario si hay error
     */
    @PostMapping("/lotes/{id}")
    public String actualizarLote(@PathVariable Long id,
                                 @RequestParam(required = false) Long idProducto,
                                 @RequestParam(required = false) String codigoProductor,
                                 @RequestParam(required = false) String fundo,
                                 @RequestParam(required = false) String parcela,
                                 @RequestParam(required = false) String variedad,
                                 @RequestParam(required = false) String calibre,
                                 @RequestParam(required = false)
                                 @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCosecha,
                                 RedirectAttributes mensajes) {
        try {
            LoteCosecha lote = loteService.actualizar(id, idProducto, codigoProductor, fundo, parcela,
                    variedad, calibre, fechaCosecha);
            mensajes.addFlashAttribute("exito", "Lote " + lote.getCodigoLote() + " actualizado.");
            return "redirect:/admin/lotes";
        } catch (ReglaNegocioException error) {
            mensajes.addFlashAttribute("error", error.getMessage());
            return "redirect:/admin/lotes/" + id + "/editar";
        }
    }
}
