package com.viru.trazabilidad.dto;

/**
 * Una tarjeta de indicador del panel principal: nombre, valor, icono y,
 * si corresponde, la pantalla a la que lleva al hacer clic.
 * El valor siempre se calcula con datos reales de Oracle (ver PanelService).
 */
public class Indicador {

    /** Texto del indicador (por ejemplo, "Ordenes pendientes"). */
    private final String nombre;
    /** Valor ya calculado desde Oracle, listo para mostrar. */
    private final String valor;
    /** Nombre del icono de Bootstrap Icons. */
    private final String icono;
    /** Pantalla a la que lleva al hacer clic (puede ser null). */
    private final String url;
    /** true = se resalta porque requiere atencion (por ejemplo, lotes inmovilizados). */
    private final boolean alerta;

    /**
     * @param nombre texto del indicador
     * @param valor valor calculado
     * @param icono icono de Bootstrap Icons
     * @param url pantalla a la que lleva (o null)
     * @param alerta true si se debe resaltar
     */
    public Indicador(String nombre, String valor, String icono, String url, boolean alerta) {
        this.nombre = nombre;
        this.valor = valor;
        this.icono = icono;
        this.url = url;
        this.alerta = alerta;
    }

    public String getNombre() {
        return nombre;
    }

    public String getValor() {
        return valor;
    }

    public String getIcono() {
        return icono;
    }

    public String getUrl() {
        return url;
    }

    public boolean isAlerta() {
        return alerta;
    }
}
