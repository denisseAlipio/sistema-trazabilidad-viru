# ViruTrace — Estado del proyecto (explicado fácil)

Última actualización: 04/12/2026.

> **En pocas palabras:** ViruTrace es una página web que sigue el camino de cada caja de fruta de Virú S.A., desde el campo hasta el contenedor que viaja en el barco. Ya está terminada la versión 2: todas las pantallas funcionan, los datos se guardan en Oracle, las **41 pruebas automáticas pasan** y cada flujo se probó a mano en el navegador.

Este documento sirve para **entender el sistema y explicarlo al docente**. Primero cuenta la idea general; después baja al detalle del código. Al final hay preguntas frecuentes del docente y un glosario.

---

## 1. ¿Qué problema resuelve?

Cuando una caja de fruta llega a otro país, Virú tiene que poder decir **de dónde salió**: de qué lote, de qué fundo, quién la empacó, qué certificado tiene y en qué contenedor viajó. Eso se llama **trazabilidad**.

ViruTrace guarda cada paso del proceso para que esa pregunta se responda escribiendo el código de la caja.

### Quiénes lo usan (4 roles)

| Rol | Qué hace en el sistema |
|---|---|
| **Supervisor de Packing** | Crea órdenes de empaque, registra las cajas (con su QR) y completa las órdenes. |
| **Técnico de Calidad** | Consulta la trazabilidad de una caja y certifica los lotes con SENASA. Si SENASA dice que no, el lote se inmoviliza. |
| **Jefe de Despacho** | Arma el contenedor Reefer (refrigerado), registra temperatura, humedad y precinto, y genera el Manifiesto de Carga. |
| **Administrador** | Crea usuarios, mantiene productos y lotes, define los rangos de frío y revisa la bitácora. |

Cada rol solo ve sus propias pantallas. Si alguien escribe a mano la dirección de otro módulo, el sistema responde «Acceso denegado» (error 403).

---

## 2. El viaje de una caja (la historia completa)

Así avanza la fruta dentro del sistema. Cada paso es un caso de uso (CU) del informe:

```
 1. LOTE DE COSECHA        La fruta llega del campo (ej. L-2026-0101, 2450 kg).
        │
 2. ORDEN DE PACKING       El Supervisor pide empacar parte del lote (CU-05).
        │
 3. CAJAS                  Se registra cada caja con su código único y su QR (CU-03, CU-04).
        │
 4. ORDEN COMPLETADA       Se cierra la orden y se descuenta el stock del lote (CU-06, CU-07).
        │
 5. CERTIFICACIÓN          Calidad pregunta a SENASA si el lote está sano (CU-09, CU-10).
        │                   ├─ Conforme    → se emite el certificado y ampara las cajas.
        │                   └─ No conforme → el lote queda inmovilizado (CU-11).
        │
 6. DESPACHO REEFER        Despacho revisa que el certificado siga vigente, registra el
        │                   frío del contenedor y genera el Manifiesto de Carga (CU-12, CU-13).
        │
 7. LOTE DESPACHADO        El lote ya salió: no acepta más órdenes ni cajas.
```

En cualquier momento, Calidad puede escribir el código de una caja y ver todo este recorrido (CU-08).

---

## 3. ¿Cómo está construido el código?

### 3.1 Las herramientas y para qué sirve cada una

| Herramienta | Para qué la usamos |
|---|---|
| **Java 17** | El lenguaje en que está escrito todo el sistema. |
| **Spring Boot 4.1.2** | Arranca la aplicación web sin configurar un servidor aparte (trae Tomcat adentro). |
| **Spring MVC + Thymeleaf** | Spring recibe la petición; Thymeleaf arma la página HTML con los datos. |
| **Spring Data JPA (Hibernate)** | Convierte las clases de Java en tablas de Oracle y escribe el SQL por nosotros. |
| **Spring Security** | Inicio de sesión, contraseñas cifradas y permisos por rol. |
| **Oracle 21c XE** | La base de datos donde se guarda todo. |
| **Bootstrap 5** | El diseño de las pantallas (botones, tablas, colores). Va incluido, funciona sin internet. |
| **ZXing** | Dibuja el código QR y el código de barras de cada caja. |
| **Maven** | Descarga las librerías, compila y corre las pruebas. |

### 3.2 Las capas (la idea más importante)

El sistema está ordenado **por capas**, como un restaurante:

| Capa | En el restaurante | En ViruTrace | Carpeta |
|---|---|---|---|
| **Vista** | La carta y el plato servido | Las pantallas HTML | `templates/` |
| **Controller** | El mesero: toma el pedido y lo lleva | Recibe lo que el usuario envía y elige qué pantalla mostrar. **No decide reglas.** | `controller/` |
| **Service** | El cocinero: sabe la receta | Aquí están **las reglas de negocio**: valida, calcula y decide. | `service/` |
| **Repository** | El ayudante que va al almacén | Pide y guarda datos en Oracle. | `repository/` |
| **Model (entidad)** | Los ingredientes con su etiqueta | Una clase Java por cada tabla de Oracle. | `model/` |
| **Oracle** | El almacén | Donde los datos quedan guardados. | — |

```
Navegador ──> Controller ──> Service ──> Repository ──> Oracle
 (pantalla)   (recibe y      (valida y    (consulta)     (tablas)
               responde)      decide)
```

**Regla de oro:** cada capa solo habla con la de al lado. Por eso, si cambia una regla, solo se toca el Service; si cambia una pantalla, solo el HTML.

Otras carpetas de apoyo:

| Carpeta | Qué tiene, en simple |
|---|---|
| `model/enums` | Listas cerradas de valores, por ejemplo los estados de una orden (Pendiente, En Proceso, Completado). |
| `dto` | «Paquetes» de datos ya calculados para mostrar en pantalla (por ejemplo, los números del panel). |
| `senasa` | La conexión con SENASA. Es un **simulador**: responde según listas que están en `application.properties`. |
| `config` | Seguridad, datos de prueba al arrancar y protección de la bitácora. |
| `exception` | `ReglaNegocioException`: el «aviso» que lanza un servicio cuando una regla no se cumple. |

### 3.3 Ejemplo paso a paso: «Generar Orden» (CU-05)

1. El Supervisor llena el formulario y presiona **Generar Orden**. El navegador envía los datos a `POST /packing/ordenes`.
2. **Spring Security** (`SeguridadConfig`) revisa que tenga el rol Supervisor de Packing. Si no lo tiene: error 403.
3. El **mesero**, `OrdenController.generar()`, recibe los datos y se los pasa al cocinero.
4. El **cocinero**, `PackingService.generarOrden()`, revisa las reglas. Por ejemplo, pregunta cuánto stock libre queda con `LoteService.stockNoComprometido()`.
5. Si todo está bien, `OrdenPackingRepository.save()` guarda la orden en la tabla `ORDEN_PACKING`.
6. `BitacoraService.registrar()` anota en la `BITACORA` quién lo hizo, cuándo y desde qué IP.
7. El controlador muestra la orden con el mensaje de éxito.
8. Si una regla falla (por ejemplo, no hay stock), el servicio lanza `ReglaNegocioException`. El controlador la «atrapa» con `try/catch` y vuelve a mostrar el formulario con el mensaje de error.

### 3.4 Qué clase se ejecuta con cada botón

| Botón en pantalla | Controller (mesero) | Service (cocinero) | Dónde se guarda |
|---|---|---|---|
| «Registrar Caja» | `CajaController.registrarCaja` | `PackingService.registrarCaja` → `getSaldo`, `validarPeso`, `asignarCodigoQR`, `esUnico` | `CAJA` |
| «Completar Orden» | `OrdenController.completar` | `PackingService.completarOrden` → `sumarPeso`, `descontarStock` | `ORDEN_PACKING`, `LOTE_COSECHA` |
| «Consultar» (trazabilidad) | `CertificacionController.consultarHistorial` | `CertificacionService.consultarHistorial` | lee `CAJA` |
| «Solicitar Validación Fitosanitaria» | `CertificacionController.emitir` | `CertificacionService.emitirCertificado` → `SenasaClient.validarEstadoSanitario` → `generar` o `inmovilizar` | `CERTIFICADO_TRAZABILIDAD`, `CAJA`, `LOTE_COSECHA` |
| «Iniciar Sesión» | Spring Security | `DetallesUsuarioService.loadUserByUsername` → `UsuarioService` | lee `USUARIO` |
| «Verificar vigencia» (despacho) | `DespachoController.abrirParametros` | `DespachoService.validarSeleccion`, `verificarVigencia`; `ProtocoloFrioService.obtenerRangos` | lee `CERTIFICADO_FITOSANITARIO`, `PROTOCOLO_FRIO` |
| «Registrar parámetros» (CU-13) | `DespachoController.registrarParametros` | `ProtocoloFrioService.registrarParametros` → `validarHumedad`, `validarTemperatura`, `validarPrecinto` | `CONTENEDOR_REEFER` |
| «Generar Manifiesto de Carga» (CU-12) | `DespachoController.generarManifiesto` | `DespachoService.generarManifiesto` → `verificarVigencia`, `crear`, `cerrarDespacho` | `MANIFIESTO_CARGA`, `LOTE_COSECHA` |
| «Enviar» (olvidé mi contraseña) | `RecuperacionController.enviar` | `RecuperacionService.validarCorreo` → `generarToken` → `EnvioCorreoSimulado.enviarCorreo` | `TOKEN_RECUPERACION` |
| «Guardar contraseña» | `RecuperacionController.guardar` | `RecuperacionService.validarToken`, `actualizarContrasena` | `USUARIO`, `TOKEN_RECUPERACION` |

> **Tip para explicar:** todas las clases del código tienen comentarios en español. Cada entidad tiene una sección «Relaciones:», y cada método dice qué recibe (`@param`), qué devuelve (`@return`) y cuándo da error (`@throws`).

---

## 4. La base de datos

### 4.1 Conexión (sin contraseñas)

- Dirección: `jdbc:oracle:thin:@//localhost:1521/XEPDB1`. Esquema: `VIRUTRACE`.
- El usuario y la contraseña de Oracle **no están escritos en ningún archivo**. Se leen de las variables de entorno de Windows `VIRUTRACE_DB_USER` y `VIRUTRACE_DB_PASSWORD`.
- `ddl-auto=update`: al arrancar, Hibernate crea las tablas o columnas que falten. **Nunca borra nada.**

### 4.2 Las 12 tablas, en simple

| Tabla | Qué guarda |
|---|---|
| `USUARIO` | Las personas que entran al sistema, su rol y su contraseña cifrada. |
| `PRODUCTO` | Los tipos de fruta (por ejemplo, «Espárrago verde»). |
| `LOTE_COSECHA` | Cada lote que llega del campo: fundo, parcela, variedad, peso y estado. |
| `ORDEN_PACKING` | El pedido de empacar parte de un lote. |
| `CAJA` | Cada caja empacada, con su código único (el del QR). |
| `CERTIFICADO_TRAZABILIDAD` | El certificado que emite Calidad cuando SENASA aprueba el lote. |
| `CERTIFICADO_FITOSANITARIO` | Los datos sanitarios que devuelve SENASA (con su fecha de vencimiento). |
| `PROTOCOLO_FRIO` | Los rangos de temperatura y humedad permitidos para cada producto. |
| `CONTENEDOR_REEFER` | El contenedor refrigerado: código, temperatura, humedad y precinto. |
| `MANIFIESTO_CARGA` | El documento final del despacho: qué lotes van en qué contenedor. |
| `BITACORA` | El «cuaderno de registro»: quién hizo qué, cuándo y desde qué IP. |
| `TOKEN_RECUPERACION` | Los enlaces de «olvidé mi contraseña». |

### 4.3 Cómo se relacionan las tablas

Se lee «muchos → uno». Por ejemplo, «muchas cajas → una orden» quiere decir que una orden tiene muchas cajas, pero cada caja pertenece a una sola orden.

```
PRODUCTO ──1:1── PROTOCOLO_FRIO ──1:N── CONTENEDOR_REEFER ──1:1── MANIFIESTO_CARGA
   │                                                                     │
   1:N                                                                   1:N
   │                                                                     │
LOTE_COSECHA ────────────────────────────────────────────────────────────┘
   │  ├──1:1── CERTIFICADO_FITOSANITARIO
   │  └──1:1── CERTIFICADO_TRAZABILIDAD ──1:N──┐
   1:N                                         │
   │                                           │
ORDEN_PACKING ──1:N── CAJA ◄──────────────────┘ (el certificado «ampara» las cajas)
```

- **Producto → Lote:** un producto tiene muchos lotes; cada lote es de un solo producto.
- **Producto → Protocolo de frío:** cada producto tiene como máximo un protocolo (sus rangos de frío).
- **Lote → Orden → Caja:** un lote tiene muchas órdenes; una orden tiene muchas cajas. Así, cada caja sabe de qué lote salió (**RN01**).
- **Lote → Certificados:** cada lote tiene como máximo un certificado de trazabilidad y uno fitosanitario.
- **Certificado de trazabilidad → Cajas:** un certificado ampara muchas cajas. Antes de certificar, la caja tiene ese campo vacío.
- **Contenedor → Manifiesto:** un contenedor tiene un solo manifiesto (**RN-04**).
- **Manifiesto → Lotes:** un manifiesto lleva muchos lotes. El lote tiene el campo vacío hasta que se despacha.
- **Usuario:** aparece como responsable en muchas tablas: la orden (supervisor), la caja, el certificado (técnico), el manifiesto (jefe de despacho), la bitácora y los enlaces de recuperación.

### 4.4 Dos protecciones especiales en Oracle

- **La bitácora no se puede cambiar ni borrar (RN06).** Al arrancar, la clase `config/ProteccionBitacora` crea el disparador `TRG_BITACORA_INALTERABLE`. Si alguien intenta un `UPDATE` o `DELETE` en `BITACORA`, Oracle lo rechaza con el error ORA-20001.
- **Ajuste del estado «Despachado».** Hibernate no cambia las reglas `CHECK` que ya existen. La clase `config/AjusteEsquema` actualiza la regla de `LOTE_COSECHA.ESTADO` para que acepte `DESPACHADO`. No borra ni modifica datos.

---

## 5. Las reglas de negocio (RN)

| Regla | Qué dice, en simple | Dónde está en el código |
|---|---|---|
| **RN01** | Toda caja pertenece a una orden, y la orden a un lote. Así se sabe el origen de cada caja. | `Caja`, `OrdenPacking`, `PackingService.registrarCaja` |
| **RN-02** | Solo se despachan lotes **certificados**, que no estén inmovilizados ni ya despachados. | `DespachoService.validarSeleccion` |
| **RN-03** | La temperatura y la humedad del contenedor deben estar dentro del protocolo de frío del producto. | `ProtocoloFrioService.validarTemperatura`, `validarHumedad` |
| **RN-04** | Un contenedor tiene **un solo** manifiesto, y el manifiesto queda **bloqueado** (no se puede modificar). | `ManifiestoCarga`, `DespachoService.cerrarDespacho` |
| **RN-05** | Antes de despachar, el Certificado Fitosanitario debe estar **vigente**. | `DespachoService.verificarVigencia` |
| **RN06** | La bitácora es inalterable: nadie puede modificar ni borrar sus registros. | `BitacoraService`, `ProteccionBitacora` |

---

## 6. Los módulos

| Módulo | Requisito | Clases principales | Métodos clave |
|---|---|---|---|
| Acceso | CU-01, RF-13 | `SeguridadConfig`, `DetallesUsuarioService`, `ManejadorLoginExitoso`, `ManejadorLoginFallido`, `AccesoController` | permisos por URL; bloqueo de 15 min tras 3 intentos |
| Usuarios y roles | RF-14 | `UsuarioService`, `AdminController` | `crearUsuario`, `actualizarUsuario`, `cambiarEstado`, `cambiarContrasena`, `desbloquear`, `validarPolitica` |
| Bitácora | RF-15, RN06 | `BitacoraService`, `Bitacora`, `ProteccionBitacora` | `registrar`, `registrarDeUsuario`, `listar` |
| Productos y lotes | RF-04 y supuesto | `ProductoService`, `LoteService`, `CatalogoAdminController` | `consultarCatalogo`, `stockNoComprometido`, `registrar`, `actualizar` |
| Packing | CU-03 a CU-07, RF-01 a RF-04 | `PackingService`, `CodigoQrService`, `OrdenController`, `CajaController` | `generarOrden`, `registrarCaja`, `completarOrden`, `descontarStock`, `generarQR`, `generarBarras` |
| Certificación | CU-08 a CU-11, RF-05 a RF-07, RF-11, RF-12 | `CertificacionService`, `SenasaClient`, `SenasaClientSimulado`, `CertificacionController` | `consultarHistorial`, `emitirCertificado`, `generar`, `inmovilizar`, `levantarInmovilizacion` |
| Despacho Reefer | CU-12, CU-13, RF-08 a RF-10, RN-02 a RN-05 | `DespachoService`, `ProtocoloFrioService`, `DespachoController` | `validarSeleccion`, `verificarVigencia`, `registrarParametros`, `generarManifiesto`, `cerrarDespacho` |
| Protocolo de frío | supuesto, apoyo a CU-13 | `ProtocoloFrioService`, `CatalogoAdminController` | `buscar`, `guardarRangos` |
| Recuperar contraseña | CU-02 | `RecuperacionService`, `EnvioCorreoSimulado`, `RecuperacionController` | `validarCorreo`, `generarToken`, `validarToken`, `actualizarContrasena` |
| Panel por rol | CU-01 paso 7 | `PanelController`, `PanelService`, `MenuService` | `mostrarPanel`, `indicadoresSupervisor`, `indicadoresTecnico`, `indicadoresDespacho`, `indicadoresAdministrador` |

Permisos por dirección (los revisa el servidor, no solo la pantalla): `/packing/**` Supervisor de Packing, `/calidad/**` Técnico de Calidad, `/despacho/**` Jefe de Despacho, `/admin/**` Administrador.

---

## 7. ¿Qué funciona y qué falta?

### ✅ Funciona completo (probado con pruebas automáticas y en el navegador)

- Iniciar y cerrar sesión. Contraseñas cifradas con BCrypt. Bloqueo tras 3 intentos fallidos; el Administrador puede desbloquear.
- Un panel distinto para cada rol, con su menú y sus números sacados de Oracle.
- Acceso denegado (403) si se entra a un módulo de otro rol.
- Usuarios: crear, editar, activar/desactivar y cambiar contraseña con la política de CU-02.
- Productos y lotes: consultar, registrar y actualizar. Catálogo con filtros y stock libre (RF-04).
- Packing completo: generar orden (CU-05), registrar cajas con código único, QR y código de barras (CU-03, CU-04), y completar la orden descontando el stock (CU-06, CU-07).
- Consulta de trazabilidad por código de caja (CU-08).
- Certificación con SENASA simulado: emitir certificado y amparar cajas (CU-09, CU-10); inmovilizar el lote y bloquear sus órdenes (CU-11).
- Bitácora: registra las operaciones, se consulta con filtros y está protegida (RF-15).
- Despacho Reefer (CU-12, CU-13): elegir lotes certificados del mismo producto, revisar la vigencia con SENASA, validar el frío contra el protocolo, generar el manifiesto bloqueado y marcar los lotes como «Despachado». Probado en el navegador el 02/12/2026 y con los datos de ejemplo (manifiestos `MC-2026-00003` y `00004`).
- Un lote despachado ya no acepta órdenes ni cajas.
- Protocolo de frío por producto, editable por el Administrador, con la marca «Referencial».
- Recuperar contraseña (CU-02): enlace de un solo uso que vence en 30 minutos. El correo es **simulado**: aparece en la consola del servidor.

### ⚠️ Funciona en parte

- **«PDF» del certificado y del manifiesto:** se imprimen desde el navegador con «Guardar como PDF». No hay un generador de PDF propio.
- **Lectura del código de la caja (CU-08):** se escribe a mano. No se lee con la cámara.
- **Alertas de inmovilización (CU-11, paso 4):** aparecen como avisos en los paneles del Técnico y del Administrador; no se envían correos.
- **Revalidar un lote inmovilizado:** probado solo con pruebas automáticas.
- **Respuestas «Sin Respuesta», «Error de Conexión» y «Error de Autenticación» de SENASA:** están programadas; la primera tiene prueba automática. No se recorrieron en el navegador.

### ❌ Fuera del alcance del prototipo

- Envío real de correos (se usa un correo simulado).
- Conexión real con SENASA (RNF-07) y corte real a los 4 segundos (RNF-02).
- Disponibilidad y copias de respaldo (RNF-05): es infraestructura, no código.

---

## 8. Datos de prueba

Todos los datos son **ficticios**. No son datos reales de Virú S.A. En Oracle solo quedan los **datos de ejemplo** de la sección 8.1 y los usuarios.

- **Usuarios demo:** `admin.demo`, `supervisor.demo`, `calidad.demo` y `despacho.demo`. En una instalación nueva los crea `config/CargaDatosIniciales`, **solo** si existe la variable de entorno `VIRUTRACE_DEMO_CLAVE`. La clave no está escrita en ningún archivo; en Oracle solo se guarda su versión cifrada. Después cada clave se cambia desde «Usuarios y roles».
- `prueba.bloqueo` es un usuario que se usó para probar el bloqueo de cuenta. Está desactivado y no se puede borrar porque tiene registros en la bitácora.
- Correos de los usuarios: `<usuario>@virutrace.test` (dominio inventado).
- **Cómo responde el SENASA simulado** (se configura en `application.properties`):
  - `L-2026-0106`: No Conforme (por eso está inmovilizado).
  - Las listas «Sin Respuesta», «Error de Conexión» y «Error de Autenticación» están vacías. Para probar uno de esos casos, se agrega el código de un lote sin certificar (por ejemplo `L-2026-0108`) a la lista y se reinicia.
  - Todos los demás: Conforme.
- **Vigencia en el despacho:** las listas de «expirado», «revocado» y «error de conexión» están vacías. Para probar esos casos se agrega el código del lote (por ejemplo `L-2026-0103`) a la lista y se reinicia. Un certificado con fecha vencida también se informa como Expirado.
- **Limpieza del 04/12/2026:** se borraron los datos de las primeras pruebas: productos «Producto Demo A/B», «Arándanos» y «Palta», lotes `L-DEMO-01` a `L-DEMO-08`, `L-VERIF-01` y `L-VERIF-NC`, con sus órdenes, cajas, certificados y los manifiestos `MC-2026-00001` y `00002` (39 filas). Hay un respaldo en CSV en la carpeta `respaldos/`, que no se sube a GitHub. La **bitácora no se tocó**: sigue mostrando esas operaciones, porque es el historial de auditoría (RN06).

### 8.1 Datos de ejemplo (cargados el 04/12/2026)

Para que el sistema se vea con información parecida a la real, la clase `config/CargaDatosEjemplo` cargó **unos 75 registros**. No son INSERT escritos a mano: la clase llama a **los mismos servicios que usan las pantallas**. Por eso cada dato cumple RN01 a RN06, el stock cuadra, cada caja tiene su código y QR, y todo quedó en la bitácora a nombre de la persona que lo «hizo».

| Qué | Cantidad | Detalle |
|---|---|---|
| Productos | 4 | Espárrago verde, Arándano, Palta Hass, Alcachofa |
| Protocolos de frío («Referencial») | 4 | Espárrago y alcachofa de 0 a 2 °C y 95 a 100 %; arándano de −0,5 a 0,5 °C y 90 a 95 %; palta de 5 a 7 °C y 85 a 90 % |
| Lotes | 12 | `L-2026-0101` a `L-2026-0112`, cosechados en noviembre de 2026 |
| Usuarios | 6 | Supervisores `jramos` y `lparedes`; técnicos `cmendoza` y `rvillanueva`; jefes de despacho `msaldana` y `atorres` |
| Órdenes de packing | 11 | 6 completadas, 2 en proceso y 3 pendientes (una de ellas bloqueada) |
| Cajas y pallets | 24 | Cada una con su código `CJ-…` y su QR |
| Certificados de trazabilidad | 5 | Lotes 0101, 0102, 0103, 0105 y 0109 |
| Lote inmovilizado | 1 | `L-2026-0106` (SENASA simulado responde No Conforme); su orden pendiente quedó bloqueada |
| Manifiestos de carga | 2 | `MC-2026-00003`: contenedor `VTCU4810021`, lotes 0101 y 0102 (espárrago, 1 460 kg). `MC-2026-00004`: contenedor `VTCU4810038`, lote 0105 (arándano, 328,5 kg) |

Lotes que quedan listos para probar en pantalla:
- **Para despachar:** `L-2026-0103` (espárrago) y `L-2026-0109` (palta) ya están certificados.
- **Para certificar:** `L-2026-0104` y `L-2026-0110` tienen órdenes en proceso; al completarlas, se pueden certificar.
- **Para packing:** `L-2026-0107`, `L-2026-0108`, `L-2026-0111` y `L-2026-0112` tienen stock libre.

**Claves de los usuarios nuevos:** cada uno recibió una clave **aleatoria distinta que nadie conoce** (no se imprime ni se guarda; Oracle solo tiene su hash). Para entrar con uno, `admin.demo` le asigna una clave en «Usuarios y roles» → Editar → «Restablecer contraseña». Los usuarios que ya existían (`admin.demo` y los demás) no se tocaron.

**Cómo se vuelve a usar:** la carga está apagada (`virutrace.datos-ejemplo.cargar=false`). Se activa arrancando una vez con `--virutrace.datos-ejemplo.cargar=true`. Si el lote `L-2026-0101` ya existe, no hace nada, así que nunca duplica datos. En una base de datos nueva, primero se crean los usuarios demo y después se activa esta carga.

**Códigos automáticos:** el sistema asigna solo los códigos de lote (`L-2026-0113`, `L-2026-0114`…), orden (`OP-`), caja (`CJ-`), certificado (`CT-`) y manifiesto (`MC-`). En «Nuevo lote» el código aparece de referencia y no se escribe. Siguen siendo manuales los códigos que vienen del mundo real: el del productor, el número del contenedor y el precinto de aduanas.

**Supuesto:** el informe no nombra productos. Los cultivos y variedades (UC-157, Atlas, Biloxi, Ventura, Hass, Imperial Star) son comunes en la agroexportación, pero **no son el catálogo oficial de Virú S.A.** Los fundos, productores, personas, contenedores y precintos son inventados. Los rangos de frío son valores generales de conservación, marcados «Referencial».

---

## 9. Decisiones que tomamos y por qué

Cuando el informe no decía algo, tomamos una decisión y la marcamos. Hay tres tipos:

- **Explícito:** lo dice el informe tal cual.
- **Inferido:** el informe no lo dice directo, pero se deduce.
- **Supuesto:** el informe no lo dice; lo decidimos nosotros con criterio.

**Explícito en el informe:** los textos de los mensajes, los estados de la orden, el bloqueo de cuenta (3 intentos, 15 minutos), la política de contraseñas y que el stock se descuenta solo al completar la orden.

**Inferido del informe:**
- Cada supervisor ve solo sus órdenes (CU-03 paso 2 dice «asignadas al Supervisor»).
- El Certificado Fitosanitario se guarda con los datos que devuelve SENASA cuando responde «Conforme».
- Las cajas que ampara un certificado son las de las órdenes completadas del lote.

**Supuestos (decididos por el grupo):**
- Los productos y lotes los mantiene el Administrador (el informe no tiene un caso de uso para eso).
- Un lote solo se puede editar mientras no tenga órdenes.
- Los códigos `L-`, `OP-`, `CT-` y `MC-` los asigna el sistema como «el número más alto del año + 1» (clase `service/Correlativo`). Así no se repiten aunque se borren registros; pueden quedar huecos (por ejemplo, no existe `MC-2026-00001`). En un sistema real se usaría una secuencia de Oracle.
- Cada registro de bitácora se guarda aparte, para que quede aunque la operación principal falle.
- La consulta a SENASA se hace **fuera** de la transacción de la base de datos (para no tener Oracle esperando a un servicio externo). Lo que sí va junto, «todo o nada», es: emitir el certificado y amparar las cajas; o crear el manifiesto, bloquearlo y marcar los lotes como despachados.
- Todos los lotes de un contenedor deben ser del mismo producto, porque los rangos de frío son por producto.
- Los rangos de frío los registra el Administrador y dicen «Referencial», porque el informe no da valores oficiales.
- La vigencia se revisa dos veces: al pasar a los parámetros (CU-12 paso 4) y otra vez al generar el manifiesto (mensaje 2.2 del diagrama de secuencia).
- Un lote despachado no acepta órdenes ni cajas nuevas.
- Si se pide recuperar la contraseña de una cuenta desactivada, se muestra el mismo mensaje que con un correo no registrado: una cuenta desactivada no puede recuperar el acceso.
- Si se pide un enlace nuevo, el anterior deja de servir.
- Los datos de ejemplo (sección 8.1) se cargan con los servicios del sistema, no con INSERT directos, para que cumplan todas las reglas. Sus usuarios reciben claves aleatorias que nadie conoce.

**RN-04 (decidido el 02/12/2026):** el grupo decidió dejarlo como está. Un manifiesto por cada registro de contenedor; el mismo código de contenedor sí puede aparecer en otro despacho, porque un contenedor físico se reutiliza en otro viaje.

---

## 10. Problemas conocidos (y por qué no son graves en un prototipo)

- **El dueño del esquema podría desactivar el disparador de la bitácora.** En un sistema real, la aplicación usaría un usuario de Oracle sin ese permiso.
- **Dos órdenes en el mismo instante** podrían calcular el mismo código. Oracle rechazaría la segunda porque el código es `UNIQUE`; no se duplica nada.
- **Los id internos tienen saltos** (por ejemplo, una orden con id 15). Es por las pruebas automáticas, que crean datos y los deshacen. Los códigos que ve el usuario (`OP-2026-…`) avanzan de uno en uno; solo tienen huecos donde se borraron datos en la limpieza.
- **Cajas registradas después de certificar el lote** quedan sin amparar, porque un lote tiene un solo certificado.
- Al arrancar aparecen dos avisos `WARN` (`HHH100123` y `open-in-view`). Son solo informativos.

---

## 11. Cómo ejecutarlo y probarlo

1. Abrir `trazabilidad-viru` en NetBeans y presionar **Run**. Esperar la línea `Started TrazabilidadApplication`.
2. Abrir `http://localhost:8080` en el navegador.
3. Entrar con un usuario demo y la clave que le asignó el Administrador.

| Qué probar | Usuario | Pasos |
|---|---|---|
| Stock con filtros (RF-04) | `supervisor.demo` | Catálogo de lotes → filtrar por fundo |
| Generar orden (CU-05) | `supervisor.demo` | Nueva Orden → elegir `L-2026-0108` → cantidad y presentación → Generar Orden |
| Stock insuficiente | `supervisor.demo` | Igual, con `L-2026-0112` y más de 800 kg |
| Registrar cajas y QR (CU-03, CU-04) | `supervisor.demo` | Registro de cajas → elegir la orden → Registrar Caja → aparece la etiqueta |
| Completar orden (CU-06, CU-07) | `supervisor.demo` | Órdenes de packing → Ver → Completar Orden → Confirmar; revisar el stock |
| Trazabilidad (CU-08) | `calidad.demo` | Consulta de trazabilidad → escribir el código `CJ-…` de una etiqueta |
| Emitir certificado (CU-09) | `calidad.demo` | Certificación → Revisar lote → Solicitar Validación Fitosanitaria |
| Inmovilizar (CU-11) | `calidad.demo` | Agregar un lote a la lista «No Conforme» del simulador, reiniciar y certificarlo (antes necesita una orden completada). Ya hay uno: `L-2026-0106` |
| Despacho Reefer (CU-12, CU-13) | `despacho.demo` | Despacho Reefer → marcar lotes del mismo producto → código del contenedor → Verificar vigencia → temperatura, humedad y precinto → Registrar parámetros → Generar Manifiesto de Carga → Imprimir |
| Frío fuera de rango | `despacho.demo` | En «Parámetros del contenedor», poner una temperatura o humedad fuera de los rangos que se muestran |
| Protocolo de frío | `admin.demo` | Productos y protocolo de frío → Protocolo de frío → editar rangos |
| Recuperar contraseña (CU-02) | sin sesión | «¿Olvidó su contraseña?» → correo `<usuario>@virutrace.test` → copiar el enlace de la consola del servidor → nueva contraseña |
| Certificados | `despacho.demo` | Certificados → Ver certificado y cajas |
| Usuarios y roles (RF-14) | `admin.demo` | Usuarios y roles → Nuevo usuario |
| Bitácora (RF-15) | `admin.demo` | Bitácora → filtrar por acción |
| Bitácora inalterable | SQL Developer | `UPDATE bitacora SET detalle = 'x';` debe fallar con ORA-20001 |
| Acceso por rol | cualquiera | Escribir a mano otra dirección, por ejemplo `/admin/usuarios` |
| Bloqueo de cuenta | cualquiera | Tres contraseñas incorrectas seguidas; el Administrador desbloquea |

> Nota: los lotes despachados (`L-2026-0101`, `0102` y `0105`) y el inmovilizado (`0106`) no aceptan órdenes nuevas. Usar otro lote.
>
> Con los datos de ejemplo (sección 8.1) se puede probar con más información: por ejemplo, asignar una clave a `jramos` y ver sus órdenes, o despachar `L-2026-0103` con `despacho.demo`.

### Pruebas automáticas

Ejecutar `mvnw.cmd test` en la carpeta del proyecto (necesita las variables de entorno de Oracle). Son **41 pruebas** en `src/test/java`. Cada prueba trabaja dentro de una transacción que **se deshace al terminar**, así que no deja datos en Oracle.

| Clase de prueba | Qué comprueba |
|---|---|
| `SeguridadTest` | Que cada rol solo entre a su módulo y que la recuperación de contraseña sea pública. |
| `PackingServiceTest` | Órdenes, stock, cajas y completar orden. |
| `CertificacionServiceTest` | Certificado, inmovilización y respuestas de SENASA. |
| `DespachoServiceTest` | Despacho completo, certificado expirado, sin respuesta, selección vacía, frío y precinto fuera de rango. |
| `RecuperacionServiceTest` | Correo no registrado, enlace de un solo uso, enlace nuevo que anula el anterior y vencimiento a los 30 minutos. |
| `CargaDatosEjemploTest` | Que la carga de datos de ejemplo cree todo con los estados correctos y no duplique nada (se omite si los datos ya están en Oracle). |
| `CodigoLoteAutomaticoTest` | Que un lote registrado sin código reciba uno automático (`L-año-número`) y que el siguiente lote reciba el número que sigue. |
| `service/CorrelativoTest` | Que el siguiente código sea el más alto + 1, aunque falten números porque se borraron registros (no usa Oracle). |
| `TrazabilidadApplicationTests` | Que la aplicación arranque. |

---

## 12. Seguridad y demostración por internet (Cloudflare Tunnel)

### 12.1 Medidas de seguridad

| Medida | Cómo se cumple | Dónde se ve |
|---|---|---|
| Contraseñas cifradas | Se guarda solo el hash BCrypt, nunca la clave | `UsuarioService.crearUsuario`, `SeguridadConfig.passwordEncoder` |
| Claves de Oracle fuera del código | Se leen de `VIRUTRACE_DB_USER` y `VIRUTRACE_DB_PASSWORD` | `application.properties` |
| Sin claves por defecto | Los usuarios demo solo se crean con la variable `VIRUTRACE_DEMO_CLAVE` | `CargaDatosIniciales` |
| Política de contraseñas | Mínimo 8 caracteres, una mayúscula, un número y un carácter especial (CU-02) | `UsuarioService.validarPolitica` |
| Bloqueo por intentos | 3 intentos fallidos bloquean la cuenta 15 minutos (CU-01) | `ManejadorLoginFallido` |
| Permisos en el servidor | Cada dirección exige su rol; si no, error 403 | `SeguridadConfig`, `SeguridadTest` |
| Protección de formularios | Cada formulario lleva un código CSRF que Spring agrega solo | todas las plantillas |
| Enlace de recuperación seguro | Se guarda solo su resumen SHA-256; sirve una vez y vence en 30 minutos | `RecuperacionService`, `TokenRecuperacion` |
| Solo acceso por el túnel | La aplicación escucha únicamente en `127.0.0.1`: nadie de la Wi-Fi entra directo | `server.address` |
| HTTPS | Cloudflare da HTTPS; la cookie de sesión sale marcada `Secure` | `server.forward-headers-strategy` |
| IP real en la bitácora | Se toma la IP del visitante de `X-Forwarded-For`, solo si viene del propio equipo | `server.forward-headers-strategy` |
| Sin errores técnicos | Las páginas de error no muestran detalles internos | `server.error.*`, `templates/error.html` |
| Oracle no expuesto | El túnel solo publica el puerto 8080; el 1521 no está abierto en el firewall | revisión del 17/11/2026 |
| Datos ficticios | Todo es de prueba; SENASA es un simulador | `CargaDatosEjemplo` |

Verificación del 17/11/2026 (simulando a Cloudflare): la aplicación escucha solo en `127.0.0.1`; sin sesión lleva al login por HTTPS; la cookie sale `Secure` y `HttpOnly`; se envían `X-Frame-Options: DENY` y `X-Content-Type-Options: nosniff`; la página 404 no muestra detalles; desde la Wi-Fi no hay conexión. No se probó con el túnel real ni el registro de la IP real.

### 12.2 Antes de publicar (una sola vez)

1. Entrar como `admin.demo` → «Usuarios y roles».
2. Poner a `admin.demo` una contraseña nueva, larga y que no se use en otro lado («Editar» → «Restablecer contraseña»). No compartirla.
3. Cambiar también las contraseñas de `supervisor.demo`, `calidad.demo` y `despacho.demo`. Desactivar las cuentas que no se vayan a mostrar.

### 12.3 Publicar

1. Instalar `cloudflared` (una sola vez): `winget install --id Cloudflare.cloudflared`
2. Ejecutar ViruTrace en NetBeans y esperar `Started TrazabilidadApplication`.
3. En otra terminal: `cloudflared tunnel --url http://127.0.0.1:8080`
4. Copiar la dirección `https://….trycloudflare.com` que aparece y compartirla.
5. Para terminar: `Ctrl + C` en la terminal del túnel. La dirección deja de funcionar.

Límites: la dirección cambia cada vez; la laptop debe estar encendida y con NetBeans corriendo. Los túneles rápidos son para pruebas y no garantizan disponibilidad.

---

## 13. Preguntas que podría hacer el docente

**¿Por qué usaron capas?**
Para separar responsabilidades. El Controller solo recibe y responde; el Service tiene las reglas; el Repository habla con Oracle. Si cambia una regla, se toca un solo lugar, y se puede probar el Service sin abrir pantallas.

**¿Dónde están las reglas de negocio?**
En la carpeta `service`. Por ejemplo, la validación del stock está en `PackingService.generarOrden` y la del frío en `ProtocoloFrioService.registrarParametros`.

**¿Cómo se guarda un dato en Oracle si no escribieron SQL?**
Con Spring Data JPA. Cada clase de `model` tiene `@Entity` y representa una tabla. El repositorio hereda métodos como `save()` o `findById()`, y Hibernate escribe el SQL. Para consultas especiales basta el nombre del método, por ejemplo `findByCodigoTrazabilidad`.

**¿Qué es una transacción y dónde la usan?**
Es un grupo de operaciones que se hace «todo o nada». Al completar una orden, cambiar su estado y descontar el stock van juntos: si uno falla, se deshacen los dos. Se marca con `@Transactional`.

**¿Por qué la consulta a SENASA va fuera de la transacción?**
Porque SENASA es un servicio externo que puede tardar. Si la transacción esperara, Oracle quedaría ocupado. Primero se pregunta a SENASA y después se guarda todo junto (`TransactionTemplate`).

**¿Cómo protegen las contraseñas?**
Con BCrypt: se guarda un resumen cifrado que no se puede revertir. Al iniciar sesión, Spring cifra lo que escribe el usuario y compara los resúmenes.

**¿Cómo funciona «olvidé mi contraseña»?**
Se genera un enlace con un código al azar. En Oracle solo se guarda el resumen SHA-256 de ese código, no el código. El enlace vence en 30 minutos, sirve una sola vez y, si se pide otro, el anterior se anula. El correo es simulado: se ve en la consola.

**¿Cómo saben que un usuario no entra a otro módulo?**
`SeguridadConfig` exige un rol para cada grupo de direcciones (`/packing/**`, `/calidad/**`…). Lo revisa el servidor, no solo el menú. `SeguridadTest` lo comprueba automáticamente.

**¿Cómo garantizan que la bitácora no se altere?**
Con un disparador en Oracle que rechaza cualquier `UPDATE` o `DELETE` sobre `BITACORA` (RN06). Además, cada registro se guarda en su propia transacción (`REQUIRES_NEW`), para que quede aunque la operación principal falle.

**¿SENASA es real?**
No. Es un simulador (`SenasaClientSimulado`) que responde según listas en `application.properties`. Se programó contra una interfaz (`SenasaClient`), así que cambiarlo por un cliente real no obliga a tocar los servicios.

**¿Cómo se genera el QR?**
Con la librería ZXing, en `CodigoQrService`. El QR guarda el código único de la caja; ese código es el que se escribe en la consulta de trazabilidad.

**¿Cómo prueban que todo funciona?**
Con 41 pruebas automáticas (JUnit con `@SpringBootTest`). Cada prueba trabaja con Oracle real, pero deshace sus cambios al terminar. SENASA, la bitácora y el correo se reemplazan por «dobles» (`@MockitoBean`) para controlar sus respuestas.

---

## 14. Glosario

| Palabra | Significado simple |
|---|---|
| **Trazabilidad** | Poder seguir el camino de un producto desde el origen hasta el destino. |
| **Lote de cosecha** | Un grupo de fruta que llegó junta del mismo fundo y parcela. |
| **Packing** | La planta donde se empaca la fruta en cajas. |
| **Reefer** | Contenedor refrigerado para el barco. |
| **Precinto** | El sello que cierra el contenedor; si se rompe, se nota. |
| **Manifiesto de Carga** | El documento que dice qué lleva cada contenedor. |
| **SENASA** | La autoridad sanitaria del Perú que certifica que la fruta está sana. |
| **Inmovilizar** | Bloquear un lote para que no siga avanzando porque SENASA no lo aprobó. |
| **Entidad** | Una clase Java que representa una tabla de Oracle. |
| **Controller / Service / Repository** | Mesero / cocinero / ayudante del almacén (ver sección 3.2). |
| **DTO** | Un objeto que solo lleva datos a la pantalla. |
| **Hash (BCrypt, SHA-256)** | Un resumen cifrado que no se puede revertir. Sirve para guardar claves sin guardarlas. |
| **Transacción** | Operaciones que se hacen «todo o nada». |
| **Disparador (trigger)** | Código dentro de Oracle que se ejecuta solo ante un cambio en una tabla. |
| **CSRF** | Un código oculto en cada formulario para que otra página no pueda enviar datos haciéndose pasar por el usuario. |
| **403** | Respuesta del servidor que significa «no tienes permiso». |
| **Variable de entorno** | Un valor guardado en Windows (fuera del proyecto) que la aplicación lee al arrancar. |

---

## 15. Dónde está cada cosa

- **Configuración:** `pom.xml` (librerías) y `src/main/resources/application.properties` (conexión, simulador de SENASA, seguridad).
- **Java** (`src/main/java/com/viru/trazabilidad`): 9 controladores, 14 servicios (más la clase de apoyo `Correlativo`), 12 repositorios, 12 entidades, 6 enumeraciones, 7 DTO, 5 clases de `senasa`, 9 de `config` y 2 de `exception`. Todas comentadas en español.
- **Pantallas** (`src/main/resources/templates`): `layout.html` (el marco común), `login.html`, `recuperar.html`, `nueva-contrasena.html`, `error.html`, `acceso-denegado.html`, `fragments/comunes.html` y las carpetas `panel` (4), `packing` (7), `calidad` (4), `certificados` (2), `despacho` (4), `admin` (9).
- **Estilos:** `src/main/resources/static/css/virutrace.css`.
- **Pruebas** (`src/test/java`): `SeguridadTest`, `PackingServiceTest`, `CertificacionServiceTest`, `DespachoServiceTest`, `RecuperacionServiceTest`, `CargaDatosEjemploTest`, `CodigoLoteAutomaticoTest`, `service/CorrelativoTest`, `TrazabilidadApplicationTests` y `DatosDePrueba` (ayuda a crear datos para las pruebas).
- **Relación con los diagramas:** `CORRESPONDENCIA_COLABORACION.md` explica qué método del código corresponde a cada mensaje de los diagramas.

---

## 16. Próximos pasos

1. Revisar las pantallas en una tableta o ventana angosta (diseño adaptable, RNF-03).
2. Completar las secciones vacías del informe con lo implementado.
3. Antes de una demostración por internet, cambiar las contraseñas de los usuarios demo (sección 12.2).
