package com.viru.trazabilidad.dto;

/**
 * Una opcion del menu lateral: texto, URL e icono. (Los dto no son tablas:
 * solo llevan datos del servicio a la pantalla.)
 */
public class OpcionMenu {

    /** Texto que se ve en el menu. */
    private final String titulo;
    /** Direccion a la que lleva (por ejemplo, /packing/ordenes). */
    private final String url;
    /** Nombre del icono de Bootstrap Icons. */
    private final String icono;

    /**
     * @param titulo texto del menu
     * @param url direccion a la que lleva
     * @param icono icono de Bootstrap Icons
     */
    public OpcionMenu(String titulo, String url, String icono) {
        this.titulo = titulo;
        this.url = url;
        this.icono = icono;
    }

    /**
     * true si la pagina que se esta viendo pertenece a esta opcion (para resaltarla).
     * @param rutaActual URL que se esta viendo
     * @return true si la opcion debe resaltarse
     */
    public boolean estaActiva(String rutaActual) {
        if (rutaActual == null) {
            return false;
        }
        return rutaActual.equals(url) || rutaActual.startsWith(url + "/");
    }

    public String getTitulo() {
        return titulo;
    }

    public String getUrl() {
        return url;
    }

    public String getIcono() {
        return icono;
    }
}
