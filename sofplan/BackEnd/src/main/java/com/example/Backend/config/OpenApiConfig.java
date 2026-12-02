package com.example.Backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentação do Swagger (/swagger-ui.html).
 * Para testar: faça POST /api/auth/login, copie o "token" e cole no botão "Authorize".
 */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI softplanOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("SoftPlan API")
                        .version("1.0")
                        .description("Clientes, consultores, usuários e importação de planilhas. "
                                + "Faça login em POST /api/auth/login e use o token no botão Authorize."))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
