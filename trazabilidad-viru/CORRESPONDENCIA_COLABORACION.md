# Correspondencia entre los diagramas de colaboración y ViruTrace

Guía para la sustentación. Para cada caso de uso implementado se indica qué pantalla, botón, método y tabla corresponde a cada objeto del diagrama de colaboración (`Documentación/Diagramas_Colaboracion_Imagenes`). Al final se resumen las diferencias y cómo explicarlas.

Revisado el 02/12/2026 contra el código de `trazabilidad-viru` (versión 2: incluye CU-02, CU-12 y CU-13). Los diagramas originales no se modificaron.

## Cómo leer los diagramas en el código

| En el diagrama | Qué es | En ViruTrace |
|---|---|---|
| `i_…` (interfaz, con la barra vertical) | Lo que ve y usa el actor | Una **pantalla** Thymeleaf (`templates/…html`) y el **controlador** que la atiende |
| `c_…` (control, con la flecha circular) | La lógica del caso de uso | Un **método de un servicio** (`service/…Service.java`) |
| `e_…` (entidad, con la línea abajo) | El dato que se guarda | Una **entidad** (`model/…java`), su **repositorio** y su **tabla** en Oracle |

Las flechas del diagrama son las llamadas entre capas: la pantalla envía el formulario al controlador, el controlador llama al servicio, el servicio usa el repositorio y el repositorio consulta la tabla.

### Entidades comunes a todos los diagramas

| Entidad del diagrama | Clase Java | Repositorio | Tabla Oracle |
|---|---|---|---|
| `e_usuario` | `Usuario` | `UsuarioRepository` | `USUARIO` |
| `e_rol` | enumeración `Rol` | — | columna `ROL` de `USUARIO` |
| `e_bitacora` | `Bitacora` | `BitacoraRepository` | `BITACORA` |
| `e_loteCosecha` | `LoteCosecha` | `LoteCosechaRepository` | `LOTE_COSECHA` |
| `e_ordenPacking` | `OrdenPacking` | `OrdenPackingRepository` | `ORDEN_PACKING` |
| `e_registroCajas` | `Caja` | `CajaRepository` | `CAJA` |
| `e_certificadoTrazabilidad` | `CertificadoTrazabilidad` | `CertificadoTrazabilidadRepository` | `CERTIFICADO_TRAZABILIDAD` |

`c_registrarBitacora` aparece en casi todos los diagramas y siempre es `BitacoraService.registrar(...)`, que inserta una fila en `BITACORA` con usuario, fecha, hora e IP.

### `i_principal`: un panel distinto por rol

En todos los diagramas el actor entra primero a `i_principal`. En el sistema es `PanelController.mostrarPanel()` (`/panel`): según el rol del usuario muestra `panel/supervisor.html`, `panel/calidad.html`, `panel/despacho.html` o `panel/admin.html`. El menú lateral de cada rol lo arma `MenuService.opcionesPara(rol)`.

---

## CU-01 Iniciar Sesión

| Objeto | En el sistema | Detalle |
|---|---|---|
| `i_inicioSesion` | `login.html` · `AccesoController.mostrarLogin()` · `/login` | Campos «Usuario» y «Contraseña», botón **«Iniciar Sesión»** |
| `i_recuperarContrasena` | Enlace «¿Olvidó su contraseña?» de `login.html` → `recuperar.html` · `RecuperacionController` · `/recuperar` | Detalle en CU-02 |
| `c_validarCredenciales` | Spring Security + `DetallesUsuarioService.loadUserByUsername()` | Busca el usuario en `USUARIO` y compara la contraseña con el hash BCrypt |
| `c_controlIntentos` | `ManejadorLoginFallido.onAuthenticationFailure()` → `UsuarioService.registrarIntentoFallido()` / `reiniciarIntentos()` | 3 intentos fallidos bloquean la cuenta 15 minutos |
| `c_verificarRol` | `DetallesUsuarioService` (entrega el rol) → `ManejadorLoginExitoso` (redirige a `/panel`) → `PanelController.mostrarPanel()` | Cada rol llega a su propio panel |
| `c_registrarBitacora` | `BitacoraService.registrarDeUsuario()` | Acciones `INICIO_SESION`, `INICIO_SESION_FALLIDO`, `CUENTA_BLOQUEADA` |
| `i_principal` | `panel/<rol>.html` | Ver arriba |
| `e_usuario`, `e_rol`, `e_bitacora` | `USUARIO` (con columna `ROL`), `BITACORA` | |

**Diferencias:** `e_rol` no es una tabla sino una enumeración guardada en `USUARIO.ROL`, porque los cuatro roles son fijos y están definidos en el informe.

---

## CU-03 Registrar Cajas/Pallets

Recorrido: panel → botón **«Registrar cajas»** → elegir orden → formulario → **«Registrar Caja»** → etiqueta con QR.

| Objeto | En el sistema | Detalle |
|---|---|---|
| `i_principal` | `panel/supervisor.html` | Botón «Registrar cajas» |
| `i_registroCajas` | `packing/cajas.html`, `packing/caja-nueva.html`, `packing/etiqueta.html` · `CajaController` | `/packing/cajas` → `/packing/ordenes/{id}/cajas/nueva` → `/packing/cajas/{id}` |
| `c_listarOrdenes` | `PackingService.listarOrdenesActivas()` → `OrdenPackingRepository.findBySupervisorAndEstadoInAndBloqueadaFalseOrderByFechaCreacionDesc()` | Órdenes Pendiente o En Proceso del supervisor, sin las bloqueadas |
| `c_validarDatosCaja` | Validaciones al inicio de `PackingService.registrarCaja()` + script de `caja-nueva.html` | El botón «Registrar Caja» queda deshabilitado mientras falte un dato |
| `c_validarPesoSaldo` | `PackingService.validarPeso()` | Mensaje del flujo 5.1 si el peso supera el saldo |
| `c_calcularSaldo` | `PackingService.getSaldo()` → `sumarPeso()` → `CajaRepository.sumarPesoPorOrden()` | Cantidad de la orden menos el peso ya empacado; la pantalla muestra también los datos del lote |
| `c_registrarCaja` | `PackingService.registrarCaja()` → `CajaRepository.save()` | Inserta la fila en `CAJA` |
| `c_asignarCodigoQR` | `PackingService.asignarCodigoQR()` | Ver CU-04 |
| `c_actualizarEstadoOrden` | Dentro de `registrarCaja()`: `orden.cambiarEstado(EN_PROCESO)` | Solo con la primera caja |
| `c_registrarBitacora` | `BitacoraService.registrar()` | Acción `CAJA_REGISTRADA` |
| `e_registroCajas`, `e_ordenPacking`, `e_loteCosecha`, `e_bitacora` | `CAJA`, `ORDEN_PACKING`, `LOTE_COSECHA`, `BITACORA` | |

**Diferencias:** `c_validarDatosCaja` y `c_actualizarEstadoOrden` no son métodos separados: son pasos dentro de `registrarCaja()`, que se ejecuta como una sola transacción.

---

## CU-04 Asignar Código QR/Barras

| Objeto | En el sistema | Detalle |
|---|---|---|
| `i_principal`, `i_registroCajas`, `c_registrarCaja` | Los mismos de CU-03 | CU-04 se ejecuta desde `registrarCaja()` |
| `c_asignarCodigoQR` | `PackingService.asignarCodigoQR()` | Hasta 3 intentos para obtener un código que no exista |
| `c_validarVinculacion` | Primera comprobación de `asignarCodigoQR()` | La orden debe tener lote y estar Pendiente o En Proceso |
| `c_generarCodigo` | `PackingService.generarCodigo()` | Código como `CJ-7KQ2M9XA` |
| `c_verificarUnicidad` | `PackingService.esUnico()` → `CajaRepository.existsByCodigoTrazabilidad()` | |
| `c_generarRepresentacion` | `CodigoQrService.generarQR()` y `generarBarras()` · `CajaController.imagenQr()` / `imagenBarras()` | Dibuja las imágenes PNG con la librería ZXing |
| `c_registrarBitacora` | `BitacoraService.registrar()` | `ERROR_CODIGO_TRAZABILIDAD` si falla (flujos 2.1 y 4.2) |
| `e_ordenPacking`, `e_loteCosecha`, `e_registroCajas`, `e_bitacora` | `ORDEN_PACKING`, `LOTE_COSECHA`, `CAJA`, `BITACORA` | |

**Diferencias:** `c_validarVinculacion` es un paso dentro de `asignarCodigoQR()`. Las imágenes QR y de barras no se guardan: se dibujan cada vez que se abre la etiqueta, a partir del código guardado en `CAJA`. El registro exitoso queda en la bitácora con la acción de CU-03.

---

## CU-05 Generar Orden de Packing

Recorrido: menú **«Órdenes de packing»** → **«Nueva Orden»** → filtrar → **«Seleccionar»** lote → cantidad y presentación → **«Generar Orden»**.

| Objeto | En el sistema | Detalle |
|---|---|---|
| `i_principal` | `panel/supervisor.html` | Botón «Nueva Orden» |
| `i_ordenesPacking` | `packing/ordenes.html`, `packing/orden-nueva.html` · `OrdenController.listar()`, `nueva()`, `generar()` | `/packing/ordenes` → `/packing/ordenes/nueva` |
| `c_consultarLotes` | `PackingService.listarLotesDisponibles()` → `LoteService.consultarCatalogo()` → `LoteCosechaRepository.findAllByOrderByCodigoLoteAsc()` | Filtros de fundo, variedad, calibre y fecha; excluye inmovilizados |
| `c_calcularStockDisponible` | `LoteService.stockNoComprometido()` → `OrdenPackingRepository.sumarCantidadPorLote()` | Stock del lote menos las órdenes Pendiente y En Proceso |
| `c_validarCantidad` | Validación dentro de `PackingService.generarOrden()` | Vuelve a calcular el stock y muestra el mensaje del flujo 7.1 |
| `c_generarOrden` | `PackingService.generarOrden()` → `OrdenPackingRepository.save()` | Estado Pendiente, código `OP-2026-00001` |
| `c_registrarBitacora` | `BitacoraService.registrar()` | Acción `ORDEN_GENERADA` |
| `e_loteCosecha`, `e_ordenPacking`, `e_bitacora` | `LOTE_COSECHA`, `ORDEN_PACKING`, `BITACORA` | |

**Diferencias:** `c_validarCantidad` es un paso dentro de `generarOrden()`.

---

## CU-06 Completar Orden de Packing

Recorrido: **«Órdenes de packing»** → filtro **«En Proceso»** → **«Ver»** → **«Completar Orden»** → **«Confirmar»**.

| Objeto | En el sistema | Detalle |
|---|---|---|
| `i_principal` | `panel/supervisor.html` | Acceso «Completar una orden» |
| `i_ordenesPacking` | `packing/ordenes.html`, `packing/orden.html` · `OrdenController.listar()`, `ver()`, `completar()` | Ventana de confirmación con el texto del paso 5 |
| `c_listarOrdenes` | `PackingService.listarOrdenes()` → `OrdenPackingRepository.findBySupervisorAndEstadoOrderByFechaCreacionDesc()` | |
| `c_obtenerResumenOrden` | `PackingService.resumir()` y `listarCajas()` | Lote, número de cajas, peso empacado y peso original del lote |
| `c_validarCajasOrden` | Comprobación dentro de `PackingService.completarOrden()` → `CajaRepository.countByOrden()` | Mensaje del flujo 4.1 si no hay cajas |
| `c_completarOrden` | `PackingService.completarOrden()` | Cambia a Completado y descuenta en una sola transacción |
| `c_descontarInventario` | `PackingService.descontarStock()` | Ver CU-07 |
| `c_registrarBitacora` | `BitacoraService.registrar()` | Acción `ORDEN_COMPLETADA` |
| `e_registroCajas`, `e_ordenPacking`, `e_loteCosecha`, `e_bitacora` | `CAJA`, `ORDEN_PACKING`, `LOTE_COSECHA`, `BITACORA` | |

**Diferencias:** `c_validarCajasOrden` es un paso dentro de `completarOrden()`.

---

## CU-07 Descontar Inventario

| Objeto | En el sistema | Detalle |
|---|---|---|
| `i_principal`, `i_ordenesPacking`, `c_completarOrden` | Los mismos de CU-06 | CU-07 se ejecuta desde `completarOrden()` |
| `c_descontarInventario` | `PackingService.descontarStock()` | |
| `c_calcularPesoProcesado` | `PackingService.sumarPeso()` → `CajaRepository.sumarPesoPorOrden()` | Suma del peso neto de las cajas de la orden |
| `c_validarStockLote` | Comprobación dentro de `descontarStock()` | Si el peso supera el stock: `INCONSISTENCIA_INVENTARIO` y se deshace todo |
| `c_actualizarStock` | `LoteCosecha.descontarStock()` + `LoteCosechaRepository.save()` | |
| `c_registrarBitacora` | `BitacoraService.registrar()` | Acción `DESCUENTO_INVENTARIO` con stock anterior, peso descontado y stock resultante |
| `e_registroCajas`, `e_loteCosecha`, `e_bitacora` | `CAJA`, `LOTE_COSECHA`, `BITACORA` | |

**Diferencias:** `c_validarStockLote` es un paso dentro de `descontarStock()`, y `c_actualizarStock` es un método de la propia entidad `LoteCosecha`.

---

## CU-08 Consultar Historial de Caja

Recorrido: menú **«Consulta de trazabilidad»** → escribir el código de la etiqueta → **«Consultar»**.

| Objeto | En el sistema | Detalle |
|---|---|---|
| `i_principal` | `panel/calidad.html` | También tiene el campo de consulta rápida |
| `i_consultaTrazabilidad` | `calidad/trazabilidad.html` · `CertificacionController.consultarHistorial()` | `/calidad/trazabilidad?codigo=…` |
| `c_capturarCodigo` | Campo del formulario; `consultarHistorial()` quita espacios y pasa a mayúsculas | Funciona con teclado o lector USB |
| `c_buscarCaja` | `CertificacionService.consultarHistorial()` → `CajaRepository.findByCodigoTrazabilidad()` | Mensaje del flujo 4.1 si no existe |
| `c_obtenerFichaTrazabilidad` | La pantalla recorre la cadena `caja → orden → lote` y `orden → supervisor` | Fundo, parcela, variedad, calibre, cosecha, peso, empaque, fecha y supervisor |
| `e_registroCajas`, `e_ordenPacking`, `e_loteCosecha`, `e_usuario` | `CAJA`, `ORDEN_PACKING`, `LOTE_COSECHA`, `USUARIO` | |

**Diferencias:** `c_obtenerFichaTrazabilidad` no es un método aparte: las relaciones JPA (`@ManyToOne`) cargan la orden, el lote y el supervisor a partir de la caja. El código se escribe a mano, tal como está impreso en la etiqueta.

---

## CU-09 Emitir Certificado de Trazabilidad

Recorrido: menú **«Certificación»** → **«Revisar lote»** → **«Solicitar Validación Fitosanitaria»** → certificado → **«Imprimir certificado»**.

| Objeto | En el sistema | Detalle |
|---|---|---|
| `i_principal` | `panel/calidad.html` | Botón «Emitir Certificado» |
| `i_certificacion` | `calidad/certificacion.html`, `calidad/certificacion-lote.html`, `certificados/ver.html` · `CertificacionController.pendientes()`, `resumen()`, `emitir()`, `verCertificado()` | `/calidad/certificacion` → `/calidad/certificacion/{idLote}` → `/calidad/certificados/{id}` |
| `c_listarLotesPendientes` | `CertificacionService.listarLotesPendientes()` → `LoteCosechaRepository.buscarPendientesDeCertificacion()` | Lotes con orden completada y sin certificado, incluidos los inmovilizados |
| `c_obtenerResumenLote` | `CertificacionService.getDatos()` → `CajaRepository.buscarSinCertificado()` | Número de cajas y peso total |
| `c_emitirCertificado` | `CertificacionService.emitirCertificado()` y `generar()` | El certificado y las cajas amparadas se guardan en una sola transacción |
| `c_validarEstadoSanitario` | `SenasaClient.validarEstadoSanitario()` | Ver CU-10 |
| `c_inmovilizarLote` | `CertificacionService.inmovilizar()` | Ver CU-11 |
| `c_levantarInmovilizacion` | `CertificacionService.levantarInmovilizacion()` | Lote a Habilitado y órdenes desbloqueadas |
| `c_registrarBitacora` | `BitacoraService.registrar()` | `CERTIFICADO_EMITIDO`, `CERTIFICACION_NO_CONCLUIDA`, `INMOVILIZACION_LEVANTADA` |
| `e_certificadoTrazabilidad`, `e_ordenPacking`, `e_loteCosecha`, `e_registroCajas`, `e_bitacora` | `CERTIFICADO_TRAZABILIDAD`, `ORDEN_PACKING`, `LOTE_COSECHA`, `CAJA`, `BITACORA` | |

**Diferencias:** coincide con el diagrama objeto por objeto. Además se guarda el Certificado Fitosanitario (`CERTIFICADO_FITOSANITARIO`), que no aparece en el diagrama pero sí en el modelo de dominio del informe. El PDF del paso 11 se obtiene con «Imprimir certificado» → «Guardar como PDF» del navegador.

---

## CU-10 Validar Estado Sanitario

| Objeto | En el sistema | Detalle |
|---|---|---|
| `i_principal`, `i_certificacion`, `c_emitirCertificado` | Los mismos de CU-09 | CU-10 se ejecuta desde `emitirCertificado()` |
| `c_validarEstadoSanitario` | Llamada a `SenasaClient.validarEstadoSanitario(lote)` | Envía lote, fundo, variedad y código de productor |
| `c_construirSolicitud` | `SenasaClientSimulado.construirSolicitud()` | Arma los datos del lote y la credencial; el simulador no los envía por HTTP |
| `e_credencialAPI` | `SenasaProperties.getApiKey()` | Se lee de la variable de entorno `SENASA_API_KEY`, no de una tabla |
| `i_apiSENASA` | Interfaz `SenasaClient`, implementada hoy por `SenasaClientSimulado` | Responde según las listas `senasa.simulado.*` de `application.properties` |
| `c_procesarRespuesta` | `RespuestaValidacion` + la decisión en `emitirCertificado()` | Conforme, No Conforme, Sin Respuesta, Error de Conexión, Error de Autenticación |
| `c_registrarBitacora` | `BitacoraService.registrar()` | Acción `VALIDACION_SENASA` con respuesta y tiempo de respuesta |
| `e_loteCosecha`, `e_bitacora` | `LOTE_COSECHA`, `BITACORA` | |

**Diferencias:** es el caso que más se aparta del diagrama, y es intencional: SENASA está **simulado**. `i_apiSENASA` es la interfaz Java `SenasaClient`; el día que exista la conexión real se agrega `SenasaClientHttp` (envío HTTP con JSON, API Key y corte a los 4 segundos) sin cambiar ningún servicio. `e_credencialAPI` es una variable de entorno, para no guardar secretos en la base de datos ni en el código.

---

## CU-11 Inmovilizar Lote

| Objeto | En el sistema | Detalle |
|---|---|---|
| `i_principal`, `i_certificacion`, `c_emitirCertificado` | Los mismos de CU-09 | CU-11 se ejecuta si SENASA responde «No Conforme» |
| `c_inmovilizarLote` | `CertificacionService.inmovilizar()` → `LoteCosecha.inmovilizar()` | Estado Inmovilizado, motivo y fecha de la no conformidad |
| `c_bloquearOrdenes` | Dentro de `inmovilizar()`: `OrdenPackingRepository.findByLoteAndEstadoIn()` y `orden.bloquear()` | Se omite si el lote ya estaba inmovilizado (flujo 2.1) |
| `c_notificarAlerta` | Aviso en `panel/calidad.html`, `panel/admin.html` y `calidad/inmovilizados.html`, más el mensaje del paso 5 | No se envían correos |
| `c_registrarBitacora` | `BitacoraService.registrar()` | Acción `LOTE_INMOVILIZADO` con el motivo completo |
| `e_ordenPacking`, `e_loteCosecha`, `e_bitacora` | `ORDEN_PACKING`, `LOTE_COSECHA`, `BITACORA` | |

**Diferencias:** `c_bloquearOrdenes` es un paso dentro de `inmovilizar()`. `c_notificarAlerta` se resuelve con avisos visibles en los paneles del Técnico de Calidad y del Administrador, que son los destinatarios que indica el paso 4.

---

## CU-02 Recuperar Contraseña (versión 2)

Los números (2.1, 3.1…) son los mensajes del diagrama de secuencia; en el código aparecen como comentarios junto a cada llamada.

| Elemento | En el sistema | Detalle |
|---|---|---|
| `i_recuperarContrasena` | `recuperar.html` · `RecuperacionController.abrir()`, `enviar()` · `/recuperar` | Campo «Correo electrónico», botón **«Enviar»** |
| Validar el correo (2.1, 2.2) | `RecuperacionService.validarCorreo()` → `UsuarioRepository.findByEmailIgnoreCase()` | Flujo 4.1: «El correo ingresado no está asociado a ninguna cuenta» |
| Generar el enlace (2.3, 2.4) | `RecuperacionService.generarToken()` → `TokenRecuperacionRepository.save()` | Enlace al azar de un solo uso, vence en 30 minutos; solo se guarda su resumen SHA-256 |
| Enviar el correo (2.5) | `EnvioCorreoSimulado.enviarCorreo()` | **Simulado:** el correo se escribe en la consola del servidor |
| `i_nuevaContrasena` (3.1 a 3.3) | `nueva-contrasena.html` · `RecuperacionController.abrirEnlace()` → `RecuperacionService.validarToken()` | Flujo 6.1: «El enlace de recuperación ha expirado. Solicite uno nuevo» |
| Guardar la contraseña (4.1 a 4.4) | `RecuperacionService.actualizarContrasena()` → `UsuarioService.criteriosIncumplidos()`, `Usuario.cambiarClave()`, `TokenRecuperacion.invalidar()` | Flujo 9.1: muestra los criterios que faltan; BCrypt |
| Bitácora (2.6, 4.5) | `BitacoraService.registrarDeUsuario()` | Acciones `RECUPERACION_SOLICITADA` y `CONTRASENA_RECUPERADA` |
| Entidades | `USUARIO`, `TOKEN_RECUPERACION`, `BITACORA` | |

**Diferencias:** no se envía un correo real (prototipo sin servidor de correo); todo lo demás sigue el diagrama.

---

## CU-12 Generar Manifiesto de Carga y CU-13 Registrar Parámetros Reefer (versión 2)

| Elemento | En el sistema | Detalle |
|---|---|---|
| `i_despachoReefer` | `despacho/reefer.html` · `DespachoController.nuevoManifiesto()` · `/despacho/reefer` | Lotes certificados y habilitados; botón **«Verificar vigencia y registrar parámetros Reefer»** |
| Listar lotes (CU-12, paso 2) | `DespachoService.listarLotes()` | Flujo 2.1: aviso si no hay lotes |
| Validar la selección | `DespachoService.validarSeleccion()` | Al menos un lote, todos certificados, habilitados y del mismo producto |
| Verificar vigencia (2.2 a 2.6) | `DespachoService.verificarVigencia()` → `SenasaClient.consultarVigencia()` | Flujo 4.1 (no vigente) y 4.2 (sin respuesta) con los textos del informe; se guarda el estado informado |
| `i_parametrosReefer` | `despacho/parametros.html` · `DespachoController.abrirParametros()`, `registrarParametros()` | Muestra los rangos del protocolo con la nota «referencial» |
| Rangos del producto (3.1) | `ProtocoloFrioService.obtenerRangos()` → `ProtocoloFrioRepository.findByProducto()` | |
| Validar parámetros (3.2 a 3.5) | `ProtocoloFrioService.validarHumedad()`, `validarTemperatura()`, `validarPrecinto()` | Flujos 5.1, 5.2 y 6.1 de CU-13 |
| Registrar parámetros (3.6 a 3.8) | `ProtocoloFrioService.registrarParametros()` → `ContenedorReeferRepository.save()` | Acción de bitácora `PARAMETROS_REEFER_REGISTRADOS` |
| Generar el manifiesto (2.1, 2.7 a 2.13) | `DespachoService.generarManifiesto()` → `crear()` → `cerrarDespacho()` → `ManifiestoCarga.bloquear()`, `LoteCosecha.marcarDespachado()` | Una sola transacción; RN-04: un manifiesto por contenedor |
| Documento | `despacho/manifiesto.html` · `DespachoController.verManifiesto()` | «Imprimir manifiesto» → «Guardar como PDF» del navegador |
| Entidades | `LOTE_COSECHA`, `CERTIFICADO_TRAZABILIDAD`, `CERTIFICADO_FITOSANITARIO`, `PROTOCOLO_FRIO`, `CONTENEDOR_REEFER`, `MANIFIESTO_CARGA`, `BITACORA` | |

**Diferencias:** SENASA está simulado también para la vigencia. Los rangos de frío los registra el Administrador y son referenciales, porque el informe no da valores oficiales. Se exige que los lotes de un contenedor sean del mismo producto (supuesto: los rangos se definen por producto).

---

## Resumen de diferencias y cómo explicarlas

| Diferencia | Casos | Explicación para la sustentación |
|---|---|---|
| Algunos controles `c_` son pasos dentro de un método y no métodos separados | CU-03, CU-04, CU-05, CU-06, CU-07, CU-11 | En el análisis cada responsabilidad es un objeto de control; en el diseño se agrupan en un servicio. Agruparlos garantiza que el paso se ejecute dentro de la misma transacción (por ejemplo, completar la orden y descontar el stock, o se hacen los dos o ninguno). |
| `e_rol` es una enumeración, no una tabla | CU-01 | Los cuatro roles son fijos y los define el informe; una tabla no aporta nada. |
| La ficha de trazabilidad no es un método aparte | CU-08 | Las relaciones entre entidades permiten llegar del código de la caja a la orden, el lote y el supervisor. |
| QR y código de barras se dibujan al mostrar la etiqueta | CU-04 | Se guarda el código único; la imagen siempre se puede volver a generar a partir de él. |
| SENASA simulado (sin envío HTTP); la credencial es una variable de entorno | CU-10, CU-12 | Prototipo académico sin acceso al servicio real. La interfaz `SenasaClient` permite reemplazar el simulador sin cambiar el resto del sistema (RNF-06). |
| La alerta es un aviso en pantalla | CU-11 | Llega a los dos actores que indica el caso de uso, sin depender de un servidor de correo. |
| Panel distinto para cada rol | Todos | `i_principal` es una sola interfaz en los diagramas; el sistema muestra a cada actor solo lo que le corresponde (RNF-01). |
| El correo de recuperación es simulado | CU-02 | Se muestra en la consola del servidor; el enlace, su vencimiento y su uso único funcionan como en el diagrama. |
| Rangos de frío referenciales, editables por el Administrador | CU-13 | El informe no da valores oficiales por producto; se marcan «Referencial» para no presentarlos como datos de Virú S.A. |
| Mantenimiento de productos y lotes por el Administrador | Ningún diagrama | Supuesto de implementación: el informe no define cómo se registran los lotes, y CU-05 necesita que existan. |
