package com.megagym.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

/**
 * Datos generales que muestra Swagger UI (/swagger-ui.html).
 * Los endpoints se documentan solos a partir de los controllers.
 *
 * Seguridad: se declara el esquema "bearerAuth" (JWT en el header Authorization) y se aplica a
 * todos los endpoints. Swagger muestra un botón "Authorize" para pegar el token del login y un
 * candado en cada endpoint. Los públicos (login, health) lo desactivan con @SecurityRequirements vacío.
 */
@Configuration
public class OpenApiConfig {

    public static final String BEARER_AUTH = "bearerAuth";

    @Bean
    public OpenAPI megaGymOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("MEGA GYM API")
                        .description("API de gestión de socios, cuotas y pagos de MEGA GYM.\n\n"
                                + "Para probar los endpoints: ejecutá POST /api/auth/login, copiá el accessToken "
                                + "y pegalo en el botón Authorize.")
                        .version("v1"))
                .components(new Components().addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("El accessToken que devuelve POST /api/auth/login (sin la palabra Bearer).")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH));
    }
}
