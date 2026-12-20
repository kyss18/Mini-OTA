package com.Mini_OTA.rebuild.config;

import com.Mini_OTA.rebuild.cache.CacheBypass;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.BooleanSchema;
import io.swagger.v3.oas.models.parameters.HeaderParameter;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Swagger UI (/swagger-ui.html) + OpenAPI JSON (/v3/api-docs). Enabled only in the dev profile
// (see application-dev.properties). Auth = "Authorization: Bearer <jwt>" via the Authorize button.
@Configuration
@SecurityScheme(name = OpenApiConfig.BEARER_AUTH, type = SecuritySchemeType.HTTP,
        scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
    static final String BEARER_AUTH = "bearerAuth";

    @Bean
    public OpenAPI miniOtaOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Mini-OTA API")
                        .description("Hotel booking backend (Mini-OTA)")
                        .version("v1"))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH));
    }

    @Bean
    public OperationCustomizer noCacheHeaderCustomizer() {
        return (operation, handlerMethod) -> operation.addParametersItem(new HeaderParameter()
                .name(CacheBypass.HEADER)
                .required(false)
                .description("true = bypass cache, read from DB (dev only)")
                .schema(new BooleanSchema()));
    }
}
