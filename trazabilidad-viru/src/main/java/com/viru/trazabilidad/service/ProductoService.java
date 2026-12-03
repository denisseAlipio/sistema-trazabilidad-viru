package com.viru.trazabilidad.service;

import com.viru.trazabilidad.exception.ReglaNegocioException;
import com.viru.trazabilidad.model.Bitacora;
import com.viru.trazabilidad.model.Producto;
import com.viru.trazabilidad.repository.ProductoRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Servicio de productos: consultar, registrar y actualizar (supuesto: el
 * informe no define este CU, pero cada lote necesita su producto).
 */
@Service
public class ProductoService {

    /** Dependencias: Spring las entrega por el constructor. */
    private final ProductoRepository productoRepository;
    private final BitacoraService bitacoraService;

    /**
     * @param productoRepository acceso a la tabla PRODUCTO
     * @param bitacoraService para registrar cambios
     */
    public ProductoService(ProductoRepository productoRepository, BitacoraService bitacoraService) {
        this.productoRepository = productoRepository;
        this.bitacoraService = bitacoraService;
    }

    /**
     * Todos los productos ordenados por nombre.
     * @return lista de productos
     */
    public List<Producto> listar() {
        return productoRepository.findAllByOrderByNombreAsc();
    }

    /**
     * Cantidad de productos (indicador del panel).
     * @return numero de productos
     */
    public long contar() {
        return productoRepository.count();
    }

    /**
     * Busca un producto por su id.
     * @param id identificador del producto
     * @return el producto
     * @throws ReglaNegocioException si no existe
     */
    public Producto obtener(Long id) {
        Producto producto = productoRepository.findById(id).orElse(null);
        if (producto == null) {
            throw new ReglaNegocioException("El producto solicitado no existe.");
        }
        return producto;
    }

    /**
     * Registra un producto nuevo (supuesto: lo hace el Administrador).
     * @param nombre nombre del producto
     * @param descripcion descripcion (opcional)
     * @return el producto guardado
     */
    @Transactional
    public Producto registrar(String nombre, String descripcion) {
        nombre = validarNombre(nombre);
        if (productoRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ReglaNegocioException("Ya existe un producto con el nombre «" + nombre + "».");
        }
        Producto producto = productoRepository.save(new Producto(nombre, limpiarDescripcion(descripcion)));
        bitacoraService.registrar(AccionesBitacora.PRODUCTO_REGISTRADO, "Producto", producto.getId(),
                "Producto registrado: " + nombre, Bitacora.EXITO);
        return producto;
    }

    /**
     * Actualiza el nombre y la descripcion de un producto.
     * @param id identificador del producto
     * @param nombre nuevo nombre
     * @param descripcion nueva descripcion (opcional)
     * @return el producto actualizado
     */
    @Transactional
    public Producto actualizar(Long id, String nombre, String descripcion) {
        Producto producto = obtener(id);
        nombre = validarNombre(nombre);
        boolean cambioElNombre = !producto.getNombre().equalsIgnoreCase(nombre);
        if (cambioElNombre && productoRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ReglaNegocioException("Ya existe un producto con el nombre «" + nombre + "».");
        }
        producto.setNombre(nombre);
        producto.setDescripcion(limpiarDescripcion(descripcion));
        productoRepository.save(producto);
        bitacoraService.registrar(AccionesBitacora.PRODUCTO_ACTUALIZADO, "Producto", producto.getId(),
                "Producto actualizado: " + nombre, Bitacora.EXITO);
        return producto;
    }

    /**
     * Exige un nombre no vacio, de hasta 80 caracteres.
     * @param nombre nombre escrito
     * @return el nombre limpio
     */
    private String validarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new ReglaNegocioException("El nombre del producto es obligatorio.");
        }
        nombre = nombre.trim();
        if (nombre.length() > 80) {
            throw new ReglaNegocioException("El nombre del producto no puede superar los 80 caracteres.");
        }
        return nombre;
    }

    /**
     * Descripcion opcional: vacia se guarda como null.
     * @param descripcion descripcion escrita
     * @return la descripcion limpia o null
     */
    private String limpiarDescripcion(String descripcion) {
        if (descripcion == null || descripcion.isBlank()) {
            return null;
        }
        descripcion = descripcion.trim();
        if (descripcion.length() > 200) {
            throw new ReglaNegocioException("La descripción no puede superar los 200 caracteres.");
        }
        return descripcion;
    }
}
