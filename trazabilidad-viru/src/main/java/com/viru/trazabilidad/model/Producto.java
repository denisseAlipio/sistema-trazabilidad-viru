package com.viru.trazabilidad.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Entidad Producto (tabla PRODUCTO): cada objeto es una fila y cada
 * atributo una columna.
 *
 * Relaciones:
 *   - Un producto tiene muchos LoteCosecha y como maximo un ProtocoloFrio
 *     (las FK estan en esas tablas).
 */
@Entity
@Table(name = "producto")
public class Producto {

    /**
     * Clave primaria (PK).
     * @Id             : este atributo identifica de forma unica a cada fila.
     * @GeneratedValue : el valor NO lo ponemos nosotros; lo genera Oracle
     *                   con una columna de identidad (1, 2, 3, ...).
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_producto")
    private Long id;

    /**
     * nullable = false -> columna obligatoria (NOT NULL).
     * unique = true    -> no puede haber dos productos con el mismo nombre.
     * length = 80      -> VARCHAR2(80).
     */
    @Column(name = "nombre", nullable = false, unique = true, length = 80)
    private String nombre;

    /** Columna opcional: puede quedar vacia (NULL). */
    @Column(name = "descripcion", length = 200)
    private String descripcion;

    /**
     * Constructor vacio. JPA lo EXIGE: lo usa para crear el objeto
     * cuando lee una fila de la base de datos.
     */
    public Producto() {
    }

    /**
     * Constructor de conveniencia para crear un producto en una sola linea.
     * @param nombre nombre del producto
     * @param descripcion descripcion (puede ser null)
     */
    public Producto(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    // ---------------------------------------------------------------
    // Metodos get y set (en NetBeans se generan con Alt + Insert)
    // ---------------------------------------------------------------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }
}
