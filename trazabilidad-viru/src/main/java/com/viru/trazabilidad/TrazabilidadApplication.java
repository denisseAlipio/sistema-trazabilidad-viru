package com.viru.trazabilidad;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada de ViruTrace: arranca Spring Boot, el servidor web
 * y la conexion a Oracle.
 */
@SpringBootApplication
public class TrazabilidadApplication {

	/**
	 * Metodo main: Spring Boot arranca Tomcat (puerto 8080), conecta con Oracle
	 * y crea los objetos (controladores, servicios, repositorios).
	 * @param args argumentos de la linea de comandos (no se usan)
	 */
	public static void main(String[] args) {
		SpringApplication.run(TrazabilidadApplication.class, args);
	}

}
