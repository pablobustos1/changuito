package com.tpo.almacen.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Habilita CORS para que un front-end servido desde otro origen pueda consumir
 * esta API.
 *
 * <p>La consigna establece como condicion fundamental que la solucion no quede
 * atada a una ejecucion local: el cliente y el servidor deben poder vivir en
 * equipos distintos. Sin CORS, el navegador bloquearia las llamadas del
 * front-end de la Etapa 2 apenas deje de servirse desde el mismo origen que el
 * back-end.</p>
 *
 * <p>Los origenes permitidos se leen de configuracion (variable de entorno
 * CORS_ORIGINS) en vez de estar escritos en el codigo, para poder mover el
 * servidor de entorno sin recompilar.</p>
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    private final String[] origenesPermitidos;

    public CorsConfig(@Value("${app.cors.allowed-origins}") String origenes) {
        this.origenesPermitidos = origenes.split(",");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins(origenesPermitidos)
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true);
    }
}
