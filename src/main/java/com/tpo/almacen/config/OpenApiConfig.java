package com.tpo.almacen.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Metadatos de la documentacion OpenAPI que springdoc genera automaticamente a
 * partir de los @RestController.
 *
 * <p>Cubre el requerimiento 11 de la consigna ("documentacion basica de los
 * endpoints disponibles"). La UI queda publicada en /docs y la especificacion
 * cruda en /v3/api-docs.</p>
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI apiDelAlmacen() {
        return new OpenAPI().info(new Info()
                .title("API - E-commerce de Almacen")
                .version("Etapa 1")
                .description("TPO Aplicaciones Interactivas. Back-end REST sobre "
                        + "Spring Boot y MySQL. Arquitectura por capas: "
                        + "controller -> service -> repository -> base de datos."));
    }
}
