package com.viru.trazabilidad.service;

import com.viru.trazabilidad.exception.ReglaNegocioException;
import com.viru.trazabilidad.model.Bitacora;
import com.viru.trazabilidad.model.ContenedorReefer;
import com.viru.trazabilidad.model.Producto;
import com.viru.trazabilidad.model.ProtocoloFrio;
import com.viru.trazabilidad.repository.ContenedorReeferRepository;
import com.viru.trazabilidad.repository.ProtocoloFrioRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Servicio del protocolo de frio: CU-13 Registrar Parametros Reefer (RF-08,
 * RN-03) y mantenimiento de los rangos por producto (Administrador).
 */
@Service
public class ProtocoloFrioService {

    // Limites fisicos razonables para no aceptar valores absurdos.
    private static final BigDecimal TEMPERATURA_MINIMA = new BigDecimal("-40");
    private static final BigDecimal TEMPERATURA_MAXIMA = new BigDecimal("40");
    private static final BigDecimal CIEN = new BigDecimal("100");

    /** Dependencias: Spring las entrega por el constructor. */
    private final ProtocoloFrioRepository protocoloRepository;
    private final ContenedorReeferRepository contenedorRepository;
    private final BitacoraService bitacoraService;

    /**
     * @param protocoloRepository acceso a la tabla PROTOCOLO_FRIO
     * @param contenedorRepository acceso a la tabla CONTENEDOR_REEFER
     * @param bitacoraService para registrar cada operacion
     */
    public ProtocoloFrioService(ProtocoloFrioRepository protocoloRepository,
                                ContenedorReeferRepository contenedorRepository,
                                BitacoraService bitacoraService) {
        this.protocoloRepository = protocoloRepository;
        this.contenedorRepository = contenedorRepository;
        this.bitacoraService = bitacoraService;
    }

    // =================================================================
    // CU-13  REGISTRAR PARAMETROS REEFER
    // =================================================================

    /**
     * 2.2 obtenerRangos: rangos de temperatura y humedad del producto (CU-13, paso 2).
     * @param producto producto de los lotes
     * @return su protocolo de frio
     * @throws ReglaNegocioException si el producto no tiene rangos
     */
    public ProtocoloFrio obtenerRangos(Producto producto) {
        // [SECUENCIA CU-13 · 2.2] obtenerRangos(producto)
        // [SECUENCIA CU-13 · 2.3] rangos=buscarPorProducto() → SELECT de PROTOCOLO_FRIO
        ProtocoloFrio protocolo = protocoloRepository.findByProducto(producto).orElse(null);
        if (protocolo == null) {
            // Precondicion de CU-13: los rangos deben estar configurados.
            throw new ReglaNegocioException("El producto " + producto.getNombre() + " no tiene rangos de "
                    + "temperatura y humedad configurados. Solicite al Administrador que los registre.");
        }
        return protocolo;
    }

    /**
     * 3.1 validarHumedad (CU-13, paso 5 y flujo 5.2).
     * @param protocolo rangos del producto
     * @param humedad humedad relativa ingresada, en %
     */
    public void validarHumedad(ProtocoloFrio protocolo, BigDecimal humedad) {
        if (humedad == null) {
            throw new ReglaNegocioException("Ingrese el Porcentaje de Humedad Relativa.");
        }
        if (humedad.scale() > 2) {
            throw new ReglaNegocioException("La Humedad Relativa admite como máximo 2 decimales.");
        }
        // [SECUENCIA CU-13 · 3.2] getRangoHumedad() → compara con el minimo y maximo del protocolo
        if (!protocolo.humedadEnRango(humedad)) {
            throw new ReglaNegocioException("La Humedad Relativa ingresada (" + num(humedad)
                    + " %) está fuera del rango permitido (" + num(protocolo.getHumedadMinPct()) + " % – "
                    + num(protocolo.getHumedadMaxPct()) + " %). Corrija el valor para continuar");
        }
    }

    /**
     * 3.3 validarTemperatura (CU-13, paso 5 y flujo 5.1).
     * @param protocolo rangos del producto
     * @param temperatura temperatura set point ingresada, en °C
     */
    public void validarTemperatura(ProtocoloFrio protocolo, BigDecimal temperatura) {
        if (temperatura == null) {
            throw new ReglaNegocioException("Ingrese la Temperatura Set Point.");
        }
        if (temperatura.scale() > 2) {
            throw new ReglaNegocioException("La Temperatura Set Point admite como máximo 2 decimales.");
        }
        // [SECUENCIA CU-13 · 3.4] getRangoTemperatura() → compara con el minimo y maximo del protocolo
        if (!protocolo.temperaturaEnRango(temperatura)) {
            throw new ReglaNegocioException("La Temperatura Set Point ingresada (" + num(temperatura)
                    + " °C) está fuera del rango permitido (" + num(protocolo.getTemperaturaMinC()) + " °C – "
                    + num(protocolo.getTemperaturaMaxC()) + " °C). Corrija el valor para continuar");
        }
    }

    /**
     * 3.5 validarPrecinto (CU-13, paso 6 y flujo 6.1). Devuelve el precinto normalizado.
     * @param precinto numero escrito por el usuario
     * @return el precinto en mayusculas y sin espacios
     */
    public String validarPrecinto(String precinto) {
        String numero = (precinto == null) ? "" : precinto.trim().toUpperCase();
        if (numero.isEmpty()) {
            throw new ReglaNegocioException("El número de precinto de aduanas es obligatorio para completar el despacho");
        }
        if (!numero.matches("[A-Z0-9-]{3,30}")) {
            throw new ReglaNegocioException("El número de precinto admite de 3 a 30 caracteres (letras, números y guion).");
        }
        if (contenedorRepository.existsByNumeroPrecinto(numero)) {
            throw new ReglaNegocioException("El precinto " + numero + " ya fue registrado en otro contenedor.");
        }
        return numero;
    }

    /**
     * 3.6 registrarParametros (CU-13, pasos 5 a 8): valida y guarda el
     * contenedor. Al terminar, la pantalla habilita la generacion del manifiesto.
     * @param producto producto de los lotes
     * @param numeroContenedor codigo del contenedor
     * @param temperatura temperatura set point en °C
     * @param humedad humedad relativa en %
     * @param precinto numero de precinto de aduanas
     * @return el contenedor guardado
     */
    @Transactional
    public ContenedorReefer registrarParametros(Producto producto, String numeroContenedor,
                                                BigDecimal temperatura, BigDecimal humedad, String precinto) {
        // [SECUENCIA CU-13 · 3.6] registrarParametros(param) → valida y guarda
        ProtocoloFrio protocolo = obtenerRangos(producto);
        // [SECUENCIA CU-13 · 3.1] validarHumedad(humedad)
        validarHumedad(protocolo, humedad);
        // [SECUENCIA CU-13 · 3.3] validarTemperatura(temp)
        validarTemperatura(protocolo, temperatura);
        // [SECUENCIA CU-13 · 3.5] validarPrecinto(precinto) → obligatorio y no repetido
        String numeroPrecinto = validarPrecinto(precinto);

        ContenedorReefer contenedor = new ContenedorReefer();
        contenedor.setProtocolo(protocolo);
        contenedor.setNumeroContenedor(normalizarContenedor(numeroContenedor));
        contenedor.setTemperaturaSetPointC(temperatura);
        contenedor.setHumedadRelativaPct(humedad);
        contenedor.setNumeroPrecinto(numeroPrecinto);
        // [SECUENCIA CU-13 · 3.7] guardar(contenedor) → INSERT en CONTENEDOR_REEFER
        contenedorRepository.save(contenedor);

        // [SECUENCIA CU-13 · 3.8] registrar(evento) → PARAMETROS_REEFER_REGISTRADOS
        bitacoraService.registrar(AccionesBitacora.PARAMETROS_REEFER_REGISTRADOS, "ContenedorReefer",
                contenedor.getId(), "Contenedor " + contenedor.getNumeroContenedor() + ": set point "
                        + num(temperatura) + " °C, humedad " + num(humedad) + " %, precinto " + numeroPrecinto,
                Bitacora.EXITO);
        return contenedor;
    }

    /**
     * Codigo del contenedor: obligatorio, de 4 a 20 letras o numeros.
     * @param numeroContenedor codigo escrito por el usuario
     * @return el codigo en mayusculas y sin espacios
     */
    public String normalizarContenedor(String numeroContenedor) {
        String numero = (numeroContenedor == null) ? "" : numeroContenedor.trim().toUpperCase();
        if (!numero.matches("[A-Z0-9-]{4,20}")) {
            throw new ReglaNegocioException("Ingrese el código del Contenedor Reefer (de 4 a 20 letras o números).");
        }
        return numero;
    }

    // =================================================================
    // RANGOS POR PRODUCTO (Administrador)
    // =================================================================

    /**
     * Protocolo del producto, o null si todavia no tiene uno.
     * @param producto el producto
     * @return su protocolo o null
     */
    public ProtocoloFrio buscar(Producto producto) {
        return protocoloRepository.findByProducto(producto).orElse(null);
    }

    /**
     * Crea o actualiza los rangos de un producto.
     * @param producto el producto
     * @param temperaturaMin temperatura minima en °C
     * @param temperaturaMax temperatura maxima en °C
     * @param humedadMin humedad minima en %
     * @param humedadMax humedad maxima en %
     * @param referencial true si son valores de prueba (no oficiales)
     * @return el protocolo guardado
     */
    @Transactional
    public ProtocoloFrio guardarRangos(Producto producto, BigDecimal temperaturaMin, BigDecimal temperaturaMax,
                                       BigDecimal humedadMin, BigDecimal humedadMax, boolean referencial) {
        validarRango("temperatura", temperaturaMin, temperaturaMax, TEMPERATURA_MINIMA, TEMPERATURA_MAXIMA);
        validarRango("humedad", humedadMin, humedadMax, BigDecimal.ZERO, CIEN);

        ProtocoloFrio protocolo = buscar(producto);
        boolean esNuevo = (protocolo == null);
        if (esNuevo) {
            protocolo = new ProtocoloFrio();
            protocolo.setProducto(producto);
        }
        protocolo.setTemperaturaMinC(temperaturaMin);
        protocolo.setTemperaturaMaxC(temperaturaMax);
        protocolo.setHumedadMinPct(humedadMin);
        protocolo.setHumedadMaxPct(humedadMax);
        protocolo.setReferencial(referencial);
        protocolo.setFechaActualizacion(LocalDateTime.now());
        protocoloRepository.save(protocolo);

        bitacoraService.registrar(AccionesBitacora.PROTOCOLO_FRIO_ACTUALIZADO, "ProtocoloFrio", protocolo.getId(),
                "Rangos de " + producto.getNombre() + ": " + num(temperaturaMin) + " a " + num(temperaturaMax)
                        + " °C, " + num(humedadMin) + " a " + num(humedadMax) + " %"
                        + (referencial ? " (referenciales)" : ""), Bitacora.EXITO);
        return protocolo;
    }

    /**
     * Revisa que el minimo y el maximo existan, tengan hasta 2 decimales,
     * esten en orden y dentro de los limites permitidos.
     * @param nombre "temperatura" o "humedad" (para el mensaje)
     * @param minimo valor minimo ingresado
     * @param maximo valor maximo ingresado
     * @param limiteInferior menor valor aceptado
     * @param limiteSuperior mayor valor aceptado
     */
    private void validarRango(String nombre, BigDecimal minimo, BigDecimal maximo,
                              BigDecimal limiteInferior, BigDecimal limiteSuperior) {
        if (minimo == null || maximo == null) {
            throw new ReglaNegocioException("Ingrese el mínimo y el máximo de " + nombre + ".");
        }
        if (minimo.scale() > 2 || maximo.scale() > 2) {
            throw new ReglaNegocioException("Los valores de " + nombre + " admiten como máximo 2 decimales.");
        }
        if (minimo.compareTo(maximo) > 0) {
            throw new ReglaNegocioException("El mínimo de " + nombre + " no puede ser mayor que el máximo.");
        }
        if (minimo.compareTo(limiteInferior) < 0 || maximo.compareTo(limiteSuperior) > 0) {
            throw new ReglaNegocioException("Los valores de " + nombre + " deben estar entre "
                    + num(limiteInferior) + " y " + num(limiteSuperior) + ".");
        }
    }

    /**
     * 2.5 -> "2.50"
     * @param valor numero
     * @return texto con 2 decimales
     */
    private String num(BigDecimal valor) {
        return String.format(Locale.US, "%.2f", valor);
    }
}
