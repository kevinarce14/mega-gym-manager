package com.megagym.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

/**
 * Datos generales que muestra Swagger UI (/swagger-ui.html).
 * Los endpoints se documentan solos a partir de los controllers.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI megaGymOpenApi() {
        return new OpenAPI().info(new Info()
                .title("MEGA GYM API")
                .description("API de gestión de socios, cuotas y pagos de MEGA GYM.")
                .version("v1"));
    }
}
