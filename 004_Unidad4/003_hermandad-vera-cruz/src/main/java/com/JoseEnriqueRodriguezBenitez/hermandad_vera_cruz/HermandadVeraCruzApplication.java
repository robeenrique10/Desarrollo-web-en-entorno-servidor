package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Clase principal de la aplicación: el punto de entrada que arranca Spring Boot.
 *
 * - @SpringBootApplication junta tres anotaciones:
 *     · @Configuration: esta clase puede declarar configuración de Spring.
 *     · @EnableAutoConfiguration: Spring configura solo lo que encuentra en el pom.xml (Spring MVC, Thymeleaf,
 *       JPA con PostgreSQL, validación...) usando los valores del application.properties.
 *     · @ComponentScan: busca @Controller, @Service, @Repository y @Component en este paquete y en sus
 *       subpaquetes (controlador, servicio, repositorio, config...). Por eso todas las clases del proyecto
 *       cuelgan del paquete com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.
 *
 * - Al arrancar, después de crear todos los beans, se ejecuta CargaInicial (CommandLineRunner) con los datos
 *   de prueba.
 */
@SpringBootApplication
public class HermandadVeraCruzApplication {

	public static void main(String[] args) {
		SpringApplication.run(HermandadVeraCruzApplication.class, args);
	}

}
