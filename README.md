# ViruTrace — Sistema de Trazabilidad Virú

Prototipo académico de trazabilidad para Virú S.A. (UPAO, Ingeniería de Software, grupo G5).
Sigue cada caja de fruta desde el lote de cosecha hasta el contenedor Reefer de exportación.

## Carpetas

| Carpeta | Qué contiene |
|---|---|
| `trazabilidad-viru/` | La aplicación (Java 17, Spring Boot, Thymeleaf, Oracle 21c XE). |
| `Documentación/` | El informe y los diagramas (actividades, colaboración, secuencia, clases, componentes, despliegue y base de datos). |

## Para empezar

- **Explicación completa y fácil del sistema:** [`trazabilidad-viru/ESTADO_DEL_PROYECTO.md`](trazabilidad-viru/ESTADO_DEL_PROYECTO.md)
- **Qué método del código corresponde a cada diagrama:** [`trazabilidad-viru/CORRESPONDENCIA_COLABORACION.md`](trazabilidad-viru/CORRESPONDENCIA_COLABORACION.md)

## Ejecutar

1. Definir en Windows las variables de entorno `VIRUTRACE_DB_USER` y `VIRUTRACE_DB_PASSWORD` (usuario de Oracle).
   Opcional: `VIRUTRACE_DEMO_CLAVE` para crear los usuarios demo la primera vez.
2. Abrir `trazabilidad-viru` en NetBeans y presionar **Run**.
3. Entrar a `http://localhost:8080`.

> Ninguna contraseña está escrita en este repositorio. Todos los datos son ficticios y SENASA está simulado.
