# Guion de sustentación: diagramas estructurales de ViruTrace

**Diagramas:** clases · base de datos · componentes · despliegue
**Tiempo sugerido:** unos 2 minutos por diagrama (8 a 9 minutos en total), más las preguntas.

## Cómo usar este guion

- Los textos en recuadro (`>`) son para **decirlos en voz alta**. Puedes leerlos tal cual o con tus palabras.
- **Qué señalar** indica en qué parte del diagrama poner el puntero mientras hablas. Sigue ese orden: el jurado entiende mejor si el puntero acompaña lo que dices.
- **Preguntas probables** trae respuestas cortas para defender cada decisión.
- Los cuatro diagramas cuentan la misma historia vista desde cuatro alturas:
  1. **Clases:** qué *conceptos* maneja el sistema.
  2. **Base de datos:** cómo se *guardan* esos conceptos.
  3. **Componentes:** cómo está *organizado el código*.
  4. **Despliegue:** *dónde se ejecuta* cada parte.

---

## Introducción (30 segundos)

> Ahora vamos a presentar los diagramas estructurales de ViruTrace. Los diagramas de colaboración y de secuencia mostraron *cómo se comporta* el sistema en cada caso de uso. Estos cuatro muestran *cómo está construido*: primero las clases del dominio, luego cómo se guardan en la base de datos Oracle, después cómo se organiza el código en componentes y, al final, en qué equipos se ejecuta.
>
> Todos están hechos sobre la versión final del sistema y son coherentes entre sí: los nombres que van a ver en las clases son los mismos de las tablas, de los servicios y de los mensajes de los diagramas de secuencia.

---

## 1. Diagrama de clases

### Qué señalar, en orden

1. Arriba: **Usuario**, **TokenRecuperacion** y **Bitacora** (seguridad).
2. Al centro: **OrdenPacking**, **Caja**, **CertificadoTrazabilidad**, **ManifiestoCarga** y **ContenedorReefer** (la operación).
3. Abajo: **LoteCosecha**, **Producto**, **ProtocoloFrio** y **CertificadoFitosanitario** (el lote y su catálogo).
4. A la derecha: el paquete **Enumeraciones**.

### Guion

> Este es el diagrama de clases del dominio. Tiene **12 clases y 6 enumeraciones**. Cada clase corresponde a una entidad de los diagramas de colaboración. Por ejemplo, `e_loteCosecha` es la clase `LoteCosecha` y `e_ordenPacking` es la clase `OrdenPacking`.
>
> Lo organizamos en tres filas.
>
> **Arriba está la seguridad.** `Usuario` guarda el rol y el control de intentos fallidos: después de tres intentos el usuario queda bloqueado, y eso lo verifica el método `estaBloqueado()`. `TokenRecuperacion` sirve para recuperar la contraseña (CU-02): es de un solo uso y vence a los 30 minutos. `Bitacora` registra cada operación importante, con usuario, fecha, IP y resultado.
>
> **Al centro está la operación.** Un supervisor genera una `OrdenPacking`. La orden *contiene* cajas: el rombo relleno indica **composición**, porque una caja no existe sin su orden. El técnico de calidad emite el `CertificadoTrazabilidad`, que *ampara* las cajas del lote. El jefe de despacho genera el `ManifiestoCarga`, que viaja en un `ContenedorReefer`.
>
> **Abajo está el centro del sistema: el `LoteCosecha`.** De un lote salen las órdenes de packing, el lote recibe un certificado de trazabilidad y está respaldado por un certificado fitosanitario de SENASA. Cada lote pertenece a un `Producto`, y cada producto define su `ProtocoloFrio`, es decir, los rangos de temperatura y humedad que debe cumplir el contenedor.
>
> Los **métodos** de las clases no son inventados: son los mensajes que reciben las entidades en los diagramas de secuencia. Por ejemplo, `descontarStock()` aparece en CU-07, `inmovilizar()` en CU-11, `levantarInmovilizacion()` en CU-09 y `temperaturaEnRango()` en CU-13.
>
> Finalmente, las **enumeraciones** representan valores fijos: los cuatro roles, los estados del lote (habilitado, inmovilizado o despachado), los estados de la orden y los cinco resultados posibles de la consulta a SENASA.

### Ideas clave para defender

| Si preguntan por… | Responde |
|---|---|
| `-` y `+` | `-` es privado, `+` es público. Los atributos son privados y se cambian solo con métodos: eso es **encapsulamiento**. Por ejemplo, el stock no se modifica directamente, se llama a `descontarStock()`. |
| Rombo relleno (Caja–OrdenPacking) | **Composición:** la caja depende de la orden; no se registra una caja suelta. |
| `1` y `0..*` | **Multiplicidad:** un lote origina cero o muchas órdenes; una orden pertenece a un solo lote. |
| `0..1` entre lote y certificado | Un lote tiene **como máximo un** certificado de trazabilidad. |
| `0..1` a `1..*` (manifiesto–lote) | Un manifiesto despacha uno o más lotes; un lote va en un solo manifiesto (o en ninguno, si aún no se despacha). |
| `0..1` entre usuario y bitácora | Un intento de ingreso con un usuario que no existe también se registra, y ese registro no tiene usuario. |

### Preguntas probables

- **¿Por qué el rol es una enumeración y no una clase o tabla?**
  Porque son cuatro roles fijos definidos en el informe y no se crean nuevos desde el sistema. Con una enumeración el código es más simple y no se puede escribir un rol que no exista.

- **¿Por qué `EstadoLote` tiene DESPACHADO?**
  Porque cuando el lote sale en un manifiesto ya no debe aceptar nuevas órdenes ni cajas. Ese estado lo pone el método `marcarDespachado()` en CU-12.

- **¿Por qué hay dos certificados?**
  Son cosas distintas. El **fitosanitario** lo emite SENASA (externo) y el sistema solo consulta su vigencia. El de **trazabilidad** lo emite nuestro sistema cuando el lote está conforme.

- **¿Qué es `ProtocoloFrio.referencial`?**
  Los rangos de temperatura y humedad no están en la documentación de la empresa. Usamos valores de referencia, marcados como "referencial", que el administrador puede editar. Así no inventamos un requisito.

---

## 2. Modelo de base de datos

### Qué señalar, en orden

1. La **leyenda** (colores y símbolos).
2. Las tablas de **seguridad** (gris): `USUARIO`, `TOKEN_RECUPERACION`, `BITACORA`.
3. Las tablas de **trazabilidad y calidad** (verde): `LOTE_COSECHA`, `ORDEN_PACKING`, `CAJA` y los dos certificados.
4. Las tablas de **despacho Reefer** (azul): `MANIFIESTO_CARGA`, `CONTENEDOR_REEFER`.
5. El **catálogo** (amarillo): `PRODUCTO`, `PROTOCOLO_FRIO`.
6. Una relación de ejemplo con **pata de gallo**, por ejemplo `LOTE_COSECHA` → `ORDEN_PACKING`.

### Guion

> Este es el modelo físico de la base de datos en **Oracle Database 21c XE**, en la base `XEPDB1`. Tiene **12 tablas**, una por cada clase del diagrama anterior, y los colores agrupan las tablas por módulo, como indica la leyenda.
>
> Cada tabla tiene una **clave primaria** numérica que Oracle genera automáticamente (`NUMBER(19)` de tipo *identity*). Las relaciones se hacen con **claves foráneas**. Por ejemplo, `ORDEN_PACKING` guarda `id_lote` para saber de qué lote sale.
>
> Las relaciones usan la notación **pata de gallo**. La raya simple significa "uno" y la pata de gallo significa "muchos". Así, un lote tiene muchas órdenes y una orden tiene muchas cajas.
>
> Algunas reglas del negocio las asegura **la propia base de datos**, no solo el código:
> - `CERTIFICADO_TRAZABILIDAD.id_lote` es **único**: un lote no puede tener dos certificados.
> - `CAJA.codigo_trazabilidad` es **único**: no hay dos cajas con el mismo código QR.
> - El **precinto** del contenedor y el **código del manifiesto** también son únicos.
>
> En seguridad, la base **nunca guarda contraseñas ni enlaces de recuperación en texto plano**: `password_hash` guarda la contraseña cifrada con BCrypt y `token_hash` guarda solo el resumen del enlace.
>
> Por último, la tabla `BITACORA` está protegida por el disparador `TRG_BITACORA_INALTERABLE`. Solo permite insertar registros y rechaza cualquier `UPDATE` o `DELETE`. Así cumplimos la regla de negocio **RN-06**: la bitácora no se puede alterar, ni siquiera desde fuera del sistema.

### Ideas clave para defender

| Si preguntan por… | Responde |
|---|---|
| `NUMBER(1)` | Oracle 21c no tiene tipo booleano en tablas; usamos 1 = verdadero y 0 = falso (por ejemplo `activo`, `bloqueada`, `usado`). |
| `VARCHAR2` en `rol` y `estado` | Guardan el nombre de la enumeración (`HABILITADO`, `COMPLETADO`, …). Así el dato se lee directamente en la tabla. |
| `NUMBER(10,2)` | Pesos en kilogramos con dos decimales. |
| Campos sin `*` | Son opcionales (pueden ser nulos). Por ejemplo, `motivo_inmovilizacion` solo tiene valor si el lote fue inmovilizado. |
| Clase y tabla | Spring Data JPA (Hibernate) relaciona cada clase con su tabla: `LoteCosecha` ↔ `LOTE_COSECHA`. |

### Preguntas probables

- **¿Por qué `id_manifiesto` está en `LOTE_COSECHA` y no hay una tabla intermedia?**
  Porque un lote se despacha completo en **un solo** manifiesto. Es una relación uno a muchos, y en ese caso la clave foránea va en el lado "muchos". Queda vacía mientras el lote no se despacha.

- **¿Por qué `CONTENEDOR_REEFER` es una tabla aparte?**
  Porque en el diagrama de colaboración de CU-13 el contenedor aparece como una entidad propia (`e_contenedorReefer`), con sus propios datos: número, set point, humedad y precinto.

- **¿`total_cajas` y `peso_total_kg` del certificado no se repiten?**
  Se guardan a propósito como una **foto al momento de emitir**. El certificado es un documento oficial y no debe cambiar aunque después se consulten otros datos.

- **¿Quién crea las tablas?**
  Hibernate las genera a partir de las clases (`ddl-auto=update`). Solo **agrega** lo que falta; no borra tablas ni datos.

- **¿Y si alguien entra a Oracle y borra la bitácora?**
  El disparador lo impide: devuelve el error ORA-20001 y la operación no se ejecuta.

---

## 3. Diagrama de componentes

### Qué señalar, en orden

1. Las **tres capas** de arriba hacia abajo: Presentación, Lógica del negocio, Datos.
2. **Una columna completa** como ejemplo (Packing): pantalla → controlador → interfaz `IPacking` → servicio → repositorio → Oracle.
3. Los **sistemas externos simulados**: correo (izquierda) y SENASA (derecha).
4. **Seguridad y bitácora**, que atienden a todos los módulos.

### Guion

> Este diagrama muestra cómo está organizado el código. ViruTrace es una aplicación **Spring Boot en capas**, con el patrón MVC, y se lee de arriba hacia abajo.
>
> La **capa de presentación** tiene las pantallas Thymeleaf y sus controladores. Hay cinco módulos, uno por columna: Acceso, Administración, Packing, Despacho Reefer y Calidad.
>
> Cada módulo se comunica con la lógica a través de una **interfaz**, el círculo que ven en el diagrama: `IAcceso`, `IAdmin`, `IPacking`, `IDespacho` e `ICalidad`. El controlador no hace cálculos; solo recibe lo que el usuario envía y llama al servicio.
>
> La **capa de lógica del negocio** tiene los servicios, que es donde se aplican las reglas. Por ejemplo, `PackingService` valida que la orden no supere el stock disponible y `ProtocoloFrioService` valida que la temperatura y la humedad del contenedor estén en rango.
>
> La **capa de datos** tiene los repositorios de Spring Data JPA, agrupados por módulo, y todos se conectan a la base Oracle.
>
> Si seguimos una columna, por ejemplo Packing, vemos el recorrido completo de una operación: la pantalla de órdenes llama a `OrdenController`, este llama a `PackingService`, el servicio usa los repositorios de orden y caja, y estos guardan en Oracle. Es el mismo recorrido de los diagramas de secuencia.
>
> A los lados están los **sistemas externos**, ambos simulados en el prototipo: el **correo** para recuperar la contraseña, que se muestra en la consola del servidor, y **SENASA**, que se consulta para validar el estado sanitario del lote y la vigencia del certificado fitosanitario.

### Ideas clave para defender

| Si preguntan por… | Responde |
|---|---|
| Por qué capas | Cada capa tiene una sola responsabilidad: si cambia la pantalla no cambia la regla, y si cambia la base de datos no cambia la pantalla. |
| Círculo (interfaz provista) | Es lo que una capa **ofrece** a la otra. La presentación solo conoce esa interfaz, no los detalles internos. |
| Líneas punteadas | Dependencias de uso: el componente de arriba usa al de abajo. |
| `BitacoraService` | Lo usan todos los módulos para registrar operaciones (RN-06). |

### Preguntas probables

- **¿Por qué SENASA está simulado?**
  No tenemos acceso a un servicio real de SENASA. Por eso definimos la interfaz `SenasaClient` y una implementación `SenasaClientSimulado`. Si mañana existiera el servicio real, se crea otra implementación de la misma interfaz y `CertificacionService` no cambia.

- **¿Esto es una arquitectura de microservicios?**
  No. Es un **monolito en capas**: una sola aplicación, más simple de desplegar y de mantener para el alcance del prototipo.

- **¿Dónde está el administrador en los casos de uso?**
  Es un supuesto que documentamos: alguien tiene que crear usuarios, asignar roles y mantener productos y lotes. No cambia ningún caso de uso; solo da soporte a los demás.

- **¿Por qué Despacho se conecta con SENASA?**
  Porque en CU-12, antes de generar el manifiesto, se verifica que el certificado fitosanitario del lote esté **vigente**.

---

## 4. Diagrama de despliegue

### Qué señalar, en orden

1. A la izquierda: el **equipo del usuario** con el navegador.
2. Al centro: **Internet** y el **túnel Cloudflare**.
3. A la derecha: el **servidor de aplicaciones**, con Java, Spring Boot y `trazabilidad.jar`.
4. Abajo a la derecha: el **servidor de base de datos** Oracle.
5. Abajo a la izquierda: el recuadro **Seguridad del despliegue**.

### Guion

> Este diagrama muestra **dónde se ejecuta** cada parte del sistema. Las cajas en 3D son los **nodos**, es decir, los equipos físicos.
>
> A la izquierda está el **equipo del usuario**. Puede ser una PC, una laptop, una tablet o un celular, porque solo necesita un **navegador web**. No se instala nada: el usuario abre la interfaz de ViruTrace y ve las pantallas según su rol.
>
> El usuario se conecta por **HTTPS** a través de internet. En la demostración usamos un **túnel de Cloudflare**, que publica una dirección segura sin abrir puertos en la red.
>
> En el centro está el **servidor de aplicaciones**. Ahí corre la máquina virtual de **Java 17** con **Spring Boot 4** y su servidor Tomcat incorporado, que ejecuta el artefacto `trazabilidad.jar` con los seis módulos del sistema.
>
> El servidor de aplicaciones se conecta por **JDBC al puerto 1521** con el **servidor de base de datos**, donde corre **Oracle Database 21c XE** con la base `XEPDB1`, las 12 tablas y el disparador de la bitácora.
>
> En el prototipo, el servidor de aplicaciones y el de base de datos están en el **mismo equipo**. Los dibujamos como nodos separados porque así se desplegaría en una empresa, y el sistema no cambia: solo cambia la dirección de conexión.
>
> Por último, el recuadro de **seguridad del despliegue** resume las medidas que tomamos: las credenciales de Oracle están en variables de entorno y no en el código, las contraseñas se guardan con BCrypt, la aplicación solo escucha en `127.0.0.1` y el puerto de Oracle **no se expone a internet**.

### Ideas clave para defender

| Si preguntan por… | Responde |
|---|---|
| `«device»` | Nodo físico: un equipo. |
| `«executionEnvironment»` | Software que ejecuta a otro: el navegador, la JVM con Spring Boot y el motor Oracle. |
| `«artifact»` | Archivo que se despliega: `trazabilidad.jar`. |
| `127.0.0.1` | La aplicación solo acepta conexiones del mismo equipo. Desde fuera solo se entra por el túnel. |

### Preguntas probables

- **¿Por qué Cloudflare y no abrir el puerto 8080?**
  Abrir un puerto expone el equipo a internet. El túnel sale desde nuestro equipo hacia Cloudflare, así que no se abre ningún puerto de entrada, y además da HTTPS. Solo lo activamos durante la demostración.

- **¿Y si no hay internet?**
  El sistema funciona igual en el mismo equipo entrando a `http://localhost:8080`.

- **¿La conexión es cifrada de punta a punta?**
  El tramo por internet, entre el navegador y Cloudflare, va cifrado con HTTPS, y el túnel también va cifrado. El último tramo, del agente `cloudflared` a Tomcat, ocurre **dentro del mismo equipo** (`127.0.0.1`) y nunca sale a la red.

- **¿Dónde está la contraseña de la base de datos?**
  En variables de entorno del sistema operativo. No está en el código ni en los archivos del proyecto.

---

## Cierre (20 segundos)

> En resumen, los cuatro diagramas son coherentes entre sí. Las **12 clases** del dominio son las **12 tablas** de Oracle. Los **servicios** del diagrama de componentes son los que ejecutan los mensajes de los diagramas de secuencia. Y el **despliegue** muestra cómo todo eso corre en un servidor con Java y Oracle, de forma segura. A continuación vamos a mostrar el sistema funcionando.

---

## Recordatorio antes de presentar

- Practica señalando **una columna completa** del diagrama de componentes (pantalla → controlador → servicio → repositorio → tabla). Es la pregunta más común y demuestra que conoces el código.
- Si te preguntan un nombre de método, búscalo en el diagrama de secuencia del caso de uso: los nombres coinciden con las clases.
- No digas "conectamos con SENASA real": siempre **simulado**, y explica por qué con la interfaz `SenasaClient`.
- No digas que los rangos de temperatura son de Virú: son **referenciales** y editables por el administrador.
