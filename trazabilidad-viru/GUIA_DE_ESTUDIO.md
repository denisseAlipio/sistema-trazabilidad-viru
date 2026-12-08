# ViruTrace — Guía de estudio

Una ficha por cada diagrama de secuencia. Cada ficha dice:
**qué hace**, **cómo mostrarlo** en el sistema y **dónde está cada paso** en el código.

## Antes de empezar: 3 ideas clave

**1. Todo el sistema sigue el mismo camino:**

```
Pantalla (HTML)  →  Controller  →  Service  →  Repository  →  Tabla en Oracle
```

**2. Los objetos del diagrama son:**

- `i_...` = **pantalla** (archivo `.html`)
- `c_...` = **lógica** (un método de un `Service`)
- `e_...` = **dato** (una tabla de Oracle)

**3. Cada paso del diagrama está marcado en el código con su número:**

```java
// [SECUENCIA CU-05 · 3.4] guardar(orden) → INSERT en ORDEN_PACKING
```

Para encontrar todos los pasos de un diagrama: en NetBeans, `Ctrl + Shift + F` → escribir `SECUENCIA CU-05` → **Find**.
Cada paso aparece **una sola vez**. Los 13 diagramas tienen todos sus pasos marcados.

## Orden recomendado para la demostración

Los casos de uso se encadenan. Si se muestran en este orden, cada uno deja listo el dato del siguiente:

```
CU-01 entrar  →  CU-05 crear orden  →  CU-03/04 registrar caja  →  CU-06/07 completar orden
      →  CU-08 consultar la caja  →  CU-09/10 certificar el lote  →  CU-11 lote No Conforme
      →  CU-13/12 despachar en contenedor Reefer
```

> **Importante:** cada ensayo "gasta" datos (un lote certificado ya no vuelve a la lista de pendientes; un lote despachado ya no se puede despachar). Para ensayar, creen órdenes nuevas con los lotes que tienen stock libre: `L-2026-0107`, `L-2026-0108`, `L-2026-0111`, `L-2026-0112`.

**El paso de la bitácora:** casi todos los diagramas terminan con `registrar(evento)` → `insertar(evento)`. El primero está en cada `Service`; el segundo **siempre** está en `BitacoraService.guardar()`, en la línea `bitacoraRepository.save(registro)`.

---

## CU-01 Iniciar Sesión

**Qué hace:** el usuario escribe su usuario y contraseña; si son correctos, entra al panel de su rol.

### Cómo mostrarlo

1. En la pantalla de login, entrar con `supervisor.demo` → se abre el **Panel del Supervisor**.
2. Cerrar sesión y entrar con `calidad.demo` → se abre **otro** panel (cada rol ve el suyo).

**Para mostrar el error:** escribir una contraseña incorrecta → sale el mensaje de error. Al **3.er intento** la cuenta se bloquea 15 minutos.
⚠️ Muestren el bloqueo con una cuenta que **no** vayan a usar, por ejemplo `jramos`.

### Dónde está cada paso

**Parte 1 – Entrar al sistema**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 1.0 | El usuario pulsa «Iniciar Sesión» | `login.html` |
| 1.1 | Spring Security pide validar al usuario | `DetallesUsuarioService.loadUserByUsername()` |
| 1.2 | Se busca en la tabla `USUARIO` | `DetallesUsuarioService.loadUserByUsername()` |
| 1.3 | Si la cuenta está bloqueada, no entra | `DetallesUsuarioService.loadUserByUsername()` |
| 1.4 | Si la clave es incorrecta, se suma un intento | `ManejadorLoginFallido.onAuthenticationFailure()` |
| 1.5 | Se avisa a la bitácora | `ManejadorLoginExitoso.onAuthenticationSuccess()` |
| 1.6 | Se guarda en `BITACORA` | `BitacoraService.guardar()` |
| 1.7 | Se envía al usuario a `/panel` | `ManejadorLoginExitoso.onAuthenticationSuccess()` |
| 1.8 | Se lee el rol del usuario | `PanelController.mostrarPanel()` |
| 1.9 | Se muestra el panel de su rol | `PanelController.mostrarPanel()` |

**Parte 2 – ¿Olvidó su contraseña?**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 2.0 | El usuario pulsa «¿Olvidó su contraseña?» | `login.html` |
| 2.1 | Se abre la pantalla de recuperación (sigue en CU-02) | `RecuperacionController.abrir()` |

### Para explicarlo en voz alta

> «El usuario escribe sus datos y pulsa *Iniciar Sesión*. Spring Security llama a `DetallesUsuarioService`, que busca al usuario en la tabla `USUARIO` y revisa si está bloqueado. Si la clave es incorrecta, `ManejadorLoginFallido` suma un intento; al tercero, bloquea la cuenta. Si es correcta, `ManejadorLoginExitoso` lo registra en la bitácora y lo envía al panel, donde `PanelController` muestra la pantalla de su rol.»

### Si el docente pregunta

- **¿Dónde se compara la contraseña?**
  La compara Spring Security de forma automática con **BCrypt**. Nosotros le damos el *hash* guardado (`loadUserByUsername`); la contraseña real nunca se guarda ni se muestra.
- **¿Por qué no hay un `LoginController`?**
  Porque Spring Security ya atiende el formulario de login (se configura en `SeguridadConfig`). Nosotros solo ponemos las piezas: buscar al usuario y qué hacer si acierta o falla.

---

## CU-02 Recuperar Contraseña

**Qué hace:** el usuario pide un enlace a su correo, lo abre y escribe una nueva contraseña.

### Cómo mostrarlo

⚠️ Usen una cuenta que **no** vayan a necesitar, por ejemplo `jramos@virutrace.test`, para no cambiar la clave de las cuentas demo.

1. En el login pulsar **¿Olvidó su contraseña?** → escribir el correo → **Enviar** → sale el aviso de que se envió el enlace.
2. El correo es **simulado**: en NetBeans, ventana **Output**, aparece el bloque `CORREO SIMULADO` con el enlace. Copiarlo en el navegador.
3. Escribir la nueva contraseña dos veces → **Guardar contraseña** → vuelve al login con «contraseña actualizada».

**Para mostrar el error:** poner una contraseña débil (por ejemplo `hola`) → sale la política: mínimo 8 caracteres, con mayúscula, número y símbolo.

### Dónde está cada paso

**Parte 1 – Abrir la pantalla**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 1.0 | El usuario pulsa «¿Olvidó su contraseña?» | `login.html` |
| 1.1 | Se abre la pantalla que pide el correo | `RecuperacionController.abrir()` |

**Parte 2 – Pedir el enlace**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 2.0 | El usuario pulsa «Enviar» | `recuperar.html` |
| 2.1 | El correo debe ser de una cuenta activa | `RecuperacionService.validarCorreo()` |
| 2.2 | Se busca en la tabla `USUARIO` | `RecuperacionService.validarCorreo()` |
| 2.3 | Se crea el enlace secreto (token) | `RecuperacionService.validarCorreo()` |
| 2.4 | Se guarda en `TOKEN_RECUPERACION` (vence en 30 min) | `RecuperacionService.generarToken()` |
| 2.5 | Se "envía" el correo (se ve en la consola) | `RecuperacionService.generarToken()` |
| 2.6 | Se muestra el aviso | `recuperar.html` |

**Parte 3 – Abrir el enlace**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 3.0 | El usuario abre el enlace | `RecuperacionController.abrirEnlace()` |
| 3.1 | El enlace debe existir, no estar usado ni vencido | `RecuperacionService.validarToken()` |
| 3.2 | Se busca en `TOKEN_RECUPERACION` | `RecuperacionService.validarToken()` |
| 3.3 | Se muestra el formulario de nueva clave | `RecuperacionController.abrirEnlace()` |

**Parte 4 – Guardar la nueva contraseña**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 4.0 | El usuario pulsa «Guardar contraseña» | `nueva-contrasena.html` |
| 4.1 | Se revisa la política de contraseñas | `RecuperacionService.actualizarContrasena()` |
| 4.2 | Empieza el cambio de contraseña | `RecuperacionService.actualizarContrasena()` |
| 4.3 | Se guarda el *hash* BCrypt en `USUARIO` | `RecuperacionService.actualizarContrasena()` |
| 4.4 | El enlace queda usado (no sirve otra vez) | `RecuperacionService.actualizarContrasena()` |
| 4.5 | Se avisa a la bitácora | `RecuperacionService.actualizarContrasena()` |
| 4.6 | Se guarda en `BITACORA` | `BitacoraService.guardar()` |
| 4.7 | Vuelve al login con el mensaje | `RecuperacionController.guardar()` |

### Para explicarlo en voz alta

> «El usuario escribe su correo. `RecuperacionService` comprueba que sea de una cuenta activa, crea un enlace secreto que vence en 30 minutos y lo guarda en `TOKEN_RECUPERACION`. El correo es simulado: el enlace sale en la consola. Al abrirlo, se revisa que el enlace siga válido. Al guardar, se revisa la política, se guarda solo el *hash* de la clave y el enlace queda inutilizado.»

### Si el docente pregunta

- **¿Por qué el correo es simulado?**
  Es un prototipo académico: no tenemos servidor de correo. La clase `EnvioCorreoSimulado` imprime el mensaje en la consola.
- **¿Por qué el enlace vence y se invalida?**
  Por seguridad: si alguien lo encuentra después, ya no sirve.

---

## CU-03 Registrar Cajas / Pallets

**Qué hace:** el supervisor registra cada caja empacada dentro de una orden activa.

### Cómo mostrarlo (usuario `supervisor.demo`)

1. Pulsar **Registrar cajas** → salen las órdenes activas (Pendiente o En Proceso).
2. En la orden creada en CU-05 pulsar **Registrar caja en esta orden** → sale el saldo que falta empacar.
3. Elegir tipo, peso (por ejemplo `10` kg), empaque y presentación → **Registrar Caja** → se abre la etiqueta con su QR.
4. Volver a la lista: la orden pasó de **Pendiente** a **En Proceso**.

**Para mostrar el error:** escribir un peso mayor que el saldo → sale el mensaje y no se guarda la caja.

### Dónde está cada paso

**Parte 1 – Ver las órdenes activas**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 1.0 | El supervisor pulsa «Registrar cajas» | `panel/supervisor.html` |
| 1.1 | Se abre la pantalla | `CajaController.ordenesActivas()` |
| 1.2 | Se piden las órdenes activas, sin las bloqueadas | `PackingService.listarOrdenesActivas()` |
| 1.3 | Se leen de `ORDEN_PACKING` | `PackingService.listarOrdenesActivas()` |
| 1.4 | Se muestra una tarjeta por orden | `packing/cajas.html` |

**Parte 2 – Elegir la orden**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 2.0 | El supervisor elige una orden | `packing/cajas.html` |
| 2.1 | Saldo = cantidad de la orden − peso ya empacado | `PackingService.resumir()` |
| 2.2 | Se leen los kilos pedidos | `PackingService.resumir()` |
| 2.3 | Se suma el peso de sus cajas | `PackingService.resumir()` |
| 2.4 | Se muestran los datos del lote | `packing/caja-nueva.html` |
| 2.5 | Se muestra el saldo | `packing/caja-nueva.html` |

**Parte 3 – Llenar los datos**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 3.0 | El supervisor llena los datos de la caja | `packing/caja-nueva.html` |
| 3.1 | El navegador revisa que no falte nada | `packing/caja-nueva.html` (script) |
| 3.2 | El peso debe ser > 0 y no pasar el saldo | `PackingService.validarPeso()` |
| 3.3 | Se lee el saldo de la orden | `PackingService.getSaldo()` |
| 3.4 | El botón se activa solo si todo está completo | `packing/caja-nueva.html` (script) |

**Parte 4 – Registrar la caja**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 4.0 | El supervisor pulsa «Registrar Caja» | `packing/caja-nueva.html` |
| 4.1 | Empieza el registro | `PackingService.registrarCaja()` |
| 4.2 | Se pide un código único (CU-04) | `PackingService.registrarCaja()` |
| 4.3 | Se guarda en `CAJA` | `PackingService.registrarCaja()` |
| 4.4 | Si es la primera caja… | `PackingService.registrarCaja()` |
| 4.5 | …la orden pasa a En Proceso | `PackingService.registrarCaja()` |
| 4.6 | Se avisa a la bitácora | `PackingService.registrarCaja()` |
| 4.7 | Se guarda en `BITACORA` | `BitacoraService.guardar()` |
| 4.8 | Se abre la etiqueta de la caja | `CajaController.registrarCaja()` |

### Para explicarlo en voz alta

> «El supervisor elige una orden activa. `PackingService` calcula el saldo: lo pedido menos lo ya empacado. Al registrar la caja, se valida que el peso no pase ese saldo, se le asigna un código único, se guarda en la tabla `CAJA` y, si es la primera, la orden pasa a *En Proceso*. Todo queda en la bitácora.»

### Si el docente pregunta

- **En el diagrama, 3.2 y 3.3 son de la pantalla. ¿Por qué están en el `Service`?**
  El navegador solo revisa que no falten datos (3.1 y 3.4). El peso se valida en el servidor, porque lo que pasa en el navegador se puede manipular.
- **¿Qué es el saldo?**
  Los kilos que faltan empacar: cantidad de la orden menos el peso de sus cajas.

---

## CU-04 Asignar Código QR / Barras

**Qué hace:** a cada caja nueva se le da un código único y se dibuja su QR y su código de barras.

### Cómo mostrarlo (usuario `supervisor.demo`)

Es el mismo recorrido de CU-03: al pulsar **Registrar Caja**, se abre la **etiqueta** con el código (`CJ-…`), el QR y el código de barras. Se puede imprimir.

### Dónde está cada paso

| Paso | Qué pasa | Dónde |
|---|---|---|
| 1.0 | El supervisor pulsa «Registrar cajas» | `panel/supervisor.html` |
| 1.1 | Se abre la pantalla | `CajaController.ordenesActivas()` |
| 2.0 | El supervisor pulsa «Registrar Caja» | `packing/caja-nueva.html` |
| 2.1 | Empieza el registro de la caja | `PackingService.registrarCaja()` |
| 2.2 | Se pide un código único | `PackingService.registrarCaja()` |
| 2.3 | La orden debe tener lote y estar activa | `PackingService.asignarCodigoQR()` |
| 2.4 | Se lee el estado de la orden | `PackingService.asignarCodigoQR()` |
| 2.5 | Se lee el lote de la orden | `PackingService.asignarCodigoQR()` |
| 2.6 | Se genera un código al azar (`CJ-7KQ2M9XA`) | `PackingService.asignarCodigoQR()` |
| 2.7 | Se verifica que ninguna caja lo tenga | `PackingService.asignarCodigoQR()` |
| 2.8 | Se busca en la tabla `CAJA` | `PackingService.esUnico()` |
| 2.9 | Se dibuja el QR (y el código de barras) | `CajaController.imagenQr()` |
| 2.10 | Se avisa a la bitácora | `PackingService.registrarCaja()` |
| 2.11 | Se guarda en `BITACORA` | `BitacoraService.guardar()` |
| 2.12 | Se muestra la etiqueta | `CajaController.etiqueta()` |

### Para explicarlo en voz alta

> «Cuando se registra una caja, `PackingService` revisa que la orden esté activa y tenga lote, genera un código al azar y comprueba en la tabla `CAJA` que nadie más lo tenga. Con ese código, `CajaController` dibuja el QR y el código de barras, y se muestra la etiqueta.»

### Si el docente pregunta

- **¿Cómo se asegura que el código no se repita?**
  Se genera al azar y se busca en `CAJA` (2.7 y 2.8). Si ya existe, se genera otro, con un número máximo de intentos.
- **¿Dónde se guarda la imagen del QR?**
  No se guarda: se dibuja cada vez que se abre la etiqueta, a partir del código.

---

## CU-05 Generar Orden de Packing

**Qué hace:** el supervisor elige un lote con stock y crea una orden para empacarlo. La orden queda **Pendiente**.

### Cómo mostrarlo (usuario `supervisor.demo`)

1. Pulsar **Nueva Orden** → sale la lista de lotes.
2. En `L-2026-0108` pulsar **Seleccionar** → sale su stock disponible.
3. Escribir `200` kg y una presentación → **Generar Orden** → la orden aparece como Pendiente.

**Para mostrar el error:** con `L-2026-0112` pedir `900` kg → sale «supera el stock disponible» y no se guarda nada.

### Dónde está cada paso

**Parte 1 – Ver los lotes**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 1.0 | El supervisor pulsa «Nueva Orden» | `panel/supervisor.html` |
| 1.1 | Se abre la pantalla | `OrdenController.nueva()` |
| 1.2 | Se piden los lotes con stock | `PackingService.listarLotesDisponibles()` |
| 1.3 | Se leen de la tabla `LOTE_COSECHA` | `LoteService.consultarCatalogo()` |
| 1.4 | Se muestran en una tabla | `packing/orden-nueva.html` |

**Parte 2 – Elegir un lote**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 2.0 | El supervisor pulsa «Seleccionar» | `packing/orden-nueva.html` |
| 2.1 | Se calcula el disponible: stock − comprometido | `LoteService.resumir()` |
| 2.2 | Se lee el stock del lote | `LoteService.resumir()` |
| 2.3 | Se suman los kilos de órdenes Pendiente y En Proceso | `LoteService.resumir()` |
| 2.4 | Se muestra el disponible | `packing/orden-nueva.html` |

**Parte 3 – Generar la orden**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 3.0 | El supervisor pulsa «Generar Orden» | `packing/orden-nueva.html` |
| 3.1 | Se valida la cantidad | `PackingService.generarOrden()` |
| 3.2 | Se vuelve a calcular el stock | `PackingService.generarOrden()` |
| 3.3 | Se arma la orden (Pendiente) | `PackingService.generarOrden()` |
| 3.4 | Se guarda en `ORDEN_PACKING` | `PackingService.generarOrden()` |
| 3.5 | Se avisa a la bitácora | `PackingService.generarOrden()` |
| 3.6 | Se guarda en `BITACORA` | `BitacoraService.guardar()` |
| 3.7 | Se muestra la orden creada | `OrdenController.generar()` |

### Para explicarlo en voz alta

> «El supervisor pulsa *Nueva Orden*. `OrdenController` recibe el clic y le pide a `PackingService` los lotes con stock, que se leen de la tabla `LOTE_COSECHA`. Al elegir un lote, se calcula el stock disponible: el stock menos lo ya comprometido en otras órdenes. Al pulsar *Generar Orden*, `PackingService` valida la cantidad, guarda la orden en `ORDEN_PACKING` y registra el evento en `BITACORA`.»

### Si el docente pregunta

- **¿Por qué se calcula el stock dos veces (2.1 y 3.2)?**
  Porque mientras el supervisor llena el formulario, otro supervisor pudo usar ese stock. Se revisa de nuevo justo antes de guardar.
- **¿Qué es el stock comprometido?**
  Los kilos que ya están reservados en órdenes Pendiente o En Proceso del mismo lote.
- **¿Qué pasa si falla la validación?**
  No se guarda nada y se muestra el mensaje en la pantalla. El método tiene `@Transactional`: o se guarda todo, o nada.

---

## CU-06 Completar Orden de Packing

**Qué hace:** el supervisor da por terminada una orden que ya tiene cajas. La orden pasa a **Completado** y se descuenta el stock del lote (CU-07).

### Cómo mostrarlo (usuario `supervisor.demo`)

1. Pulsar **Completar una orden** → sale la lista de órdenes En Proceso.
2. En la orden usada en CU-03 pulsar **Ver** → salen sus cajas, el peso empacado y el saldo.
3. Pulsar **Completar Orden** → sale la ventana «¿Confirma que el empaque está finalizado?» → **Confirmar**.
4. Sale «Orden completada exitosamente. Inventario actualizado».

**Para mostrar el error:** justo después de CU-05 (antes de registrar cajas), abrir la orden nueva con **Ver** → **Completar Orden** → **Confirmar** → sale el mensaje de que necesita al menos una caja, y la orden no cambia.

### Dónde está cada paso

**Parte 1 – Ver las órdenes**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 1.0 | El supervisor pulsa «Completar una orden» | `panel/supervisor.html` |
| 1.1 | Se abre la lista (filtro En Proceso) | `OrdenController.listar()` |
| 1.2 | Se piden las órdenes por estado | `PackingService.listarOrdenes()` |
| 1.3 | Se leen de `ORDEN_PACKING` | `PackingService.listarOrdenes()` |
| 1.4 | Se muestran en una tabla | `packing/ordenes.html` |

**Parte 2 – Ver una orden**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 2.0 | El supervisor pulsa «Ver» | `packing/ordenes.html` |
| 2.1 | Se juntan los datos de la orden | `OrdenController.ver()` |
| 2.2 | Se lee la orden | `OrdenController.ver()` |
| 2.3 | Se leen sus cajas | `OrdenController.ver()` |
| 2.4 | Se muestran los datos del lote | `packing/orden.html` |
| 2.5 | Se muestra el resumen (cajas, peso, saldo) | `packing/orden.html` |

**Parte 3 – Pedir completar**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 3.0 | El supervisor pulsa «Completar Orden» | `packing/orden.html` |
| 3.1 | La orden debe tener al menos una caja | `PackingService.completarOrden()` |
| 3.2 | Se cuentan sus cajas en `CAJA` | `PackingService.completarOrden()` |
| 3.3 | Se pide confirmación | `packing/orden.html` |

**Parte 4 – Confirmar**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 4.0 | El supervisor pulsa «Confirmar» | `packing/orden.html` |
| 4.1 | Empieza a completar la orden | `PackingService.completarOrden()` |
| 4.2 | La orden pasa a Completado | `PackingService.completarOrden()` |
| 4.3 | Se descuenta el inventario (CU-07) | `PackingService.completarOrden()` |
| 4.4 | stock = stock − peso | `PackingService.descontarStock()` |
| 4.5 | Se avisa a la bitácora | `PackingService.completarOrden()` |
| 4.6 | Se guarda en `BITACORA` | `BitacoraService.guardar()` |
| 4.7 | Se muestra el mensaje | `OrdenController.completar()` |

### Para explicarlo en voz alta

> «El supervisor abre una orden y ve sus cajas. Al pulsar *Completar Orden*, `PackingService` revisa que tenga al menos una caja y pide confirmación. Al confirmar, la orden pasa a *Completado* y se llama a CU-07, que descuenta del lote el peso realmente empacado. Todo va en la bitácora.»

### Si el docente pregunta

- **¿En el diagrama 3.1 y 3.2 parecen de la pantalla?**
  La revisión de que haya cajas se hace en el servidor (`completarOrden`), que es el único lugar confiable.
- **¿Qué pasa si falla el descuento del stock?**
  `completarOrden` tiene `@Transactional`: si algo falla, la orden tampoco queda completada.

---

## CU-07 Descontar Inventario

**Qué hace:** al completar una orden, se resta del stock del lote el peso total de sus cajas. Se ejecuta **dentro** de CU-06.

### Cómo mostrarlo (usuario `supervisor.demo`)

1. **Antes:** en **Nueva Orden**, anotar el stock del lote (por ejemplo `L-2026-0108`).
2. Completar su orden como en CU-06.
3. **Después:** volver a **Nueva Orden** → el stock bajó exactamente el peso de las cajas.

### Dónde está cada paso

| Paso | Qué pasa | Dónde |
|---|---|---|
| 1.0 | El supervisor pulsa «Completar una orden» | `panel/supervisor.html` |
| 1.1 | Se abre la lista de órdenes | `OrdenController.listar()` |
| 2.0 | El supervisor pulsa «Confirmar» | `packing/orden.html` |
| 2.1 | Empieza a completar la orden | `PackingService.completarOrden()` |
| 2.2 | Se pide descontar el inventario | `PackingService.completarOrden()` |
| 2.3 | Se calcula el peso total de las cajas | `PackingService.completarOrden()` |
| 2.4 | Se suma el peso en `CAJA` | `PackingService.sumarPeso()` |
| 2.5 | El peso no puede ser mayor que el stock | `PackingService.descontarStock()` |
| 2.6 | Se lee el stock del lote | `PackingService.descontarStock()` |
| 2.7 | Se resta y se guarda el lote | `PackingService.descontarStock()` |
| 2.8 | stock = stock − peso | `PackingService.descontarStock()` |
| 2.9 | Se avisa a la bitácora | `PackingService.descontarStock()` |
| 2.10 | Se guarda en `BITACORA` | `BitacoraService.guardar()` |
| 2.11 | Se muestra el mensaje | `OrdenController.completar()` |

### Para explicarlo en voz alta

> «Cuando se confirma una orden, `PackingService` suma el peso de todas sus cajas, comprueba que no sea mayor que el stock del lote y lo resta. El lote se guarda con su nuevo stock en `LOTE_COSECHA` y el descuento queda en la bitácora.»

### Si el docente pregunta

- **¿Se descuenta lo que se pidió o lo que se empacó?**
  Lo que se empacó: la suma del peso de las cajas (2.3 y 2.4).
- **¿Por qué es un caso de uso aparte si va dentro de CU-06?**
  Porque es una regla propia (el inventario). En el diagrama de casos de uso, CU-06 lo **incluye**.

---

## CU-08 Consultar Historial de Caja

**Qué hace:** el técnico de calidad escribe el código de una caja y ve de qué orden, lote, fundo y supervisor viene.

### Cómo mostrarlo (usuario `calidad.demo`)

1. Pulsar **Consultar historial**.
2. Escribir el código de una caja (por ejemplo el `CJ-…` de la etiqueta de CU-03) → **Consultar**.
3. Sale la ficha: datos de la caja, su orden, su lote (fundo, variedad, productor) y el supervisor.

**Para mostrar el error:** escribir un código que no existe → sale el aviso y no se muestra ninguna ficha.

### Dónde está cada paso

| Paso | Qué pasa | Dónde |
|---|---|---|
| 1.0 | El técnico pulsa «Consultar historial» | `panel/calidad.html` |
| 1.1 | Se abre la pantalla de consulta | `CertificacionController.consultarHistorial()` |
| 2.0 | El técnico escribe el código y pulsa «Consultar» | `calidad/trazabilidad.html` |
| 2.1 | Llega el código escrito | `CertificacionController.consultarHistorial()` |
| 2.2 | Se limpia el código y se busca la caja | `CertificacionService.consultarHistorial()` |
| 2.3 | Se busca en `CAJA` | `CertificacionService.consultarHistorial()` |
| 2.4 | Con la caja se llega a orden, lote y supervisor | `CertificacionService.consultarHistorial()` |
| 2.5 | Datos de la caja | `calidad/trazabilidad.html` |
| 2.6 | Su orden | `calidad/trazabilidad.html` |
| 2.7 | Su lote | `calidad/trazabilidad.html` |
| 2.8 | Su supervisor | `calidad/trazabilidad.html` |
| 2.9 | Se muestra la ficha | `calidad/trazabilidad.html` |

### Para explicarlo en voz alta

> «El técnico escribe el código. `CertificacionService` busca la caja en la tabla `CAJA`. Desde la caja se sigue la cadena: caja → orden → lote → supervisor. La pantalla muestra todo en una sola ficha. Eso es la trazabilidad: desde una caja se llega hasta el campo de origen.»

### Si el docente pregunta

- **¿Por qué 2.5 a 2.8 están en el HTML?**
  Porque JPA ya trae las relaciones: en la pantalla se escribe `caja.orden.lote.fundo` y Thymeleaf va pasando de un objeto al otro.
- **¿Este caso guarda algo?**
  No. Solo consulta; por eso el diagrama no tiene paso de bitácora.

---

## CU-09 Emitir Certificado de Trazabilidad

**Qué hace:** el técnico de calidad elige un lote con órdenes completadas, se consulta a SENASA (CU-10) y, si es Conforme, se emite el certificado.

### Cómo mostrarlo (usuario `calidad.demo`)

1. Pulsar **Emitir Certificado** → salen los lotes pendientes (con órdenes completadas y sin certificado).
2. En el lote de la demo (por ejemplo `L-2026-0108`, después de CU-06) pulsar **Revisar lote** → salen sus cajas y el peso total.
3. Pulsar **Solicitar Validación Fitosanitaria** → SENASA (simulado) responde Conforme → se abre el **certificado emitido**.

### Dónde está cada paso

**Parte 1 – Ver los lotes pendientes**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 1.0 | El técnico pulsa «Emitir Certificado» | `panel/calidad.html` |
| 1.1 | Se abre la pantalla | `CertificacionController.pendientes()` |
| 1.2 | Se piden los lotes pendientes | `CertificacionService.listarLotesPendientes()` |
| 1.3 y 1.4 | Órdenes completadas y sin certificado (una sola consulta) | `CertificacionService.listarLotesPendientes()` |
| 1.5 | Se muestran en una tabla | `calidad/certificacion.html` |

**Parte 2 – Revisar un lote**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 2.0 | El técnico pulsa «Revisar lote» | `calidad/certificacion.html` |
| 2.1 | Se pide el resumen del lote | `CertificacionController.resumen()` |
| 2.2 | Se lee el lote | `CertificacionService.getDatos()` |
| 2.3 | Se buscan sus cajas aún sin certificado | `CertificacionService.resumir()` |
| 2.4 | Se muestra el resumen | `calidad/certificacion-lote.html` |

**Parte 3 – Emitir**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 3.0 | El técnico pulsa «Solicitar Validación Fitosanitaria» | `calidad/certificacion-lote.html` |
| 3.1 | Empieza la emisión | `CertificacionService.emitirCertificado()` |
| 3.2 | Se consulta a SENASA (CU-10) | `CertificacionService.emitirCertificado()` |
| 3.3 | Si el lote estaba inmovilizado… | `CertificacionService.generar()` |
| 3.4 | …vuelve a Habilitado | `CertificacionService.levantarInmovilizacion()` |
| 3.5 | …y sus órdenes se desbloquean | `CertificacionService.levantarInmovilizacion()` |
| 3.6 | Se guarda en `CERTIFICADO_TRAZABILIDAD` | `CertificacionService.generar()` |
| 3.7 | Si es No Conforme, se inmoviliza (CU-11) | `CertificacionService.emitirCertificado()` |
| 3.8 | Se avisa a la bitácora | `CertificacionService.generar()` |
| 3.9 | Se guarda en `BITACORA` | `BitacoraService.guardar()` |
| 3.10 | Se abre el certificado | `CertificacionController.emitir()` |

### Para explicarlo en voz alta

> «El técnico ve los lotes que ya terminaron su empaque y elige uno. Al pedir la validación, `CertificacionService` consulta a SENASA. Si la respuesta es *Conforme*, se guarda el certificado con todas las cajas del lote. Si es *No Conforme*, en lugar del certificado se inmoviliza el lote.»

### Si el docente pregunta

- **¿Por qué la consulta a SENASA está fuera de la transacción?**
  Porque es una llamada externa que puede tardar. Primero se pregunta y, con la respuesta, se guarda todo en una transacción corta.
- **¿Cuándo ocurren 3.3 a 3.5?**
  Solo si el lote estaba inmovilizado y ahora SENASA dice *Conforme*.

---

## CU-10 Validar Estado Sanitario

**Qué hace:** se envían a SENASA los datos del lote y se recibe el dictamen: Conforme, No Conforme o sin respuesta. Se ejecuta **dentro** de CU-09.

### Cómo mostrarlo (usuario `calidad.demo`)

Es el mismo clic de CU-09 (**Solicitar Validación Fitosanitaria**). En el certificado emitido se ven los datos del **Certificado Fitosanitario** que "respondió" SENASA (número y vencimiento).

**Explicar el simulador:** SENASA es **simulado**. En `application.properties`, `senasa.simulado.validacion.no-conforme=L-2026-0106` dice qué lote responde No Conforme; los demás responden Conforme.

### Dónde está cada paso

| Paso | Qué pasa | Dónde |
|---|---|---|
| 1.0 | El técnico pulsa «Emitir Certificado» | `panel/calidad.html` |
| 1.1 | Se abre la pantalla | `CertificacionController.pendientes()` |
| 2.0 | El técnico pulsa «Solicitar Validación Fitosanitaria» | `calidad/certificacion-lote.html` |
| 2.1 | Empieza la emisión | `CertificacionService.emitirCertificado()` |
| 2.2 | Se pide validar el estado sanitario | `CertificacionService.emitirCertificado()` |
| 2.3 | Se leen los datos del lote | `SenasaClientSimulado.construirSolicitud()` |
| 2.4 | Se arma la solicitud | `SenasaClientSimulado.validarEstadoSanitario()` |
| 2.5 | Se pone la API Key (variable de entorno) | `SenasaClientSimulado.construirSolicitud()` |
| 2.6 | Se "envía" a SENASA | `SenasaClientSimulado.validarEstadoSanitario()` |
| 2.7 y 2.8 | SENASA consulta y responde (simulado con listas) | `SenasaClientSimulado.enviar()` |
| 2.9 | Se procesa la respuesta | `SenasaClientSimulado.validarEstadoSanitario()` |
| 2.10 | Se avisa a la bitácora (respuesta y tiempo) | `CertificacionService.emitirCertificado()` |
| 2.11 | Se guarda en `BITACORA` | `BitacoraService.guardar()` |
| 2.12 | Se lee el resultado | `CertificacionService.emitirCertificado()` |
| 2.13 | Se muestra el resultado | `CertificacionController.emitir()` |

### Para explicarlo en voz alta

> «`CertificacionService` le pide al cliente de SENASA que valide el lote. El cliente arma la solicitud con los datos del lote y la API Key, la envía y procesa la respuesta. Como es un prototipo, `SenasaClientSimulado` responde según una lista de `application.properties`. El resultado y el tiempo de respuesta quedan en la bitácora.»

### Si el docente pregunta

- **¿Dónde está la API Key?**
  En la variable de entorno `SENASA_API_KEY`. Nunca está escrita en el código ni se muestra en pantalla.
- **¿Qué pasa si SENASA no responde?**
  No se emite el certificado y se muestra un mensaje. Se puede simular poniendo el lote en `senasa.simulado.validacion.sin-respuesta`.
- **¿Cómo se cambiaría al SENASA real?**
  Con otra clase que implemente la interfaz `SenasaClient`; `CertificacionService` no cambia.

---

## CU-11 Inmovilizar Lote

**Qué hace:** si SENASA responde **No Conforme**, el lote queda **Inmovilizado**, sus órdenes se bloquean y aparece una alerta en los paneles.

### Cómo mostrarlo (usuario `calidad.demo`)

1. Pulsar **Emitir Certificado** → en `L-2026-0106` pulsar **Revisar lote**.
2. Pulsar **Solicitar Validación Fitosanitaria** → SENASA (simulado) responde **No Conforme**.
3. Se abre la pantalla de **lotes inmovilizados** con el aviso. En los paneles aparece la alerta roja «Lotes inmovilizados».
4. (Opcional) Con `supervisor.demo`, en **Registrar cajas**, las órdenes de ese lote ya no aparecen.

### Dónde está cada paso

| Paso | Qué pasa | Dónde |
|---|---|---|
| 1.0 | El técnico pulsa «Emitir Certificado» | `panel/calidad.html` |
| 1.1 | Se abre la pantalla | `CertificacionController.pendientes()` |
| 2.0 | El técnico pulsa «Solicitar Validación Fitosanitaria» | `calidad/certificacion-lote.html` |
| 2.1 | Empieza la emisión | `CertificacionService.emitirCertificado()` |
| 2.2 | SENASA dijo No Conforme: se inmoviliza | `CertificacionService.emitirCertificado()` |
| 2.3 | El lote pasa a Inmovilizado | `CertificacionService.inmovilizar()` |
| 2.4 | Se buscan sus órdenes Pendiente y En Proceso | `CertificacionService.inmovilizar()` |
| 2.5 | Cada orden se bloquea | `CertificacionService.inmovilizar()` |
| 2.6 | Se muestra la alerta en los paneles | `CertificacionService.inmovilizar()` |
| 2.7 | Se avisa a la bitácora | `CertificacionService.inmovilizar()` |
| 2.8 | Se guarda en `BITACORA` | `BitacoraService.guardar()` |
| 2.9 | Se muestra la pantalla de lotes inmovilizados | `CertificacionController.emitir()` |

### Para explicarlo en voz alta

> «Si SENASA responde *No Conforme*, `CertificacionService` no emite el certificado: cambia el lote a *Inmovilizado* en `LOTE_COSECHA`, bloquea sus órdenes en `ORDEN_PACKING` para que no se siga empacando y lo registra en la bitácora. Los paneles muestran la alerta.»

### Si el docente pregunta

- **¿Por qué siempre `L-2026-0106`?**
  Porque así está configurado el simulador en `application.properties`. Es el lote de ejemplo para este caso.
- **¿Qué es «notificarAlerta» (2.6)?**
  Es el aviso rojo de los paneles; no se envía un correo.
- **¿Cómo se vuelve a habilitar un lote?**
  Si en una nueva validación SENASA responde *Conforme* (CU-09, pasos 3.3 a 3.5).

---

## CU-12 Generar Manifiesto de Carga

**Qué hace:** el Jefe de Despacho elige lotes certificados, registra el contenedor Reefer (CU-13) y genera el **Manifiesto de Carga**, que queda bloqueado. Los lotes pasan a **Despachado**.

### Cómo mostrarlo (usuario `despacho.demo`)

1. Pulsar **Nuevo Manifiesto** → salen los lotes certificados disponibles.
2. Marcar `L-2026-0103` (espárrago), escribir un código de contenedor nuevo (por ejemplo `VTCU4810045`) → **Verificar vigencia y registrar parámetros Reefer**.
3. Registrar los parámetros (CU-13): temperatura `1.00`, humedad `96.00`, un precinto nuevo (por ejemplo `ADU-2026-005001`).
4. Pulsar **Generar Manifiesto de Carga** → se abre el manifiesto **bloqueado**, listo para imprimir.

⚠️ Un lote despachado ya no se puede volver a despachar. Si `L-2026-0103` se usó al ensayar, elijan otro lote de la lista (los rangos cambian según el producto: se ven en la pantalla).

**Para mostrar el error:** escribir el contenedor pero no marcar ningún lote y pulsar el botón → «Seleccione al menos un lote…».

### Dónde está cada paso

**Parte 1 – Ver los lotes disponibles**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 1.0 | El Jefe pulsa «Nuevo Manifiesto» | `panel/despacho.html` |
| 1.1 | Se abre Despacho Reefer | `DespachoController.nuevoManifiesto()` |
| 1.2 | Se piden los lotes que se pueden despachar | `DespachoService.listarLotes()` |
| 1.3 | Se leen los certificados | `DespachoService.listarLotes()` |
| 1.4 | Solo lotes Habilitados | `DespachoService.listarLotes()` |
| 1.5 | Se muestran en una tabla | `despacho/reefer.html` |

**Parte 2 – Generar el manifiesto**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 2.0 | El Jefe marca lotes y escribe el contenedor | `despacho/reefer.html` |
| 2.1 | Empieza a generar el manifiesto | `DespachoService.generarManifiesto()` |
| 2.2 | RN-05: el Certificado Fitosanitario debe estar vigente | `DespachoService.generarManifiesto()` |
| 2.3 | Se lee el Certificado Fitosanitario del lote | `DespachoService.verificarVigencia()` |
| 2.4 | Se pregunta a SENASA | `DespachoService.verificarVigencia()` |
| 2.5 y 2.6 | SENASA consulta y responde (simulado) | `SenasaClientSimulado.consultarVigencia()` |
| 2.7 | Se usa el contenedor registrado en CU-13 | `DespachoService.crear()` |
| 2.8 | Se guarda en `MANIFIESTO_CARGA` (código `MC-año-número`) | `DespachoService.crear()` |
| 2.9 | Se cierra el despacho | `DespachoService.crear()` |
| 2.10 | RN-04: el manifiesto se bloquea | `DespachoService.cerrarDespacho()` |
| 2.11 | Los lotes pasan a Despachado | `DespachoService.cerrarDespacho()` |
| 2.12 | Se avisa a la bitácora | `DespachoService.crear()` |
| 2.13 | Se guarda en `BITACORA` | `BitacoraService.guardar()` |
| 2.14 | Se abre el manifiesto | `DespachoController.generarManifiesto()` |

### Para explicarlo en voz alta

> «El Jefe de Despacho ve solo los lotes certificados y habilitados. Elige los que van en el contenedor. `DespachoService` pregunta a SENASA si el Certificado Fitosanitario sigue vigente; si no, no deja continuar. Con los parámetros del contenedor ya registrados, crea el manifiesto con un código correlativo, lo bloquea para que no se modifique y marca los lotes como despachados.»

### Si el docente pregunta

- **¿Por qué la vigencia se revisa dos veces?**
  Una vez antes de pedir los parámetros, para avisar pronto (`DespachoController.abrirParametros()`), y otra al generar, que es el paso 2.2 del diagrama. Así nadie genera un manifiesto con un certificado vencido.
- **¿Qué impide duplicar un manifiesto?**
  RN-04: el manifiesto se bloquea (2.10) y un contenedor solo puede tener un manifiesto.
- **¿Por qué en el código CU-13 ocurre antes del paso 2.7?**
  Porque CU-12 **incluye** a CU-13: en la pantalla primero se registran los parámetros y luego se pulsa *Generar*. En 2.7 se usa ese contenedor ya guardado.

---

## CU-13 Registrar Parámetros Reefer

**Qué hace:** el Jefe de Despacho registra la temperatura, la humedad y el precinto del contenedor. Se validan contra los rangos del producto (protocolo de frío).

### Cómo mostrarlo (usuario `despacho.demo`)

1. Pulsar **Despacho Reefer** → marcar un lote y escribir el contenedor → **Verificar vigencia y registrar parámetros Reefer**.
2. Se ven los **rangos permitidos** del producto (espárrago: 0 a 2 °C y 95 a 100 %).
3. Escribir temperatura `1.00`, humedad `96.00` y un precinto nuevo → **Registrar parámetros** → aparece el botón **Generar Manifiesto de Carga**.

**Para mostrar el error:** escribir temperatura `5` → «fuera del rango permitido». También sin precinto → «es obligatorio».

### Dónde está cada paso

**Parte 1 – Abrir Despacho Reefer**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 1.0 | El Jefe entra a «Despacho Reefer» | `panel/despacho.html` |
| 1.1 | Se abre la pantalla | `DespachoController.nuevoManifiesto()` |

**Parte 2 – Ver los rangos**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 2.0 | El Jefe pulsa el botón de parámetros | `despacho/reefer.html` |
| 2.1 | Se abre la pantalla de parámetros | `DespachoController.abrirParametros()` |
| 2.2 | Se piden los rangos del producto | `ProtocoloFrioService.obtenerRangos()` |
| 2.3 | Se leen de `PROTOCOLO_FRIO` | `ProtocoloFrioService.obtenerRangos()` |
| 2.4 | Se muestran los rangos | `despacho/parametros.html` |

**Parte 3 – Registrar**

| Paso | Qué pasa | Dónde |
|---|---|---|
| 3.0 | El Jefe pulsa «Registrar parámetros» | `despacho/parametros.html` |
| 3.1 | Se valida la humedad | `ProtocoloFrioService.registrarParametros()` |
| 3.2 | Se compara con el rango de humedad | `ProtocoloFrioService.validarHumedad()` |
| 3.3 | Se valida la temperatura | `ProtocoloFrioService.registrarParametros()` |
| 3.4 | Se compara con el rango de temperatura | `ProtocoloFrioService.validarTemperatura()` |
| 3.5 | El precinto es obligatorio y no se repite | `ProtocoloFrioService.registrarParametros()` |
| 3.6 | Se registran los parámetros | `ProtocoloFrioService.registrarParametros()` |
| 3.7 | Se guarda en `CONTENEDOR_REEFER` | `ProtocoloFrioService.registrarParametros()` |
| 3.8 | Se avisa a la bitácora | `ProtocoloFrioService.registrarParametros()` |
| 3.9 | Se guarda en `BITACORA` | `BitacoraService.guardar()` |
| 3.10 | Se habilita «Generar Manifiesto de Carga» | `DespachoController.registrarParametros()` |

### Para explicarlo en voz alta

> «Al abrir los parámetros, `ProtocoloFrioService` trae de `PROTOCOLO_FRIO` los rangos del producto. El Jefe escribe temperatura, humedad y precinto. Se valida cada uno: la humedad y la temperatura deben estar dentro del rango, y el precinto debe existir y no repetirse. Si todo está bien, se guarda el contenedor en `CONTENEDOR_REEFER` y se habilita el botón para generar el manifiesto.»

### Si el docente pregunta

- **¿De dónde salen los rangos?**
  Los configura el Administrador por producto. Son valores **referenciales** del prototipo, no oficiales de Virú.
- **¿Por qué todos los lotes del contenedor deben ser del mismo producto?**
  Porque comparten un solo protocolo de frío (una sola temperatura y humedad).
