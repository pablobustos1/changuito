package com.tpo.almacen;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada del back-end.
 *
 * <p>{@code @SpringBootApplication} combina tres anotaciones:
 * {@code @Configuration} (la clase puede declarar beans),
 * {@code @EnableAutoConfiguration} (Spring Boot configura solo el servidor web
 * embebido, el DataSource y el EntityManager a partir de las dependencias del
 * classpath y de application.properties) y {@code @ComponentScan} (escanea
 * este paquete y sus subpaquetes buscando @RestController, @Service,
 * @Repository y @Component).</p>
 *
 * <p>Por eso esta clase vive en la raiz del paquete base: si estuviera mas
 * abajo, el escaneo no encontraria las capas de arriba.</p>
 */
@SpringBootApplication
public class AlmacenApplication {

    public static void main(String[] args) {
        SpringApplication.run(AlmacenApplication.class, args);
    }
}
