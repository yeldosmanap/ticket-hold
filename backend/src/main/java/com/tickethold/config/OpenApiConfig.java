package com.tickethold.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger UI: http://localhost:8080/swagger-ui.html, спецификация: /v3/api-docs.
 * Authorize → "keycloak": вход через Keycloak (Authorization Code + PKCE), токен подставляется сам.
 * Authorize → "bearerAuth": можно вставить готовый access token.
 */
@Configuration
public class OpenApiConfig {

    public static final String KEYCLOAK = "keycloak";
    public static final String BEARER_AUTH = "bearerAuth";

    @Bean
    OpenAPI ticketHoldOpenApi(@Value("${tickethold.keycloak.realm-url}") String realmUrl) {
        String oidc = realmUrl + "/protocol/openid-connect";
        return new OpenAPI()
                .info(new Info()
                        .title("TicketHold API")
                        .version("v1")
                        .description("""
                                Сервис бронирования мест на мероприятия.
                                Места удерживаются на 10 минут, затем покупка подтверждается или удержание истекает.
                                Ошибки возвращаются в формате RFC 7807 (ProblemDetail).

                                Авторизация: OAuth2 / OpenID Connect через Keycloak.
                                Тестовые пользователи: user / user, user2 / user2 (роль USER), admin / admin (роль ADMIN)."""))
                .components(new Components()
                        .addSecuritySchemes(KEYCLOAK, new SecurityScheme()
                                .type(SecurityScheme.Type.OAUTH2)
                                .description("Вход через Keycloak (Authorization Code + PKCE)")
                                .flows(new OAuthFlows().authorizationCode(new OAuthFlow()
                                        .authorizationUrl(oidc + "/auth")
                                        .tokenUrl(oidc + "/token")
                                        .scopes(new Scopes().addString("openid", "OpenID Connect")))))
                        .addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Готовый access token из Keycloak")))
                .addSecurityItem(new SecurityRequirement().addList(KEYCLOAK))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH));
    }
}
