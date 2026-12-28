package com.myhourly.jewellery.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.List;
import java.util.Set;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger UI / OpenAPI description of the REST API. Adds the JWT "Authorize" button:
 * log in with POST /api/auth/login, then paste the accessToken there.
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";

    /**
     * Endpoints that need no token (the permitAll API rules in SecurityConfig).
     * Swagger UI must not send the saved token to them: an expired token would make
     * the JWT filter reject a fresh login with 401.
     */
    static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/auth/login",
            "/api/personal-upi/status",
            "/api/payment-gateway/sandbox/webhook",
            "/api/payment-gateway/live/webhook");

    @Bean
    public OpenAPI jewelleryShopOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Jewellery Shop Management API")
                        .version("v1")
                        .description("Backend API for the jewellery shop. Log in with POST /api/auth/login, "
                                + "click Authorize and paste the accessToken. Roles: ADMIN, SALES_STAFF."))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }

    /** Marks the public endpoints as "no token needed" (an empty security list). */
    @Bean
    public OpenApiCustomizer publicEndpointsWithoutToken() {
        return openApi -> {
            if (openApi.getPaths() == null) {
                return;
            }
            openApi.getPaths().forEach((path, item) -> {
                if (PUBLIC_PATHS.contains(path)) {
                    item.readOperations().forEach(operation -> operation.setSecurity(List.of()));
                }
            });
        };
    }
}
